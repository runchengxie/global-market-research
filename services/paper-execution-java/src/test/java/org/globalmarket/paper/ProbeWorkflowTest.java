package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class ProbeWorkflowTest {
  @TempDir Path dir;
  Path config, request;
  final String runtime = "a".repeat(64);

  @BeforeEach
  void files() throws Exception {
    Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwx------"));
    config = dir.resolve("config.json");
    request = dir.resolve("request.json");
    Files.writeString(
        config,
        """
        {"schema_version":"paper.probe.config.v1","account":"DU_SYNTHETIC","host":"127.0.0.1","port":4002,"client_id":71,"symbols":["AAPL.US"],"timeout_seconds":5}
        """);
    Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-------"));
  }

  ProbeWorkflow.Connection fake() {
    return new ProbeWorkflow.Connection() {
      public List<ProbeWorkflow.Qualified> qualify(ProbeWorkflow.Config config) {
        return List.of(
            new ProbeWorkflow.Qualified("AAPL.US", 1001, "USD", "SMART", "NASDAQ", "0.01"));
      }

      public void close() {}
    };
  }

  @Test
  void preparingNeverConnectsAndMatchingApprovalProducesOnlyReadOnlyEvidence() throws Exception {
    String digest = ProbeWorkflow.prepare(config, request, runtime);
    var pending = Json.MAPPER.readTree(Files.readString(request));
    assertEquals("paper.probe.request.v1", pending.get("schemaVersion").asText());
    assertFalse(Files.exists(Path.of(request + ".attempt.json")));
    var result = ProbeWorkflow.connect(request, digest, runtime, this::fake);
    assertEquals("paper_connection_and_contracts_verified", result.status());
    assertFalse(result.ordersEnabled());
    assertFalse(result.cutoverReady());
    assertTrue(result.remainingGates().contains("supervised_order_lifecycle"));
    assertTrue(Files.exists(Path.of(request + ".result.json")));
    assertFalse(Files.readString(Path.of(request + ".result.json")).contains("DU_SYNTHETIC"));
    assertThrows(
        IllegalStateException.class,
        () -> ProbeWorkflow.connect(request, digest, runtime, this::fake));
  }

  @Test
  void approvalAndRuntimeAreCheckedBeforeAnyConnectorIsCreated() throws Exception {
    String digest = ProbeWorkflow.prepare(config, request, runtime);
    java.util.function.Supplier<ProbeWorkflow.Connection> forbidden =
        () -> {
          throw new AssertionError("must not connect");
        };
    assertThrows(
        IllegalArgumentException.class,
        () -> ProbeWorkflow.connect(request, "b".repeat(64), runtime, forbidden));
    assertThrows(
        IllegalArgumentException.class,
        () -> ProbeWorkflow.connect(request, digest, "b".repeat(64), forbidden));
    Files.writeString(config, Files.readString(config).replace("71", "72"));
    assertThrows(
        IllegalArgumentException.class,
        () -> ProbeWorkflow.connect(request, digest, runtime, forbidden));
    assertFalse(Files.exists(Path.of(request + ".attempt.json")));
  }

  @Test
  void rejectsLivePortsUnknownKeysUnsafePermissionsAndExistingOutput() throws Exception {
    String original = Files.readString(config);
    for (String bad :
        List.of(
            original.replace("4002", "4001"),
            original.replace("DU_SYNTHETIC", "U_SYNTHETIC"),
            original.replace("\"port\"", "\"unknown\""))) {
      Files.writeString(config, bad);
      assertThrows(
          IllegalArgumentException.class, () -> ProbeWorkflow.prepare(config, request, runtime));
    }
    Files.writeString(config, original);
    Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-r--r--"));
    assertThrows(
        IllegalArgumentException.class, () -> ProbeWorkflow.prepare(config, request, runtime));
    Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-------"));
    ProbeWorkflow.prepare(config, request, runtime);
    assertThrows(
        java.nio.file.FileAlreadyExistsException.class,
        () -> ProbeWorkflow.prepare(config, request, runtime));
  }

  @Test
  void failureKeepsAttemptAndWritesRedactedFailureReceipt() throws Exception {
    String digest = ProbeWorkflow.prepare(config, request, runtime);
    var result =
        ProbeWorkflow.connect(
            request,
            digest,
            runtime,
            () ->
                new ProbeWorkflow.Connection() {
                  public List<ProbeWorkflow.Qualified> qualify(ProbeWorkflow.Config c) {
                    throw new IllegalStateException("DU_SYNTHETIC private broker details");
                  }

                  public void close() {}
                });
    assertEquals("not_verified", result.status());
    assertEquals("broker_probe_failed", result.failureCode());
    assertFalse(Files.readString(Path.of(request + ".result.json")).contains("private broker"));
    assertThrows(
        IllegalStateException.class,
        () -> ProbeWorkflow.connect(request, digest, runtime, this::fake));
  }

  @Test
  void copiedRequestCannotReuseTheSameApproval() throws Exception {
    String digest = ProbeWorkflow.prepare(config, request, runtime);
    Path copy = dir.resolve("request-copy.json");
    Files.copy(request, copy);
    Files.setPosixFilePermissions(copy, PosixFilePermissions.fromString("rw-------"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ProbeWorkflow.connect(
                copy,
                digest,
                runtime,
                () -> {
                  throw new AssertionError("copy must not connect");
                }));
    assertFalse(Files.exists(Path.of(copy + ".attempt.json")));
  }

  @Test
  void preservesOnlyKnownStableFailureCodesAndSafeBoundaryDiagnostics() throws Exception {
    String hash = ProbeWorkflow.prepare(config, request, runtime);
    var result =
        ProbeWorkflow.connect(
            request,
            hash,
            runtime,
            () ->
                new ProbeWorkflow.Connection() {
                  public List<ProbeWorkflow.Qualified> qualify(ProbeWorkflow.Config c) {
                    throw new IllegalStateException(
                        "paper_probe_not_verified",
                        new IllegalStateException("qualified_exchange_mismatch"));
                  }

                  public void close() {}
                });
    assertEquals("qualified_exchange_mismatch", result.failureCode());
  }

  @Test
  void olderDiagnosticReceiptsHaveNoServiceWarnings() {
    var diagnostic = Json.read("{\"stage\":\"legacy\"}", ProbeWorkflow.Diagnostic.class);
    assertTrue(diagnostic.serviceWarnings().isEmpty());
  }
}

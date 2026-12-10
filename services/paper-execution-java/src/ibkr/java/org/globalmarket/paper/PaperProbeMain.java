package org.globalmarket.paper;

import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Separate explicit Paper tool; default Spring CLI stays offline. */
public final class PaperProbeMain {
  private PaperProbeMain() {}

  public static void main(String[] args) {
    int code = run(args);
    if (code != 0) System.exit(code);
  }

  static int run(String[] args) {
    try {
      if (args.length == 3 && args[0].equals("prepare")) {
        String digest =
            ProbeWorkflow.prepare(Path.of(args[1]), Path.of(args[2]), runtimeIdentity());
        System.out.println(
            Json.write(
                Map.of(
                    "status",
                    "prepared_not_connected",
                    "request_sha256",
                    digest,
                    "orders_enabled",
                    false)));
        return 0;
      }
      if (args.length == 4
          && args[0].equals("connect")
          && args[2].equals("--approve-request-sha256")) {
        var result =
            ProbeWorkflow.connect(
                Path.of(args[1]), args[3], runtimeIdentity(), ReadOnlyPaperProbe::new);
        System.out.println(
            Json.write(
                Map.of(
                    "status",
                    result.status(),
                    "orders_enabled",
                    false,
                    "cutover_ready",
                    false,
                    "failure_code",
                    String.valueOf(result.failureCode()))));
        return result.failureCode() == null ? 0 : 3;
      }
      System.out.println(
          Json.write(
              Map.of(
                  "status",
                  "not_connected",
                  "usage",
                  "prepare CONFIG REQUEST | connect REQUEST --approve-request-sha256 HASH",
                  "orders_enabled",
                  false)));
      return 2;
    } catch (Exception e) {
      System.out.println(
          Json.write(
              Map.of(
                  "status",
                  "not_verified",
                  "failure_code",
                  "invalid_or_unavailable_probe_request",
                  "orders_enabled",
                  false)));
      return 2;
    }
  }

  static String runtimeIdentity() throws Exception {
    Path sdk =
        Path.of(
            com.ib.client.EClient.class
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
    var hash = MessageDigest.getInstance("SHA-256");
    try (var input = Files.newInputStream(sdk)) {
      byte[] b = new byte[65536];
      int n;
      while ((n = input.read(b)) != -1) hash.update(b, 0, n);
    }
    String sdkDigest = HexFormat.of().formatHex(hash.digest());
    Order.require(
        sdkDigest.equals("955d6613f55e48159638086bd0ae40b476ae41842645c8bcda2f506929ca4389"),
        "pinned_sdk_required");
    var roots = new ArrayList<Path>();
    for (String entry :
        System.getProperty("java.class.path")
            .split(java.util.regex.Pattern.quote(java.io.File.pathSeparator), -1)) {
      Order.require(!entry.isBlank(), "explicit_classpath_required");
      roots.add(Path.of(entry));
    }
    Path own =
        Path.of(PaperProbeMain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Order.require(
        roots.contains(own) && roots.contains(sdk),
        "application_and_sdk_must_be_on_explicit_classpath");
    return RuntimeFingerprint.of(roots);
  }
}

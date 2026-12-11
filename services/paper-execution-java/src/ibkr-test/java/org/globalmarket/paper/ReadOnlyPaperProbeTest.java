package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import com.ib.client.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ReadOnlyPaperProbeTest {
  ProbeWorkflow.Config config() {
    return new ProbeWorkflow.Config(
        "paper.probe.config.v1", "DU_TEST", "127.0.0.1", 4002, 71, List.of("AAPL.US"), 1);
  }

  @Test
  void officialContractCallbacksAreQualifiedAndConnectionAlwaysCloses() throws Exception {
    var callbacks = new IbkrCallbacks();
    var wire = new Fixture(callbacks);
    try (var probe = new ReadOnlyPaperProbe(callbacks, wire)) {
      assertEquals(
          List.of(new ProbeWorkflow.Qualified("AAPL.US", 1001, "USD", "SMART", "NASDAQ", "0.01")),
          probe.qualify(config()));
    }
    assertTrue(wire.closed);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "ambiguous",
        "wrong-currency",
        "wrong-account",
        "missing-end",
        "error",
        "wrong-exchange"
      })
  void incompleteOrConflictingBrokerEvidenceDoesNotPass(String failure) {
    var callbacks = new IbkrCallbacks();
    var wire = new Fixture(callbacks);
    wire.failure = failure;
    try (var probe = new ReadOnlyPaperProbe(callbacks, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
    }
    assertTrue(wire.closed);
  }

  @Test
  void readOnlySocketRejectsOrderAndCancelBeforeAnyConnection() {
    try (var socket = new IbkrSocket(new IbkrCallbacks(), "DU_TEST", 71, true)) {
      assertThrows(
          IllegalArgumentException.class,
          () -> socket.place(OrderTest.intent(), new Order.Binding(71, 1, 0, "intent-1")));
      assertThrows(
          IllegalArgumentException.class,
          () -> socket.cancel(new Order.Binding(71, 1, 0, "intent-1")));
    }
  }

  @Test
  void silentHandshakeIsClosedWithinTheConfiguredConnectionBudget() throws Exception {
    var input = new java.io.PipedInputStream();
    var peer = new java.io.PipedOutputStream(input);
    var raw =
        new java.net.Socket() {
          public void connect(java.net.SocketAddress address, int timeout) {}

          public void setSoTimeout(int value) {}

          public java.io.InputStream getInputStream() {
            return input;
          }

          public java.io.OutputStream getOutputStream() {
            return new java.io.ByteArrayOutputStream();
          }

          public int getPort() {
            return 4002;
          }

          public boolean isConnected() {
            return true;
          }

          public void close() throws java.io.IOException {
            peer.close();
            input.close();
          }
        };
    try (var socket = new IbkrSocket(new IbkrCallbacks(), "DU_TEST", 71, true, () -> raw)) {
      long before = System.nanoTime();
      assertThrows(
          IllegalStateException.class,
          () -> socket.connect("127.0.0.1", 4002, true, java.time.Duration.ofMillis(100)));
      assertTrue(
          java.time.Duration.ofNanos(System.nanoTime() - before).toMillis() < 2000,
          "silent SDK handshake must be bounded");
    }
  }

  @Test
  void securityDefinitionFarmOutageHasAnActionableNonSecretFailureCode() {
    var callbacks = new IbkrCallbacks();
    var wire =
        new Fixture(callbacks) {
          @Override
          public void requestContract(int id, String symbol) {
            cb.error(id, 0, 2157, "private service description", "");
            cb.error(-1, 0, 200, "later private error", "");
          }
        };
    try (var probe = new ReadOnlyPaperProbe(callbacks, wire)) {
      var error = assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
      assertEquals("security_definition_service_unavailable", error.getCause().getMessage());
      assertEquals(2157, probe.diagnostic().brokerErrorCode());
    }
  }

  @Test
  void secondContractTimeoutDoesNotRetainFirstContractDiagnostics() {
    var callbacks = new IbkrCallbacks();
    var wire =
        new Fixture(callbacks) {
          @Override
          public void requestContract(int id, String symbol) {
            if (id == 30001) super.requestContract(id, symbol);
          }
        };
    var c = config();
    var multiple =
        new ProbeWorkflow.Config(
            c.schemaVersion(),
            c.account(),
            c.host(),
            c.port(),
            c.clientId(),
            List.of("AAPL.US", "MSFT.US"),
            1);
    try (var probe = new ReadOnlyPaperProbe(callbacks, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(multiple));
      assertNull(probe.diagnostic().callbackKind());
      assertNull(probe.diagnostic().observedRequestId());
      assertNull(probe.diagnostic().exchange());
      assertNull(probe.diagnostic().primaryExchange());
    }
  }

  @Test
  void globalFarmWarningDoesNotEraseACompletedMatchingContractQuery() {
    var cb = new IbkrCallbacks();
    var wire =
        new Fixture(cb) {
          @Override
          public void requestContract(int id, String symbol) {
            cb.error(-1, 0, 2157, "Sec-def data farm connection is broken:secdefhk", "private");
            super.requestContract(id, symbol);
          }
        };
    try (var probe = new ReadOnlyPaperProbe(cb, wire)) {
      assertEquals(1, probe.qualify(config()).size());
      assertEquals("complete", probe.diagnostic().stage());
      assertNull(probe.diagnostic().brokerErrorCode());
      assertEquals(1, probe.diagnostic().serviceWarnings().size());
      assertEquals("secdefhk", probe.diagnostic().serviceWarnings().getFirst().farm());
    }
  }

  @Test
  void farmWarningAloneNeverProvesQualification() {
    var cb = new IbkrCallbacks();
    var wire =
        new Fixture(cb) {
          @Override
          public void requestContract(int id, String symbol) {
            cb.error(-1, 0, 2157, "private:DU_PRIVATE", "private");
          }
        };
    try (var probe = new ReadOnlyPaperProbe(cb, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
      assertEquals(1, probe.diagnostic().serviceWarnings().size());
      assertNull(probe.diagnostic().serviceWarnings().getFirst().farm());
    }
  }

  @Test
  void requestErrorAfterGlobalWarningRemainsFatal() {
    var cb = new IbkrCallbacks();
    var wire =
        new Fixture(cb) {
          @Override
          public void requestContract(int id, String symbol) {
            cb.error(-1, 0, 2157, "service:secdefhk", "");
            cb.error(id, 0, 200, "private error", "");
            super.requestContract(id, symbol);
          }
        };
    try (var probe = new ReadOnlyPaperProbe(cb, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
      assertEquals(200, probe.diagnostic().brokerErrorCode());
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"wrong-id", "status", "missing-end"})
  void globalWarningNeverRelaxesQueryOrUnexpectedActivityGates(String fault) {
    var cb = new IbkrCallbacks();
    var wire =
        new Fixture(cb) {
          @Override
          public void requestContract(int id, String symbol) {
            cb.error(-1, 0, 2157, "service:secdefhk", "");
            if (fault.equals("status"))
              cb.orderStatus(
                  7, "Submitted", Decimal.get(0), Decimal.get(1), 0, 55, 0, 0, 71, "", 0);
            if (fault.equals("missing-end")) failure = "missing-end";
            super.requestContract(fault.equals("wrong-id") ? id + 1 : id, symbol);
          }
        };
    try (var probe = new ReadOnlyPaperProbe(cb, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
      assertEquals(1, probe.diagnostic().serviceWarnings().size());
    }
  }

  @Test
  void warningDiagnosticsAreBoundedAndContainNoRawBrokerText() {
    var cb = new IbkrCallbacks();
    var wire =
        new Fixture(cb) {
          @Override
          public void requestContract(int id, String symbol) {
            for (int n = 0; n < 65; n++) cb.error(-1, 0, 2157, "private:secdef" + n, "DU_PRIVATE");
            super.requestContract(id, symbol);
          }
        };
    try (var probe = new ReadOnlyPaperProbe(cb, wire)) {
      assertThrows(IllegalStateException.class, () -> probe.qualify(config()));
      assertEquals(64, probe.diagnostic().serviceWarnings().size());
      assertFalse(Json.write(probe.diagnostic()).contains("DU_PRIVATE"));
      assertFalse(Json.write(probe.diagnostic()).contains("private"));
    }
    assertTrue(
        new ProbeWorkflow.Diagnostic("stage", null, null, null, null, null, null)
            .serviceWarnings()
            .isEmpty());
  }

  static class Fixture implements ReadOnlyPaperProbe.Wire {
    final IbkrCallbacks cb;
    boolean closed;
    String failure = "";

    Fixture(IbkrCallbacks cb) {
      this.cb = cb;
    }

    public void connect(ProbeWorkflow.Config c) {
      cb.managedAccounts(failure.equals("wrong-account") ? "DU_OTHER" : c.account());
      cb.nextValidId(1);
    }

    public void requestContract(int id, String symbol) {
      if (failure.equals("error")) {
        cb.error(id, 0, 200, "Synthetic private message", "");
        return;
      }
      var c = new Contract();
      c.symbol("AAPL");
      c.conid(1001);
      c.currency(failure.equals("wrong-currency") ? "JPY" : "USD");
      c.secType("STK");
      c.exchange(failure.equals("wrong-exchange") ? "SEHK" : "SMART");
      c.primaryExch("NASDAQ");
      var d = new ContractDetails();
      d.contract(c);
      d.minTick(.01);
      d.liquidHours("");
      d.timeZoneId("US/Eastern");
      cb.contractDetails(id, d);
      if (failure.equals("ambiguous")) cb.contractDetails(id, d);
      if (!failure.equals("missing-end")) cb.contractDetailsEnd(id);
    }

    public void close() {
      closed = true;
    }
  }
}

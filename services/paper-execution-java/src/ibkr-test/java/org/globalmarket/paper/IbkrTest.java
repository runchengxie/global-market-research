package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import com.ib.client.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class IbkrTest extends DatabaseTest {
  // Positive cases persist multiple JDBC records and assert semantics, not 100 ms latency.
  // The incomplete-query case below retains its separate short timeout.
  private static final Duration CALLBACK_BUDGET = Duration.ofSeconds(5);

  @Test
  void officialOrderAndExecutionCallbacksPreserveIdentityAndDeduplicateFills() throws Exception {
    try (var s = ledger.account("DU_TEST")) {
      var intent = OrderTest.intent();
      var binding = new Order.Binding(7, 11, 0, "intent-1");
      s.admit(intent, binding);
      var callbacks = new IbkrCallbacks();
      var wire = new FixtureWire(callbacks, intent, binding);
      var broker = new IbkrBroker(s, callbacks, wire, () -> {}, i -> {}, CALLBACK_BUDGET);
      var snapshot = broker.snapshot("DU_TEST");
      assertTrue(snapshot.complete());
      var remote = snapshot.orders().get("intent-1");
      assertEquals(55, remote.binding().permId());
      assertEquals(new BigDecimal("3"), remote.filled());
      assertEquals(Order.State.PARTIALLY_FILLED, remote.state());
      assertEquals(0, new BigDecimal("3").compareTo(snapshot.positions().get(1001)));
      s.apply("intent-1", new Order.Event("snapshot", remote.state(), remote.filled(), 55));
      assertEquals(s.find("intent-1"), s.rebuild("intent-1"));
      try (var c = java.sql.DriverManager.getConnection(url);
          var q = c.createStatement();
          var r =
              q.executeQuery(
                  "select count(*) from paper_broker_evidence where event_id='exec:fill.01'")) {
        r.next();
        assertEquals(1, r.getInt(1));
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"incomplete", "identity", "correction"})
  void missingQueryEndConflictingIdentityAndCorrectionsBlockRecovery(String failure) {
    try (var s = ledger.account("DU_TEST")) {
      if (s.find("intent-1") == null)
        s.admit(OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      var cb = new IbkrCallbacks();
      var wire = new FixtureWire(cb, OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      wire.failure = failure;
      var broker = new IbkrBroker(s, cb, wire, () -> {}, i -> {}, Duration.ofMillis(30));
      assertThrows(IllegalStateException.class, () -> broker.snapshot("DU_TEST"));
    }
  }

  @Test
  void delayedDuplicateExecutionDoesNotConflictWithLaterCumulativeFill() {
    try (var s = ledger.account("DU_TEST")) {
      s.admit(OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      var cb = new IbkrCallbacks();
      var wire = new FixtureWire(cb, OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      var b = new IbkrBroker(s, cb, wire, () -> {}, i -> {}, CALLBACK_BUDGET);
      b.snapshot("DU_TEST");
      s.apply(
          "intent-1",
          new Order.Event("later-fill", Order.State.PARTIALLY_FILLED, new BigDecimal("5"), 55));
      assertDoesNotThrow(() -> b.snapshot("DU_TEST"));
      assertEquals(new BigDecimal("5"), s.find("intent-1").filled());
    }
  }

  @Test
  void rawEvidencePersistedBeforeCrashMustStillApplyItsUncommittedProjection() {
    try (var s = ledger.account("DU_TEST")) {
      s.admit(OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      var before = new IbkrCallbacks();
      var wire =
          new FixtureWire(before, OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      wire.query(10001, "DU_TEST");
      for (int n = 0; n < 10; n++) {
        var notice = before.next(1);
        if (notice != null && notice.kind().equals("execution")) {
          s.recordEvidence("exec:fill.01", notice.data());
          break;
        }
      }
      var after = new IbkrCallbacks();
      var restarted =
          new IbkrBroker(
              s,
              after,
              new FixtureWire(after, OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1")),
              () -> {},
              i -> {},
              CALLBACK_BUDGET);
      var recovered = restarted.snapshot("DU_TEST");
      assertEquals(new BigDecimal("3"), recovered.orders().get("intent-1").filled());
      assertEquals(s.find("intent-1"), s.rebuild("intent-1"));
    }
  }

  @Test
  void pendingSubmitDoesNotBecomePermanentConflictOrBrokerAcceptance() {
    try (var s = ledger.account("DU_TEST")) {
      var cb = new IbkrCallbacks();
      var wire =
          new FixtureWire(cb, OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1")) {
            @Override
            public void place(Order.Intent intent, Order.Binding b) {
              cb.orderStatus(
                  b.orderId(),
                  "PendingSubmit",
                  Decimal.get(0),
                  Decimal.get(10),
                  0,
                  0,
                  0,
                  0,
                  7,
                  "",
                  0);
              cb.orderStatus(
                  b.orderId(), "Submitted", Decimal.get(0), Decimal.get(10), 0, 55, 0, 0, 7, "", 0);
            }
          };
      var broker = new IbkrBroker(s, cb, wire, () -> {}, i -> {}, CALLBACK_BUDGET);
      var binding = broker.reserve(OrderTest.intent());
      s.admit(OrderTest.intent(), binding);
      var event = broker.submit(OrderTest.intent(), binding);
      assertEquals(Order.State.ACCEPTED, event.state());
      assertEquals(55, event.permId());
    }
  }

  @Test
  void paperSocketRejectsUnapprovedConnectionBeforeOpeningNetwork() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new IbkrSocket(new IbkrCallbacks(), "DU_TEST", 7).connect("example.com", 4001, false));
  }

  static class FixtureWire implements IbkrBroker.Wire {
    final IbkrCallbacks cb;
    final Order.Intent intent;
    final Order.Binding binding;
    String failure = "";

    FixtureWire(IbkrCallbacks cb, Order.Intent i, Order.Binding b) {
      this.cb = cb;
      this.intent = i;
      this.binding = b;
    }

    public int nextOrderId() {
      return 12;
    }

    public int clientId() {
      return 7;
    }

    public void place(Order.Intent i, Order.Binding b) {
      throw new UnsupportedOperationException();
    }

    public void cancel(Order.Binding b) {
      throw new UnsupportedOperationException();
    }

    public void query(int requestId, String account) {
      var c = new Contract();
      c.conid(failure.equals("identity") ? 9999 : 1001);
      c.symbol("AAPL");
      c.secType("STK");
      c.currency("USD");
      var o = new com.ib.client.Order();
      o.orderId(11);
      o.clientId(7);
      o.permId(55);
      o.orderRef("intent-1");
      o.account(account);
      o.action("BUY");
      o.totalQuantity(Decimal.get(10));
      o.lmtPrice(100.25);
      o.orderType("LMT");
      var state = TestOrderState.submitted();
      cb.openOrder(11, c, o, state);
      cb.openOrderEnd();
      cb.completedOrdersEnd();
      var e = new Execution();
      e.orderId(11);
      e.clientId(7);
      e.permId(55);
      e.orderRef("intent-1");
      e.acctNumber(account);
      e.execId(failure.equals("correction") ? "fill.02" : "fill.01");
      e.cumQty(Decimal.get(3));
      e.shares(Decimal.get(3));
      e.price(100.25);
      e.side("BOT");
      e.time("20261209 14:00:00 UTC");
      cb.execDetails(requestId, c, e);
      cb.execDetails(requestId, c, e);
      if (!failure.equals("incomplete")) cb.execDetailsEnd(requestId);
      cb.positionMulti(requestId, account, "", c, Decimal.get(3), 100.25);
      cb.positionMultiEnd(requestId);
    }

    public void endQuery(int requestId) {}
  }
}

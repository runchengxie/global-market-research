package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;

class LedgerTest extends DatabaseTest {
  @Test
  void duplicateAdmissionSurvivesRestartAndConflictingReuseBlocksAccount() throws Exception {
    var intent = OrderTest.intent();
    try (var session = ledger.account(intent.account())) {
      assertTrue(session.admit(intent, new Order.Binding(7, 11, 0, "intent-1")));
      assertFalse(session.admit(intent, new Order.Binding(7, 12, 0, "intent-1")));
    }
    try (var session = new Ledger(url).account(intent.account())) {
      assertEquals(11, session.find("intent-1").binding().orderId());
      var conflict =
          new Order.Intent(
              "DU_TEST",
              "intent-1",
              "synthetic",
              "AAPL",
              "US",
              1001,
              "USD",
              "BUY",
              new BigDecimal("11"),
              new BigDecimal("100.25"));
      assertThrows(
          IllegalStateException.class,
          () -> session.admit(conflict, new Order.Binding(7, 13, 0, "intent-1")));
      assertTrue(session.blocked());
    }
  }

  @Test
  void sameAccountCannotHaveTwoExecutorsAndConnectionLossFailsClosed() throws Exception {
    try (var a = ledger.account("DU_TEST")) {
      assertThrows(IllegalStateException.class, () -> ledger.account("DU_TEST"));
      try (var other = ledger.account("DU_OTHER")) {
        assertFalse(other.blocked());
      }
    }
    var closed = ledger.account("DU_TEST");
    closed.close();
    assertThrows(IllegalStateException.class, closed::assertHealthy);
  }

  @Test
  void appendEventsAndProjectionCommitTogetherAndConflictsAreDurable() throws Exception {
    try (var s = ledger.account("DU_TEST")) {
      s.admit(OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      var e = new Order.Event("execution:x", Order.State.PARTIALLY_FILLED, new BigDecimal("3"), 55);
      assertTrue(s.apply("intent-1", e));
      assertFalse(s.apply("intent-1", e));
      assertEquals(new BigDecimal("3"), s.find("intent-1").filled());
      assertEquals(s.find("intent-1"), s.rebuild("intent-1"));
      assertThrows(
          IllegalStateException.class,
          () ->
              s.apply(
                  "intent-1",
                  new Order.Event("execution:x", Order.State.FILLED, new BigDecimal("10"), 55)));
    }
    try (var s = ledger.account("DU_TEST")) {
      assertTrue(s.blocked());
      assertEquals(new BigDecimal("3"), s.find("intent-1").filled());
    }
  }

  @Test
  void brokerAcceptedThenTimedOutNeverSubmitsTwice() throws Exception {
    var broker = new Simulator();
    broker.timeoutAfterAccept = true;
    try (var s = ledger.account("DU_TEST")) {
      var executor = new Executor(s, broker);
      assertThrows(IllegalStateException.class, () -> executor.submit(OrderTest.intent(), true));
      assertEquals(Order.State.SUBMISSION_UNKNOWN, s.find("intent-1").state());
      assertTrue(s.blocked());
    }
    try (var s = new Ledger(url).account("DU_TEST")) {
      var executor = new Executor(s, broker);
      executor.reconcile();
      assertFalse(s.blocked());
      assertEquals(Order.State.ACCEPTED, s.find("intent-1").state());
      executor.submit(OrderTest.intent(), true);
      assertEquals(1, broker.submissions);
    }
  }

  @Test
  void emptyOrIncompleteRecoveryAndPositionMismatchRemainBlocked() throws Exception {
    var broker = new Simulator();
    broker.timeoutAfterAccept = true;
    try (var s = ledger.account("DU_TEST")) {
      var executor = new Executor(s, broker);
      assertThrows(IllegalStateException.class, () -> executor.submit(OrderTest.intent(), true));
      broker.hideOrders = true;
      assertThrows(IllegalStateException.class, executor::reconcile);
      assertTrue(s.blocked());
      broker.hideOrders = false;
      broker.complete = false;
      assertThrows(IllegalStateException.class, executor::reconcile);
      broker.complete = true;
      broker.positionsMatch = false;
      assertThrows(IllegalStateException.class, executor::reconcile);
      assertTrue(s.blocked());
    }
  }

  @Test
  void disabledSubmissionDoesNotCreateLedgerIntent() throws Exception {
    try (var s = ledger.account("DU_TEST")) {
      var e = new Executor(s, new Simulator());
      assertThrows(IllegalStateException.class, () -> e.submit(OrderTest.intent(), false));
      assertNull(s.find("intent-1"));
    }
  }

  @Test
  void reconciliationCannotEraseConflictingEvidenceBlock() throws Exception {
    try (var s = ledger.account("DU_TEST")) {
      s.block("conflicting_broker_evidence");
      assertThrows(IllegalStateException.class, () -> new Executor(s, new Simulator()).reconcile());
      assertTrue(s.blocked());
    }
  }

  @Test
  void unobservedTerminalOrderCannotHideExecutionCorrections() throws Exception {
    try (var s = ledger.account("DU_TEST")) {
      s.admit(OrderTest.intent(), new Order.Binding(7, 11, 0, "intent-1"));
      s.apply("intent-1", new Order.Event("cancel", Order.State.CANCELLED, BigDecimal.ZERO, 55));
      var b = new Simulator();
      assertThrows(IllegalStateException.class, () -> new Executor(s, b).reconcile());
      assertTrue(s.blocked());
    }
  }

  @Test
  void concurrentDuplicateRequestsProduceOneBrokerSubmission() throws Exception {
    var broker = new Simulator();
    var pool = java.util.concurrent.Executors.newFixedThreadPool(6);
    var start = new java.util.concurrent.CountDownLatch(1);
    var results = new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
    try {
      for (int n = 0; n < 6; n++)
        results.add(
            pool.submit(
                () -> {
                  start.await();
                  try (var s = ledger.account("DU_TEST")) {
                    new Executor(s, broker).submit(OrderTest.intent(), true);
                    return true;
                  } catch (IllegalStateException e) {
                    if (!e.getMessage().equals("account_executor_already_active")) throw e;
                    return false;
                  }
                }));
      start.countDown();
      boolean admitted = false;
      for (var result : results) admitted |= result.get(10, java.util.concurrent.TimeUnit.SECONDS);
      assertTrue(admitted);
      assertEquals(1, broker.submissions);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void partialFillThenCancellationRetainsPositionAndDurableCancelEvidence() throws Exception {
    var broker = new Simulator();
    try (var session = ledger.account("DU_TEST")) {
      var executor = new Executor(session, broker);
      executor.submit(OrderTest.intent(), true);
      var accepted = broker.orders.get("intent-1");
      broker.orders.put(
          "intent-1",
          accepted.apply(
              new Order.Event("fill", Order.State.PARTIALLY_FILLED, new BigDecimal("3"), 55)));
      executor.reconcile();
      executor.cancel("intent-1", true);
      assertEquals(Order.State.CANCELLED, session.find("intent-1").state());
      assertEquals(new BigDecimal("3"), session.expectedPositions().get(1001));
      assertFalse(session.blocked());
      try (var c = java.sql.DriverManager.getConnection(url);
          var q = c.createStatement();
          var r =
              q.executeQuery(
                  "select count(*) from paper_broker_evidence where event_id like"
                      + " 'cancel-intent:%'")) {
        r.next();
        assertEquals(1, r.getInt(1));
      }
    }
  }
}

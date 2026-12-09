package org.globalmarket.paper;

import java.math.BigDecimal;
import java.util.*;

/** No retries: all uncertain submissions require broker reconciliation. */
public final class Executor {
  private final Ledger.Session session;
  private final Broker broker;

  public Executor(Ledger.Session session, Broker broker) {
    this.session = session;
    this.broker = broker;
  }

  public Order.View submit(Order.Intent intent, boolean enabled) {
    if (!enabled) throw new IllegalStateException("execution_disabled");
    Order.require(session.account().equals(intent.account()), "account_mismatch");
    session.assertHealthy();
    var previous = session.find(intent.intentId());
    if (previous != null) {
      session.admit(intent, previous.binding());
      return previous;
    }
    if (session.blocked()) throw new IllegalStateException("account_requires_reconciliation");
    broker.preflight(intent);
    var binding = broker.reserve(intent);
    session.admit(intent, binding);
    try {
      session.assertHealthy();
      var event = broker.submit(intent, binding);
      session.apply(intent.intentId(), event);
      reconcile();
      return session.find(intent.intentId());
    } catch (Exception e) {
      session.block("submission_unknown");
      throw new IllegalStateException("submission_requires_reconciliation", e);
    }
  }

  public void cancel(String intentId, boolean enabled) {
    if (!enabled) throw new IllegalStateException("execution_disabled");
    session.assertHealthy();
    if (session.blocked()) throw new IllegalStateException("account_requires_reconciliation");
    var order = Objects.requireNonNull(session.find(intentId), "unknown_intent");
    if (order.terminal()) return;
    session.block("submission_unknown");
    session.recordEvidence(
        "cancel-intent:" + Json.hash(order),
        java.util.Map.of("operation", "cancel", "order", order));
    broker.cancel(order);
    reconcile();
  }

  public void reconcile() {
    session.assertHealthy();
    session.assertReconciliationAllowed();
    session.block("reconciliation_required");
    var snapshot = broker.snapshot(session.account());
    session.recordRecovery(snapshot);
    if (!session.account().equals(snapshot.account()) || !snapshot.complete())
      throw new IllegalStateException("incomplete_broker_snapshot");
    var known = session.orders();
    for (var entry : snapshot.orders().entrySet()) {
      var local = session.find(entry.getKey());
      if (local == null) throw new IllegalStateException("unmanaged_broker_order");
      var remote = entry.getValue();
      if (!local.intent().equals(remote.intent())
          || !local.binding().orderRef().equals(remote.binding().orderRef())
          || local.binding().clientId() != remote.binding().clientId()
          || local.binding().orderId() != remote.binding().orderId())
        throw new IllegalStateException("broker_identity_mismatch");
      session.apply(
          entry.getKey(),
          new Order.Event(
              "recovery:" + snapshot.queryId() + ":" + entry.getKey(),
              remote.state(),
              remote.filled(),
              remote.binding().permId()));
    }
    for (var local : known) {
      if (!snapshot.orders().containsKey(local.intent().intentId()))
        throw new IllegalStateException("unresolved_order_absent_from_snapshot");
    }
    var expected = session.expectedPositions();
    var actual = snapshot.positions();
    var contracts = new HashSet<>(expected.keySet());
    contracts.addAll(actual.keySet());
    for (int conId : contracts) {
      if (expected
              .getOrDefault(conId, BigDecimal.ZERO)
              .compareTo(actual.getOrDefault(conId, BigDecimal.ZERO))
          != 0) throw new IllegalStateException("position_mismatch");
    }
    session.clearAfterReconciliation();
  }
}

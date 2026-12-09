package org.globalmarket.paper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Serial account driver. Construction performs no network action. */
public final class IbkrBroker implements Broker {
  public interface Wire {
    int nextOrderId();

    int clientId();

    void place(Order.Intent intent, Order.Binding binding);

    void cancel(Order.Binding binding);

    void query(int requestId, String account);

    void endQuery(int requestId);
  }

  private final Ledger.Session session;
  private final IbkrCallbacks callbacks;
  private final Wire wire;
  private final Runnable connectionCheck;
  private final Consumer<Order.Intent> guard;
  private final Duration timeout;
  private final AtomicInteger requestIds = new AtomicInteger(10000);
  private boolean poisoned;

  IbkrBroker(
      Ledger.Session session,
      IbkrCallbacks callbacks,
      Wire wire,
      Runnable connectionCheck,
      Consumer<Order.Intent> guard,
      Duration timeout) {
    this.session = session;
    this.callbacks = callbacks;
    this.wire = wire;
    this.connectionCheck = connectionCheck;
    this.guard = guard;
    this.timeout = timeout;
    Order.require(timeout.toMillis() > 0, "positive_timeout_required");
  }

  public static IbkrBroker attach(
      Ledger.Session session, IbkrSocket socket, ExecutionSafety safety, Duration timeout) {
    Objects.requireNonNull(safety);
    socket.assertConnected();
    return new IbkrBroker(
        session, socket.callbacks(), socket, socket::assertConnected, safety, timeout);
  }

  private void healthy() {
    session.assertHealthy();
    connectionCheck.run();
    if (poisoned) throw new IllegalStateException("broker_session_requires_reconnect");
  }

  @Override
  public void preflight(Order.Intent intent) {
    healthy();
    guard.accept(intent);
  }

  @Override
  public Order.Binding reserve(Order.Intent intent) {
    healthy();
    return new Order.Binding(wire.clientId(), wire.nextOrderId(), 0, intent.intentId());
  }

  @Override
  public Order.Event submit(Order.Intent intent, Order.Binding binding) {
    healthy();
    guard.accept(intent);
    wire.place(intent, binding);
    long deadline = System.nanoTime() + timeout.toNanos();
    try {
      while (System.nanoTime() < deadline) {
        var notice = callbacks.next(remaining(deadline));
        if (notice == null) continue;
        var observed = ingest(notice);
        if (observed != null && observed.intent().intentId().equals(intent.intentId()))
          return new Order.Event(
              "submit-confirmation:" + Json.hash(observed),
              observed.state(),
              observed.filled(),
              observed.binding().permId());
      }
      throw new IllegalStateException("broker_ack_timeout");
    } catch (RuntimeException e) {
      poisoned = true;
      throw e;
    }
  }

  @Override
  public void cancel(Order.View order) {
    healthy();
    wire.cancel(order.binding());
  }

  @Override
  public Snapshot snapshot(String account) {
    healthy();
    Order.require(account.equals(session.account()), "account_mismatch");
    int request = requestIds.incrementAndGet();
    long start = System.currentTimeMillis();
    String query = "ibkr:" + request + ":" + UUID.randomUUID();
    boolean orders = false, completed = false, executions = false, positions = false;
    var seen = new HashSet<String>();
    var positionMap = new TreeMap<Integer, BigDecimal>();
    long deadline = System.nanoTime() + timeout.toNanos();
    try {
      wire.query(request, account);
      while (System.nanoTime() < deadline && !(orders && completed && executions && positions)) {
        var notice = callbacks.next(remaining(deadline));
        if (notice == null) continue;
        session.recordEvidence("query:" + query + ":" + Json.hash(notice), notice);
        switch (notice.kind()) {
          case "ordersEnd" -> orders = true;
          case "completedEnd" -> completed = true;
          case "executionsEnd" -> {
            if (notice.requestId() == request) executions = true;
          }
          case "positionsEnd" -> {
            if (notice.requestId() == request) positions = true;
          }
          case "position" -> {
            if (notice.requestId() == request && account.equals(notice.data().get("account"))) {
              int conId = integer(notice.data(), "conId");
              BigDecimal qty = number(notice.data(), "position");
              BigDecimal old = positionMap.putIfAbsent(conId, qty);
              if (old != null && old.compareTo(qty) != 0)
                throw new IllegalStateException("position_changed_during_snapshot");
            }
          }
          default -> {
            var view = ingest(notice);
            if (view != null) seen.add(view.intent().intentId());
          }
        }
      }
      var views = new TreeMap<String, Order.View>();
      for (String id : seen) views.put(id, session.find(id));
      var snapshot =
          new Snapshot(
              account,
              query,
              start,
              System.currentTimeMillis(),
              orders && completed,
              executions,
              positions,
              views,
              positionMap);
      session.recordRecovery(snapshot);
      if (!snapshot.complete()) throw new IllegalStateException("broker_query_timeout");
      return snapshot;
    } catch (RuntimeException e) {
      poisoned = true;
      session.block("reconciliation_required");
      throw e;
    } finally {
      wire.endQuery(request);
    }
  }

  private Order.View ingest(IbkrCallbacks.Notice notice) {
    var m = notice.data();
    if (notice.kind().equals("error")) {
      session.recordEvidence("error:" + Json.hash(m), m);
      session.block("broker_error_requires_review");
      throw new IllegalStateException("broker_error_requires_review");
    }
    if (!Set.of("order", "status", "execution").contains(notice.kind())) return null;
    if (m.containsKey("account") && !session.account().equals(m.get("account"))) return null;
    boolean execution = notice.kind().equals("execution");
    String eventId = execution ? "exec:" + m.get("executionId") : "callback:" + Json.hash(m);
    // Request IDs differ after reconnect; execution evidence itself is immutable.
    session.recordEvidence(eventId, m);
    Order.View local = null;
    for (var candidate : session.orders()) {
      if (candidate.binding().orderId() == integer(m, "orderId")
          && candidate.binding().clientId() == integer(m, "clientId")) {
        local = candidate;
        break;
      }
    }
    if (local == null) throw conflict("unmanaged_broker_order");
    if (m.containsKey("orderRef") && !local.binding().orderRef().equals(m.get("orderRef")))
      throw conflict("order_ref_mismatch");
    if (m.containsKey("conId")
        && (local.intent().conId() != integer(m, "conId")
            || !local.intent().currency().equals(m.get("currency"))
            || !"STK".equals(m.get("secType")))) throw conflict("contract_mismatch");
    if (notice.kind().equals("order")) {
      if (!local.intent().side().equals(m.get("side"))
          || local.intent().quantity().compareTo(number(m, "quantity")) != 0
          || !"LMT".equals(m.get("orderType"))
          || local.intent().limitPrice().compareTo(number(m, "limit")) != 0)
        throw conflict("order_parameters_mismatch");
    }
    if (session.hasAppliedEvent(local.intent().intentId(), eventId)) return local;
    BigDecimal filled = m.get("filled") == null ? local.filled() : number(m, "filled");
    Order.State state;
    if (execution) {
      String id = String.valueOf(m.get("executionId"));
      if (!id.endsWith(".01")) throw conflict("execution_correction_or_unknown_id");
      if (number(m, "shares").signum() <= 0
          || number(m, "price").signum() <= 0
          || !(local.intent().side().equals("BUY") ? "BOT" : "SLD").equals(m.get("side")))
        throw conflict("invalid_execution");
      filled = filled.max(local.filled());
      state =
          filled.compareTo(local.intent().quantity()) == 0
              ? Order.State.FILLED
              : Order.State.PARTIALLY_FILLED;
    } else {
      String status = String.valueOf(m.get("status"));
      if (Set.of("PendingSubmit", "ApiPending").contains(status)) return null;
      state =
          switch (status) {
            case "Submitted", "PreSubmitted", "PendingCancel" -> Order.State.ACCEPTED;
            case "Cancelled", "ApiCancelled" -> Order.State.CANCELLED;
            case "Filled" -> Order.State.FILLED;
            default -> throw conflict("ambiguous_order_status");
          };
      if (state == Order.State.FILLED && m.get("filled") == null)
        filled = local.intent().quantity();
      // IBKR may repeat an older status after an execution callback.
      filled = filled.max(local.filled());
    }
    long perm = ((Number) m.get("permId")).longValue();
    if (perm <= 0) throw conflict("permanent_identity_required");
    session.apply(local.intent().intentId(), new Order.Event(eventId, state, filled, perm));
    return session.find(local.intent().intentId());
  }

  private IllegalStateException conflict(String reason) {
    session.block("conflicting_broker_evidence");
    return new IllegalStateException(reason);
  }

  private static int integer(Map<String, Object> m, String field) {
    return ((Number) m.get(field)).intValue();
  }

  private static BigDecimal number(Map<String, Object> m, String field) {
    return new BigDecimal(String.valueOf(m.get(field)));
  }

  private static long remaining(long deadline) {
    return Math.max(1, (deadline - System.nanoTime()) / 1_000_000);
  }
}

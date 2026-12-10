package org.globalmarket.paper;

import com.ib.client.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Callbacks enqueue immutable values; only the account owner thread touches JDBC. */
public final class IbkrCallbacks extends DefaultEWrapper {
  record Notice(String kind, int requestId, Map<String, Object> data) {
    Notice {
      data = Collections.unmodifiableMap(new TreeMap<>(data));
    }
  }

  private final java.util.function.Supplier<java.time.Instant> clock;

  public IbkrCallbacks() {
    this(java.time.Instant::now);
  }

  IbkrCallbacks(java.util.function.Supplier<java.time.Instant> clock) {
    this.clock = clock;
  }

  private final BlockingQueue<Notice> queue = new ArrayBlockingQueue<>(10000);
  private volatile RuntimeException failure;
  final AtomicInteger nextId = new AtomicInteger(-1);
  volatile Set<String> accounts = Set.of();
  volatile Integer lastErrorCode;

  private void emit(String kind, int requestId, Map<String, Object> data) {
    if (!queue.offer(new Notice(kind, requestId, data)))
      failure = new IllegalStateException("callback_queue_overflow");
  }

  Notice next(long milliseconds) {
    if (failure != null) throw failure;
    try {
      return queue.poll(Math.max(1, milliseconds), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("interrupted", e);
    }
  }

  private void safe(Runnable action) {
    try {
      action.run();
    } catch (RuntimeException e) {
      failure = new IllegalStateException("invalid_broker_callback", e);
    }
  }

  @Override
  public void nextValidId(int id) {
    nextId.accumulateAndGet(id, Math::max);
  }

  @Override
  public void managedAccounts(String value) {
    accounts = Set.of(value.split(","));
  }

  @Override
  public void connectionClosed() {
    failure = new IllegalStateException("broker_connection_closed");
  }

  @Override
  public void error(Exception e) {
    failure = new IllegalStateException("broker_reader_error", e);
  }

  @Override
  public void error(String value) {
    failure = new IllegalStateException("broker_error");
  }

  @Override
  public void error(int id, long time, int code, String message, String advanced) {
    // Informational farm readiness codes do not establish order outcomes.
    if (Set.of(2104, 2106, 2107, 2108, 2158).contains(code)) return;
    lastErrorCode = code;
    emit(
        "error",
        id,
        Map.of(
            "id",
            id,
            "time",
            time,
            "code",
            code,
            "message",
            String.valueOf(message),
            "advanced",
            String.valueOf(advanced)));
  }

  private static Map<String, Object> contract(Contract c) {
    var m = new TreeMap<String, Object>();
    m.put("conId", c.conid());
    m.put("currency", c.currency());
    m.put("symbol", c.symbol());
    m.put("secType", c.getSecType());
    return m;
  }

  private void order(String kind, int id, Contract c, com.ib.client.Order o, OrderState state) {
    safe(
        () -> {
          nextId.accumulateAndGet(id + 1, Math::max);
          var m = contract(c);
          m.put("orderId", id);
          m.put("clientId", o.clientId());
          m.put("permId", o.permId());
          m.put("orderRef", o.orderRef());
          m.put("account", o.account());
          m.put("side", o.getAction());
          m.put("quantity", o.totalQuantity().value());
          m.put("limit", o.lmtPrice());
          m.put("orderType", o.getOrderType());
          m.put("status", state.getStatus());
          m.put(
              "filled",
              o.filledQuantity() != null && o.filledQuantity().isValid()
                  ? o.filledQuantity().value()
                  : null);
          emit(kind, -1, m);
        });
  }

  @Override
  public void openOrder(int id, Contract c, com.ib.client.Order o, OrderState state) {
    order("order", id, c, o, state);
  }

  @Override
  public void completedOrder(Contract c, com.ib.client.Order o, OrderState state) {
    order("order", o.orderId(), c, o, state);
  }

  @Override
  public void orderStatus(
      int id,
      String status,
      Decimal filled,
      Decimal remaining,
      double avg,
      long perm,
      int parent,
      double last,
      int client,
      String why,
      double cap) {
    safe(
        () -> {
          nextId.accumulateAndGet(id + 1, Math::max);
          emit(
              "status",
              -1,
              Map.of(
                  "orderId",
                  id,
                  "clientId",
                  client,
                  "permId",
                  perm,
                  "status",
                  status,
                  "filled",
                  filled.value(),
                  "remaining",
                  remaining.value(),
                  "averagePrice",
                  avg,
                  "lastPrice",
                  last));
        });
  }

  @Override
  public void execDetails(int requestId, Contract c, Execution e) {
    safe(
        () -> {
          var m = contract(c);
          m.put("orderId", e.orderId());
          m.put("clientId", e.clientId());
          m.put("permId", e.permId());
          m.put("orderRef", e.orderRef());
          m.put("account", e.acctNumber());
          m.put("executionId", e.execId());
          m.put("filled", e.cumQty().value());
          m.put("shares", e.shares().value());
          m.put("price", e.price());
          m.put("side", e.side());
          m.put("time", e.time());
          emit("execution", requestId, m);
        });
  }

  @Override
  public void positionMulti(
      int requestId, String account, String model, Contract c, Decimal pos, double avg) {
    safe(
        () -> {
          var m = contract(c);
          m.put("account", account);
          m.put("position", pos.value());
          m.put("averageCost", avg);
          emit("position", requestId, m);
        });
  }

  @Override
  public void openOrderEnd() {
    emit("ordersEnd", -1, Map.of());
  }

  @Override
  public void completedOrdersEnd() {
    emit("completedEnd", -1, Map.of());
  }

  @Override
  public void execDetailsEnd(int id) {
    emit("executionsEnd", id, Map.of());
  }

  @Override
  public void positionMultiEnd(int id) {
    emit("positionsEnd", id, Map.of());
  }

  @Override
  public void contractDetails(int id, ContractDetails details) {
    safe(
        () -> {
          var m = contract(details.contract());
          m.put("exchange", details.contract().exchange());
          m.put("primaryExchange", details.contract().primaryExch());
          m.put("minTick", details.minTick());
          m.put("liquidHours", details.liquidHours());
          m.put("timeZone", details.timeZoneId());
          emit("contract", id, m);
        });
  }

  @Override
  public void contractDetailsEnd(int id) {
    emit("contractsEnd", id, Map.of());
  }

  @Override
  public void marketDataType(int id, int type) {
    emit("marketDataType", id, Map.of("type", type));
  }

  @Override
  public void tickPrice(int id, int field, double price, TickAttrib attributes) {
    if (field == 1 || field == 2)
      emit(
          field == 1 ? "bid" : "ask",
          id,
          Map.of("price", price, "receivedAt", clock.get().toEpochMilli()));
  }

  @Override
  public void tickSnapshotEnd(int id) {
    emit("quoteEnd", id, Map.of());
  }

  @Override
  public void accountSummary(int id, String account, String tag, String value, String currency) {
    emit(
        "accountValue",
        id,
        Map.of("account", account, "tag", tag, "value", value, "currency", currency));
  }

  @Override
  public void accountSummaryEnd(int id) {
    emit("accountEnd", id, Map.of());
  }
}

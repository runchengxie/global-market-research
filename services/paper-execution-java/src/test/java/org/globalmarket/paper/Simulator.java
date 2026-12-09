package org.globalmarket.paper;

import java.math.BigDecimal;
import java.util.*;

final class Simulator implements Broker {
  boolean timeoutAfterAccept, hideOrders;
  boolean complete = true, positionsMatch = true;
  int submissions, next = 11;
  final Map<String, Order.View> orders = new HashMap<>();

  public void preflight(Order.Intent i) {}

  public Order.Binding reserve(Order.Intent i) {
    return new Order.Binding(7, next++, 0, i.intentId());
  }

  public Order.Event submit(Order.Intent i, Order.Binding b) {
    submissions++;
    var e = new Order.Event("accepted:" + i.intentId(), Order.State.ACCEPTED, BigDecimal.ZERO, 55);
    orders.put(
        i.intentId(),
        new Order.View(i, b, Order.State.SUBMISSION_UNKNOWN, BigDecimal.ZERO).apply(e));
    if (timeoutAfterAccept)
      throw new IllegalStateException("simulated_timeout_after_broker_accept");
    return e;
  }

  public void cancel(Order.View o) {
    orders.put(
        o.intent().intentId(),
        o.apply(
            new Order.Event("cancel", Order.State.CANCELLED, o.filled(), o.binding().permId())));
  }

  public Snapshot snapshot(String account) {
    return new Snapshot(
        account,
        UUID.randomUUID().toString(),
        1,
        2,
        complete,
        complete,
        complete,
        hideOrders ? Map.of() : orders,
        Map.of(
            1001,
            orders.values().stream()
                .map(Order.View::filled)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(positionsMatch ? BigDecimal.ZERO : BigDecimal.ONE)));
  }
}

package org.globalmarket.paper;

import java.math.BigDecimal;
import java.util.Map;

public interface Broker {
  void preflight(Order.Intent intent);

  Order.Binding reserve(Order.Intent intent);

  Order.Event submit(Order.Intent intent, Order.Binding binding);

  void cancel(Order.View order);

  Snapshot snapshot(String account);

  record Snapshot(
      String account,
      String queryId,
      long startedAt,
      long completedAt,
      boolean ordersEnd,
      boolean executionsEnd,
      boolean positionsEnd,
      Map<String, Order.View> orders,
      Map<Integer, BigDecimal> positions) {
    public Snapshot {
      orders = Map.copyOf(orders);
      positions = Map.copyOf(positions);
    }

    public boolean complete() {
      return queryId != null
          && !queryId.isBlank()
          && startedAt > 0
          && completedAt >= startedAt
          && ordersEnd
          && executionsEnd
          && positionsEnd;
    }
  }
}

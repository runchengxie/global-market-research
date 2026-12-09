package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderTest {
  static Order.Intent intent() {
    return new Order.Intent(
        "DU_TEST",
        "intent-1",
        "synthetic",
        "AAPL",
        "US",
        1001,
        "USD",
        "BUY",
        new BigDecimal("10"),
        new BigDecimal("100.25"));
  }

  @Test
  void rejectsNonPaperAndFractionalOrders() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Order.Intent(
                "U123", "i", "s", "A", "US", 1, "USD", "BUY", BigDecimal.ONE, BigDecimal.ONE));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Order.Intent(
                "DU_TEST",
                "i",
                "s",
                "A",
                "US",
                1,
                "USD",
                "BUY",
                new BigDecimal("1.2"),
                BigDecimal.ONE));
  }

  @Test
  void lateFillAfterCancelPreservesCancellationUntilFullyFilled() {
    var order =
        new Order.View(
            intent(),
            new Order.Binding(7, 11, 0, "intent-1"),
            Order.State.SUBMISSION_UNKNOWN,
            BigDecimal.ZERO);
    order = order.apply(new Order.Event("ack", Order.State.ACCEPTED, BigDecimal.ZERO, 55));
    order =
        order.apply(
            new Order.Event("partial", Order.State.PARTIALLY_FILLED, new BigDecimal("3"), 55));
    order = order.apply(new Order.Event("cancel", Order.State.CANCELLED, new BigDecimal("3"), 55));
    order =
        order.apply(new Order.Event("late", Order.State.PARTIALLY_FILLED, new BigDecimal("4"), 55));
    assertEquals(Order.State.CANCELLED, order.state());
    assertEquals(new BigDecimal("4"), order.filled());
    assertEquals(
        Order.State.FILLED,
        order
            .apply(new Order.Event("final", Order.State.FILLED, new BigDecimal("10"), 55))
            .state());
  }

  @Test
  void rejectsRegressingQuantityAndConflictingBrokerIdentity() {
    var order =
        new Order.View(
            intent(),
            new Order.Binding(7, 11, 55, "intent-1"),
            Order.State.PARTIALLY_FILLED,
            new BigDecimal("3"));
    assertThrows(
        IllegalArgumentException.class,
        () -> order.apply(new Order.Event("bad", Order.State.ACCEPTED, BigDecimal.ZERO, 55)));
    assertThrows(
        IllegalArgumentException.class,
        () -> order.apply(new Order.Event("bad", Order.State.FILLED, new BigDecimal("10"), 99)));
  }
}

package org.globalmarket.paper;

import java.math.BigDecimal;
import java.util.Set;

public final class Order {
  private Order() {}

  public enum State {
    SUBMISSION_UNKNOWN,
    ACCEPTED,
    PARTIALLY_FILLED,
    FILLED,
    CANCELLED,
    REJECTED
  }

  public record Intent(
      String account,
      String intentId,
      String strategyId,
      String symbol,
      String market,
      int conId,
      String currency,
      String side,
      BigDecimal quantity,
      BigDecimal limitPrice) {
    public Intent {
      require(account != null && account.matches("DU[A-Za-z0-9_]+"), "paper_account_required");
      require(intentId != null && intentId.matches("[A-Za-z0-9_-]{1,32}"), "invalid_intent_id");
      require(strategyId != null && !strategyId.isBlank(), "strategy_required");
      require(symbol != null && !symbol.isBlank() && conId > 0, "qualified_contract_required");
      require(Set.of("JP", "US").contains(market), "unsupported_market");
      require((market.equals("US") ? "USD" : "JPY").equals(currency), "currency_mismatch");
      require(Set.of("BUY", "SELL").contains(side), "invalid_side");
      require(
          quantity != null && quantity.signum() > 0 && quantity.stripTrailingZeros().scale() <= 0,
          "whole_positive_quantity_required");
      require(limitPrice != null && limitPrice.signum() > 0, "positive_limit_required");
      quantity = quantity.stripTrailingZeros();
      limitPrice = limitPrice.stripTrailingZeros();
    }
  }

  public record Binding(int clientId, int orderId, long permId, String orderRef) {
    public Binding {
      require(
          clientId > 0 && orderId >= 0 && permId >= 0 && orderRef != null && !orderRef.isBlank(),
          "invalid_broker_identity");
    }
  }

  public record Event(String eventId, State state, BigDecimal cumulativeFilled, long permId) {
    public Event {
      require(
          eventId != null
              && !eventId.isBlank()
              && state != null
              && cumulativeFilled != null
              && cumulativeFilled.signum() >= 0
              && permId >= 0,
          "invalid_event");
      cumulativeFilled = cumulativeFilled.stripTrailingZeros();
    }
  }

  public record View(Intent intent, Binding binding, State state, BigDecimal filled) {
    public View {
      filled = filled.stripTrailingZeros();
    }

    public View apply(Event e) {
      require(
          e.cumulativeFilled.compareTo(filled) >= 0
              && e.cumulativeFilled.compareTo(intent.quantity) <= 0,
          "invalid_fill_progression");
      require(
          e.permId == 0 || binding.permId == 0 || e.permId == binding.permId,
          "conflicting_perm_id");
      require(e.state != State.SUBMISSION_UNKNOWN, "cannot_restore_unknown");
      boolean full = e.cumulativeFilled.compareTo(intent.quantity) == 0;
      require(e.state != State.FILLED || full, "incomplete_fill");
      require(
          e.state != State.PARTIALLY_FILLED || (e.cumulativeFilled.signum() > 0 && !full),
          "invalid_partial_fill");
      require(e.state != State.REJECTED || e.cumulativeFilled.signum() == 0, "rejected_with_fills");
      require(state != State.REJECTED || e.state == State.REJECTED, "rejected_order_changed");
      State next = full ? State.FILLED : e.state;
      if (state == State.CANCELLED && next != State.FILLED) next = State.CANCELLED;
      if (state == State.FILLED) next = State.FILLED;
      if (next == State.ACCEPTED && e.cumulativeFilled.signum() > 0) next = State.PARTIALLY_FILLED;
      return new View(
          intent,
          new Binding(
              binding.clientId,
              binding.orderId,
              e.permId == 0 ? binding.permId : e.permId,
              binding.orderRef),
          next,
          e.cumulativeFilled);
    }

    public boolean terminal() {
      return Set.of(State.FILLED, State.CANCELLED, State.REJECTED).contains(state);
    }
  }

  static void require(boolean condition, String reason) {
    if (!condition) throw new IllegalArgumentException(reason);
  }
}

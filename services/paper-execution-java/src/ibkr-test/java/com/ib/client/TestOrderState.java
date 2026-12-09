package com.ib.client;

/** Official SDK exposes its callback state constructor only inside its package. */
public final class TestOrderState {
  private TestOrderState() {}

  public static OrderState submitted() {
    var state = new OrderState();
    state.status("Submitted");
    return state;
  }
}

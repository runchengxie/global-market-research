package org.globalmarket.paper;

import java.math.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.function.*;

/** Recheck reviewed, refreshed facts immediately before each send. */
public final class ExecutionSafety implements Consumer<Order.Intent> {
  private final Ledger.Session session;
  private final Supplier<Planner.Facts> facts;
  private final Supplier<Instant> now;
  private final Path killSwitch;

  public ExecutionSafety(
      Ledger.Session session,
      Supplier<Planner.Facts> facts,
      Supplier<Instant> now,
      Path killSwitch) {
    Order.require(killSwitch.isAbsolute(), "absolute_kill_switch_required");
    this.session = session;
    this.facts = facts;
    this.now = now;
    this.killSwitch = killSwitch;
  }

  @Override
  public void accept(Order.Intent intent) {
    session.assertHealthy();
    checkKillSwitch();
    var f = facts.get();
    var time = now.get();
    Order.require(
        !f.killSwitch()
            && f.account().equals(session.account())
            && intent.account().equals(f.account()),
        "paper_account_or_kill_switch_mismatch");
    Planner.fresh(f.at(), time, 15);
    var i = f.instruments().get(intent.symbol());
    Order.require(i != null, "qualified_instrument_required");
    Planner.validate(i, time);
    Order.require(
        i.conId() == intent.conId()
            && i.currency().equals(intent.currency())
            && i.lot() == Handoff.lot(intent.symbol())
            && intent.quantity().remainder(BigDecimal.valueOf(i.lot())).signum() == 0,
        "qualified_contract_or_lot_mismatch");
    BigDecimal tick = i.priceTick();
    Order.require(intent.limitPrice().remainder(tick).signum() == 0, "unsupported_price_tick");
    BigDecimal reference = intent.side().equals("BUY") ? i.ask() : i.bid();
    Order.require(
        intent
                .limitPrice()
                .subtract(reference)
                .abs()
                .divide(reference, MathContext.DECIMAL128)
                .compareTo(new BigDecimal("0.015"))
            <= 0,
        "limit_outside_quote_band");
    var expected = session.expectedPositions();
    Order.require(
        expected.getOrDefault(i.conId(), BigDecimal.ZERO).compareTo(i.position()) == 0,
        "position_changed");
    for (var open : session.orders())
      Order.require(
          open.terminal() || open.intent().intentId().equals(intent.intentId()),
          "unfinished_order_requires_reconciliation");
    BigDecimal notional = intent.quantity().multiply(intent.limitPrice()).multiply(i.fxToBase());
    Order.require(
        f.nav().signum() > 0
            && f.maxOrderNotional().signum() > 0
            && notional.compareTo(f.maxOrderNotional()) <= 0,
        "order_risk_limit");
    if (intent.side().equals("BUY")) {
      Order.require(
          intent.currency().equals(f.baseCurrency()) && i.fxToBase().compareTo(BigDecimal.ONE) == 0,
          "explicit_quote_currency_funding_required");
      Order.require(
          notional.multiply(new BigDecimal("1.005")).compareTo(f.settledCash()) <= 0,
          "insufficient_settled_cash");
    } else Order.require(intent.quantity().compareTo(i.position()) <= 0, "short_sale_forbidden");
    Planner.validate(i, now.get());
    session.assertHealthy();
    checkKillSwitch();
  }

  private void checkKillSwitch() {
    Order.require(
        Files.isDirectory(killSwitch.getParent())
            && Files.isReadable(killSwitch.getParent())
            && Files.notExists(killSwitch),
        "kill_switch_or_unreadable_control_directory");
  }
}

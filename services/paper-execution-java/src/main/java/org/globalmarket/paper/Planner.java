package org.globalmarket.paper;

import java.math.*;
import java.time.*;
import java.util.*;

/** Conservative whole-lot, long-only rebalance planning; no implicit FX orders. */
public final class Planner {
  private Planner() {}

  public record Instrument(
      int conId,
      String currency,
      int lot,
      BigDecimal bid,
      BigDecimal ask,
      Instant at,
      boolean live,
      boolean qualified,
      boolean sessionOpen,
      BigDecimal fxToBase,
      BigDecimal position,
      BigDecimal priceTick,
      Instant sessionClosesAt) {}

  public record Facts(
      String account,
      BigDecimal nav,
      BigDecimal settledCash,
      String baseCurrency,
      Instant at,
      Map<String, Instrument> instruments,
      BigDecimal maxOrderNotional,
      boolean killSwitch) {
    public Facts {
      instruments = Map.copyOf(instruments);
    }
  }

  public static List<Order.Intent> plan(Handoff h, Facts f, Instant now) {
    Order.require(
        !f.killSwitch
            && f.nav.signum() > 0
            && f.settledCash.signum() >= 0
            && f.maxOrderNotional.signum() > 0,
        "risk_preflight_failed");
    fresh(f.at, now, 15);
    fresh(h.asOf(), now, 86400);
    BigDecimal reserved = BigDecimal.ZERO;
    var result = new ArrayList<Order.Intent>();
    for (var target : h.targets()) {
      var instrument = f.instruments.get(target.symbol());
      Order.require(instrument != null, "instrument_facts_required");
      validate(instrument, now);
      Order.require(instrument.lot == Handoff.lot(target.symbol()), "contract_lot_mismatch");
      Order.require(
          (h.market().equals("US") ? "USD" : "JPY").equals(instrument.currency),
          "contract_currency_mismatch");
      Order.require(
          !instrument.currency.equals(f.baseCurrency)
              || instrument.fxToBase.compareTo(BigDecimal.ONE) == 0,
          "invalid_identity_fx");
      BigDecimal lot = BigDecimal.valueOf(instrument.lot);
      BigDecimal targetUnits =
          target.quantity() != null
              ? target.quantity()
              : f.nav
                  .multiply(target.weight())
                  .divide(
                      instrument.ask.multiply(instrument.fxToBase).multiply(lot),
                      0,
                      RoundingMode.FLOOR)
                  .multiply(lot);
      Order.require(
          targetUnits
                  .multiply(instrument.ask)
                  .multiply(instrument.fxToBase)
                  .compareTo(f.nav.multiply(target.weight()))
              <= 0,
          "quantity_exceeds_target_budget");
      BigDecimal delta = targetUnits.subtract(instrument.position);
      if (delta.signum() == 0) continue;
      BigDecimal limit = delta.signum() > 0 ? instrument.ask : instrument.bid;
      BigDecimal notional = delta.abs().multiply(limit).multiply(instrument.fxToBase);
      Order.require(notional.compareTo(f.maxOrderNotional) <= 0, "order_risk_limit");
      if (delta.signum() > 0) reserved = reserved.add(notional.multiply(new BigDecimal("1.005")));
      Order.require(reserved.compareTo(f.settledCash) <= 0, "insufficient_settled_cash");
      String id =
          Json.hash(List.of(h.targetSha256(), h.lineageSha256(), f.account, target.symbol()))
              .substring(0, 32);
      result.add(
          new Order.Intent(
              f.account,
              id,
              h.strategyId(),
              target.symbol(),
              h.market(),
              instrument.conId,
              instrument.currency,
              delta.signum() > 0 ? "BUY" : "SELL",
              delta.abs(),
              limit));
    }
    return List.copyOf(result);
  }

  static void validate(Instrument i, Instant now) {
    Order.require(
        i.qualified && i.sessionOpen && i.live && i.conId > 0 && i.lot > 0,
        "contract_session_or_live_quote_required");
    fresh(i.at, now, 15);
    Order.require(
        i.sessionClosesAt != null && now.isBefore(i.sessionClosesAt), "market_session_closed");
    Order.require(i.priceTick != null && i.priceTick.signum() > 0, "price_tick_required");
    Order.require(
        i.bid.signum() > 0
            && i.ask.compareTo(i.bid) >= 0
            && i.fxToBase.signum() > 0
            && i.position.signum() >= 0
            && i.position.remainder(BigDecimal.valueOf(i.lot)).signum() == 0,
        "invalid_quote_fx_or_position");
    Order.require(
        i.ask
                .subtract(i.bid)
                .divide(i.ask, MathContext.DECIMAL128)
                .compareTo(new BigDecimal("0.005"))
            <= 0,
        "wide_spread");
  }

  static void fresh(Instant at, Instant now, int seconds) {
    long age = Duration.between(at, now).toMillis();
    Order.require(age >= -1000 && age <= seconds * 1000L, "stale_or_future_data");
  }
}

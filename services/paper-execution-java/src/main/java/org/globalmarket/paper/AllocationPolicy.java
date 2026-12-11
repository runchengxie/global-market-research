package org.globalmarket.paper;

import java.math.*;
import java.time.*;

/**
 * Offline SGD-valued USD-equity policy. Arithmetic assumes Python's default Decimal context (28
 * significant digits, HALF_EVEN), including division before integral rounding.
 */
public final class AllocationPolicy {
  private static final MathContext MC = new MathContext(28, RoundingMode.HALF_EVEN);
  private static final BigDecimal ONE = BigDecimal.ONE;

  private AllocationPolicy() {}

  public record Policy(
      BigDecimal targetWeight,
      BigDecimal maxTargetSgd,
      int maxShares,
      BigDecimal referenceClose,
      LocalDate referenceDate,
      BigDecimal stockTick,
      BigDecimal fxTick,
      BigDecimal stockSpread,
      BigDecimal fxSpread,
      BigDecimal stockSlippage,
      BigDecimal fxSlippage,
      BigDecimal cashBuffer,
      BigDecimal referenceBand) {
    public Policy(
        BigDecimal targetWeight,
        BigDecimal maxTargetSgd,
        int maxShares,
        BigDecimal referenceClose,
        LocalDate referenceDate,
        BigDecimal stockTick,
        BigDecimal fxTick) {
      this(
          targetWeight,
          maxTargetSgd,
          maxShares,
          referenceClose,
          referenceDate,
          stockTick,
          fxTick,
          new BigDecimal(".005"),
          new BigDecimal(".003"),
          new BigDecimal(".002"),
          new BigDecimal(".0005"),
          new BigDecimal(".005"),
          new BigDecimal(".015"));
    }
  }

  public record Quote(BigDecimal bid, BigDecimal ask, Instant at, boolean live) {}

  public record Snapshot(
      BigDecimal navSgd,
      BigDecimal grossSgd,
      BigDecimal sgdCash,
      BigDecimal usdCash,
      BigDecimal sgdSettled,
      BigDecimal usdSettled,
      Quote stock,
      Quote fx,
      String accountCurrency,
      String stockCurrency,
      String fxPair) {
    public Snapshot(
        BigDecimal navSgd,
        BigDecimal grossSgd,
        BigDecimal sgdCash,
        BigDecimal usdCash,
        BigDecimal sgdSettled,
        BigDecimal usdSettled,
        Quote stock,
        Quote fx) {
      this(
          navSgd,
          grossSgd,
          sgdCash,
          usdCash,
          sgdSettled,
          usdSettled,
          stock,
          fx,
          "SGD",
          "USD",
          "USD/SGD");
    }
  }

  public record Plan(
      int shares,
      BigDecimal stockLimit,
      BigDecimal fxLimit,
      BigDecimal stockNotionalUsd,
      BigDecimal usdToBuy,
      BigDecimal sgdRequired,
      BigDecimal targetSgd) {}

  public static Plan compute(Policy p, Snapshot s, Instant now) {
    require(p != null, "invalid_policy");
    for (BigDecimal value :
        new BigDecimal[] {p.maxTargetSgd, p.referenceClose, p.stockTick, p.fxTick})
      number(value, true);
    require(
        number(p.targetWeight, false).signum() > 0 && p.targetWeight.compareTo(ONE) <= 0,
        "invalid_target_weight");
    require(p.maxShares >= 1, "invalid_share_cap");
    for (BigDecimal value :
        new BigDecimal[] {
          p.stockSpread, p.fxSpread, p.stockSlippage, p.fxSlippage, p.cashBuffer, p.referenceBand
        })
      require(
          number(value, false).compareTo(new BigDecimal(".05")) <= 0, "policy_tolerance_too_large");
    require(p.referenceDate != null, "invalid_reference_date");
    require(now != null, "timezone_required");
    require(
        p.referenceDate.isBefore(now.atZone(ZoneOffset.UTC).toLocalDate()),
        "invalid_reference_date");
    require(s != null, "invalid_snapshot");
    require(
        "SGD".equals(s.accountCurrency)
            && "USD".equals(s.stockCurrency)
            && "USD/SGD".equals(s.fxPair),
        "unsupported_currency_contract");
    BigDecimal nav = number(s.navSgd, true), gross = number(s.grossSgd, false);
    BigDecimal sgd = number(s.sgdCash, false).min(number(s.sgdSettled, false));
    BigDecimal usd = number(s.usdCash, false).min(number(s.usdSettled, false));
    validate(s.stock, now, p.stockSpread);
    validate(s.fx, now, p.fxSpread);
    require(
        s.stock
                .ask
                .divide(p.referenceClose, MC)
                .subtract(ONE, MC)
                .abs(MC)
                .compareTo(p.referenceBand)
            <= 0,
        "outside_reference_band");
    BigDecimal target = nav.multiply(p.targetWeight, MC);
    require(
        target.compareTo(p.maxTargetSgd) <= 0 && gross.compareTo(target) < 0,
        "target_out_of_bounds_or_reached");
    BigDecimal stockLimit =
        roundUp(s.stock.ask.multiply(ONE.add(p.stockSlippage, MC), MC), p.stockTick);
    BigDecimal fxLimit = roundUp(s.fx.ask.multiply(ONE.add(p.fxSlippage, MC), MC), p.fxTick);
    BigDecimal quantity =
        target
            .subtract(gross, MC)
            .divide(stockLimit.multiply(fxLimit, MC), MC)
            .setScale(0, RoundingMode.FLOOR);
    require(
        quantity.compareTo(ONE) >= 0 && quantity.compareTo(BigDecimal.valueOf(p.maxShares)) <= 0,
        "share_quantity_out_of_bounds");
    int shares = quantity.intValueExact();
    BigDecimal notional = BigDecimal.valueOf(shares).multiply(stockLimit, MC);
    BigDecimal buy =
        notional
            .multiply(ONE.add(p.cashBuffer, MC), MC)
            .subtract(usd, MC)
            .setScale(0, RoundingMode.CEILING)
            .max(BigDecimal.ZERO);
    BigDecimal required = buy.multiply(fxLimit, MC);
    require(
        required.compareTo(sgd) <= 0 && required.compareTo(p.maxTargetSgd) <= 0,
        "insufficient_settled_cash");
    return new Plan(shares, stockLimit, fxLimit, notional, buy, required, target);
  }

  private static BigDecimal number(BigDecimal value, boolean positive) {
    require(
        value != null && (positive ? value.signum() > 0 : value.signum() >= 0), "invalid_decimal");
    return value;
  }

  private static BigDecimal roundUp(BigDecimal value, BigDecimal tick) {
    return value.divide(tick, MC).setScale(0, RoundingMode.CEILING).multiply(tick, MC);
  }

  private static void validate(Quote q, Instant now, BigDecimal maxSpread) {
    require(q != null, "invalid_quote");
    BigDecimal bid = number(q.bid, true), ask = number(q.ask, true);
    require(q.at != null, "timezone_required");
    Duration age = Duration.between(q.at, now);
    require(
        q.live
            && age.compareTo(Duration.ofSeconds(-1)) >= 0
            && age.compareTo(Duration.ofSeconds(15)) <= 0,
        "fresh_live_quote_required");
    require(
        bid.compareTo(ask) <= 0 && ask.subtract(bid, MC).divide(ask, MC).compareTo(maxSpread) <= 0,
        "crossed_or_wide_quote");
  }

  private static void require(boolean condition, String code) {
    if (!condition) throw new IllegalArgumentException(code);
  }
}

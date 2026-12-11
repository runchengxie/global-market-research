package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;

class AllocationPolicyTest {
  static final Instant NOW = Instant.parse("2026-11-06T15:00:00Z");

  @Test
  void currencyAmountsAndTargetBoundsFailClosed() {
    var s = snapshot();
    for (String currency : new String[] {"USD", null}) {
      error(
          "unsupported_currency_contract",
          () ->
              AllocationPolicy.compute(
                  policy(),
                  new AllocationPolicy.Snapshot(
                      s.navSgd(),
                      s.grossSgd(),
                      s.sgdCash(),
                      s.usdCash(),
                      s.sgdSettled(),
                      s.usdSettled(),
                      s.stock(),
                      s.fx(),
                      currency,
                      "USD",
                      "USD/SGD"),
                  NOW));
    }
    for (BigDecimal nav : new BigDecimal[] {null, d("0"), d("-1")}) {
      error(
          "invalid_decimal",
          () ->
              AllocationPolicy.compute(
                  policy(),
                  new AllocationPolicy.Snapshot(
                      nav,
                      s.grossSgd(),
                      s.sgdCash(),
                      s.usdCash(),
                      s.sgdSettled(),
                      s.usdSettled(),
                      s.stock(),
                      s.fx()),
                  NOW));
    }
    error(
        "target_out_of_bounds_or_reached",
        () ->
            AllocationPolicy.compute(
                policy(),
                new AllocationPolicy.Snapshot(
                    s.navSgd(),
                    d("5000"),
                    s.sgdCash(),
                    s.usdCash(),
                    s.sgdSettled(),
                    s.usdSettled(),
                    s.stock(),
                    s.fx()),
                NOW));
    error(
        "share_quantity_out_of_bounds",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d(".5"),
                    d("20000"),
                    37,
                    d("100"),
                    LocalDate.of(2026, 11, 5),
                    d(".05"),
                    d(".0001")),
                s,
                NOW));
    error(
        "target_out_of_bounds_or_reached",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d(".5"),
                    d("4999"),
                    500,
                    d("100"),
                    LocalDate.of(2026, 11, 5),
                    d(".05"),
                    d(".0001")),
                s,
                NOW));
  }

  @Test
  void tolerancesAndPositivePolicyNumbersAreValidatedInOrder() {
    var p = policy();
    for (BigDecimal spread : new BigDecimal[] {d(".050001"), d("-.001"), null}) {
      error(
          spread == null || spread.signum() < 0 ? "invalid_decimal" : "policy_tolerance_too_large",
          () ->
              AllocationPolicy.compute(
                  new AllocationPolicy.Policy(
                      p.targetWeight(),
                      p.maxTargetSgd(),
                      p.maxShares(),
                      p.referenceClose(),
                      p.referenceDate(),
                      p.stockTick(),
                      p.fxTick(),
                      spread,
                      p.fxSpread(),
                      p.stockSlippage(),
                      p.fxSlippage(),
                      p.cashBuffer(),
                      p.referenceBand()),
                  null,
                  NOW));
    }
    error(
        "invalid_decimal",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d("0"), d("0"), 0, d("100"), LocalDate.of(2026, 11, 5), d(".05"), d(".0001")),
                null,
                NOW));
  }

  static BigDecimal d(String x) {
    return new BigDecimal(x);
  }

  static AllocationPolicy.Policy policy() {
    return new AllocationPolicy.Policy(
        d(".5"), d("20000"), 500, d("100"), LocalDate.of(2026, 11, 5), d(".05"), d(".0001"));
  }

  static AllocationPolicy.Quote stock(Instant at, boolean live) {
    return new AllocationPolicy.Quote(d("99.99"), d("100"), at, live);
  }

  static AllocationPolicy.Snapshot snapshot(
      BigDecimal sgd,
      BigDecimal usd,
      BigDecimal settledSgd,
      BigDecimal settledUsd,
      AllocationPolicy.Quote quote) {
    return new AllocationPolicy.Snapshot(
        d("10000"),
        d("0"),
        sgd,
        usd,
        settledSgd,
        settledUsd,
        quote,
        new AllocationPolicy.Quote(d("1.30"), d("1.301"), NOW, true));
  }

  static AllocationPolicy.Snapshot snapshot() {
    return snapshot(d("10000"), d("0"), d("10000"), d("0"), stock(NOW, true));
  }

  static void decimal(String expected, BigDecimal actual) {
    assertEquals(0, d(expected).compareTo(actual));
  }

  static void error(String code, Runnable call) {
    assertEquals(code, assertThrows(IllegalArgumentException.class, call::run).getMessage());
  }

  @Test
  void preservesSgdFundingAndTickRoundedBaseline() {
    var p = AllocationPolicy.compute(policy(), snapshot(), NOW);
    assertEquals(38, p.shares());
    decimal("100.20", p.stockLimit());
    decimal("1.3017", p.fxLimit());
    decimal("3807.60", p.stockNotionalUsd());
    decimal("3827", p.usdToBuy());
    decimal("4981.6059", p.sgdRequired());
    decimal("5000", p.targetSgd());
  }

  @Test
  void settledUsdAvoidsFxButUnsettledCashCannotFundIt() {
    var funded = snapshot(d("0"), d("4000"), d("0"), d("4000"), stock(NOW, true));
    var p = AllocationPolicy.compute(policy(), funded, NOW);
    decimal("0", p.usdToBuy());
    decimal("0", p.sgdRequired());
    error(
        "insufficient_settled_cash",
        () ->
            AllocationPolicy.compute(
                policy(), snapshot(d("10000"), d("4000"), d("1"), d("0"), stock(NOW, true)), NOW));
    error(
        "insufficient_settled_cash",
        () ->
            AllocationPolicy.compute(
                policy(), snapshot(d("1"), d("0"), d("10000"), d("0"), stock(NOW, true)), NOW));
  }

  @Test
  void exactFreshnessBoundariesAreInclusive() {
    for (Instant at : new Instant[] {NOW.minusSeconds(15), NOW.plusSeconds(1)})
      assertEquals(
          38,
          AllocationPolicy.compute(
                  policy(), snapshot(d("10000"), d("0"), d("10000"), d("0"), stock(at, true)), NOW)
              .shares());
    for (Instant at :
        new Instant[] {NOW.minusSeconds(15).minusNanos(1000), NOW.plusSeconds(1).plusNanos(1000)})
      error(
          "fresh_live_quote_required",
          () ->
              AllocationPolicy.compute(
                  policy(),
                  snapshot(d("10000"), d("0"), d("10000"), d("0"), stock(at, true)),
                  NOW));
  }

  @Test
  void unusableQuotesFailClosedBeforeTargetCalculation() {
    for (var q :
        new AllocationPolicy.Quote[] {
          stock(NOW, false),
          new AllocationPolicy.Quote(d("101"), d("100"), NOW, true),
          new AllocationPolicy.Quote(d("90"), d("100"), NOW, true),
          new AllocationPolicy.Quote(null, d("100"), NOW, true),
          stock(null, true)
        }) {
      String code =
          q.bid() == null
              ? "invalid_decimal"
              : q.at() == null
                  ? "timezone_required"
                  : !q.live() ? "fresh_live_quote_required" : "crossed_or_wide_quote";
      error(
          code,
          () ->
              AllocationPolicy.compute(
                  policy(), snapshot(d("10000"), d("0"), d("10000"), d("0"), q), NOW));
    }
  }

  @Test
  void invalidPolicyAndReferenceFailBeforeSnapshot() {
    error(
        "invalid_target_weight",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d("0"),
                    d("20000"),
                    500,
                    d("100"),
                    LocalDate.of(2026, 11, 5),
                    d(".05"),
                    d(".0001")),
                null,
                NOW));
    error(
        "invalid_share_cap",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d(".5"),
                    d("20000"),
                    0,
                    d("100"),
                    LocalDate.of(2026, 11, 5),
                    d(".05"),
                    d(".0001")),
                null,
                NOW));
    error(
        "invalid_reference_date",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d(".5"),
                    d("20000"),
                    500,
                    d("100"),
                    LocalDate.of(2026, 11, 6),
                    d(".05"),
                    d(".0001")),
                snapshot(),
                NOW));
    error(
        "outside_reference_band",
        () ->
            AllocationPolicy.compute(
                new AllocationPolicy.Policy(
                    d(".5"),
                    d("20000"),
                    500,
                    d("90"),
                    LocalDate.of(2026, 11, 5),
                    d(".05"),
                    d(".0001")),
                snapshot(),
                NOW));
    error("timezone_required", () -> AllocationPolicy.compute(policy(), snapshot(), null));
    error("invalid_policy", () -> AllocationPolicy.compute(null, snapshot(), NOW));
    error("invalid_snapshot", () -> AllocationPolicy.compute(policy(), null, NOW));
  }
}

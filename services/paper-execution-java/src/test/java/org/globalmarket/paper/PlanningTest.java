package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class PlanningTest {
  static final String TARGET =
      """
      {"schema_version":"1.0","strategy_id":"synthetic","market":"US","as_of":"2026-12-09T00:00:00Z","targets":[{"symbol":"AAPL.US","weight":"0.5"}]}
      """;
  static final Instant NOW = Instant.parse("2026-12-09T00:00:01Z");

  static Planner.Facts facts() {
    return new Planner.Facts(
        "DU_TEST",
        new BigDecimal("10000"),
        new BigDecimal("6000"),
        "USD",
        NOW,
        Map.of(
            "AAPL.US",
            new Planner.Instrument(
                1001,
                "USD",
                1,
                new BigDecimal("100"),
                new BigDecimal("100.25"),
                NOW,
                true,
                true,
                true,
                new BigDecimal("1"),
                new BigDecimal("10"),
                new BigDecimal("0.01"),
                NOW.plusSeconds(3600))),
        new BigDecimal("5000"),
        false);
  }

  @Test
  void targetWeightBecomesLotRoundedDeltaUsingExplicitCurrencyAndPosition() {
    var handoff = Handoff.parse(TARGET, "{\"strategy_id\":\"synthetic\"}");
    var orders = Planner.plan(handoff, facts(), NOW);
    assertEquals(1, orders.size());
    assertEquals(39, orders.getFirst().quantity().intValueExact());
    assertEquals("BUY", orders.getFirst().side());
    assertEquals(new BigDecimal("100.25"), orders.getFirst().limitPrice());
    assertEquals(orders, Planner.plan(handoff, facts(), NOW));
  }

  @Test
  void rejectsUnknownFieldsOverweightMarketsAndLineageConflict() {
    for (String bad :
        List.of(
            TARGET.replace("1.0", "2.0"),
            TARGET.replace("\"US\"", "\"HK\""),
            TARGET.replace("0.5", "1.5"),
            TARGET.replace("\"weight\":\"0.5\"", "\"weight\":0.5"),
            TARGET.replace("\"strategy_id\"", "\"unknown\"")))
      assertThrows(IllegalArgumentException.class, () -> Handoff.parse(bad, "{}"));
    assertThrows(
        IllegalArgumentException.class, () -> Handoff.parse(TARGET, "{\"strategy_id\":\"other\"}"));
    assertThrows(
        IllegalArgumentException.class,
        () -> Handoff.parse(TARGET.replace("\"market\":", "\"market\":\"JP\",\"market\":"), "{}"));
  }

  @Test
  void rejectsStaleQuotesMissingFactsKillSwitchAndInsufficientCash() {
    var h = Handoff.parse(TARGET, "{}");
    assertThrows(
        IllegalArgumentException.class, () -> Planner.plan(h, facts(), NOW.plusSeconds(16)));
    var f = facts();
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Planner.plan(
                h,
                new Planner.Facts(
                    f.account(),
                    f.nav(),
                    BigDecimal.ZERO,
                    f.baseCurrency(),
                    f.at(),
                    f.instruments(),
                    f.maxOrderNotional(),
                    false),
                NOW));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Planner.plan(
                h,
                new Planner.Facts(
                    f.account(),
                    f.nav(),
                    f.settledCash(),
                    f.baseCurrency(),
                    f.at(),
                    f.instruments(),
                    f.maxOrderNotional(),
                    true),
                NOW));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Planner.plan(
                h,
                new Planner.Facts(
                    f.account(),
                    f.nav(),
                    f.settledCash(),
                    f.baseCurrency(),
                    f.at(),
                    Map.of(),
                    f.maxOrderNotional(),
                    false),
                NOW));
  }

  @Test
  void repeatedHandoffKeepsIntentIdentityWhenFactsRefresh() {
    var h = Handoff.parse(TARGET, "{}");
    var f = facts();
    var refreshed =
        new Planner.Facts(
            f.account(),
            f.nav(),
            f.settledCash(),
            f.baseCurrency(),
            f.at().plusSeconds(1),
            f.instruments(),
            f.maxOrderNotional(),
            false);
    assertEquals(
        Planner.plan(h, f, NOW).getFirst().intentId(),
        Planner.plan(h, refreshed, NOW.plusSeconds(1)).getFirst().intentId());
  }

  @Test
  void sourceDigestBindsRawBytes() throws Exception {
    var expected =
        java.util.HexFormat.of()
            .formatHex(
                java.security.MessageDigest.getInstance("SHA-256")
                    .digest(TARGET.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    assertEquals(expected, Handoff.parse(TARGET, "{}").targetSha256());
  }
}

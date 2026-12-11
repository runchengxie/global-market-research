package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AllocationCliTest {
  @TempDir Path directory;
  static final String POLICY =
      """
      {"target_weight":".5","max_target_sgd":"20000","max_shares":500,
       "reference_close":"100","reference_date":"2026-12-10","stock_tick":".05","fx_tick":".0001",
       "stock_spread":".005","fx_spread":".003","stock_slippage":".002","fx_slippage":".0005",
       "cash_buffer":".005","reference_band":".015"}
      """;
  static final String SNAPSHOT =
      """
      {"nav_sgd":"10000","gross_sgd":"0","sgd_cash":"10000","usd_cash":"0",
       "sgd_settled":"10000","usd_settled":"0","account_currency":"SGD","stock_currency":"USD","fx_pair":"USD/SGD",
       "stock":{"bid":"99.99","ask":"100","at":"2026-12-11T15:00:00Z","live":true},
       "fx":{"bid":"1.30","ask":"1.301","at":"2026-12-11T15:00:00Z","live":true}}
      """;

  String run(String policy, String snapshot) throws Exception {
    Path p = directory.resolve("policy.json"), s = directory.resolve("snapshot.json");
    Files.writeString(p, policy);
    Files.writeString(s, snapshot);
    return Cli.run(
        new String[] {"allocation-plan", p.toString(), s.toString(), "2026-12-11T15:00:00Z"});
  }

  @Test
  void describesIocFundingBeforeStockWhileRemainingDisconnected() throws Exception {
    var r = Json.MAPPER.readTree(run(POLICY, SNAPSHOT));
    assertEquals("disabled", r.get("execution").asText());
    assertEquals("not_connected", r.get("broker").asText());
    assertFalse(r.get("cutoverReady").asBoolean());
    assertFalse(r.get("ordersEnabled").asBoolean());
    assertEquals(38, r.get("plan").get("shares").asInt());
    assertEquals("fx", r.get("legs").get(0).get("stage").asText());
    assertEquals("IOC", r.get("legs").get(0).get("time_in_force").asText());
    assertEquals("IOC", r.get("legs").get(1).get("time_in_force").asText());
    assertTrue(r.get("legs").get(1).get("requires_confirmed_fx_fill").asBoolean());
    assertEquals(Json.sha256(POLICY), r.get("policy_sha256").asText());
  }

  @Test
  void doesNotCoerceDecimalNumbersOrFractionalCaps() {
    assertThrows(
        IllegalArgumentException.class, () -> run(POLICY.replace("\".5\"", "0.5"), SNAPSHOT));
    assertThrows(
        IllegalArgumentException.class, () -> run(POLICY.replace("500", "500.5"), SNAPSHOT));
    assertThrows(
        IllegalArgumentException.class, () -> run(POLICY, SNAPSHOT.replace("true", "\"true\"")));
  }
}

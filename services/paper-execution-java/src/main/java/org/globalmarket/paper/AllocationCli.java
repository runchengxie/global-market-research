package org.globalmarket.paper;

import com.fasterxml.jackson.databind.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Offline policy bridge. Leg descriptions are not broker commands. */
final class AllocationCli {
  private AllocationCli() {}

  static String run(String policyFile, String snapshotFile, String at) throws Exception {
    String policyText = read(policyFile), snapshotText = read(snapshotFile);
    var policy = Json.MAPPER.readTree(policyText);
    var snapshot = Json.MAPPER.readTree(snapshotText);
    decimals(
        policy,
        List.of(
            "target_weight",
            "max_target_sgd",
            "reference_close",
            "stock_tick",
            "fx_tick",
            "stock_spread",
            "fx_spread",
            "stock_slippage",
            "fx_slippage",
            "cash_buffer",
            "reference_band"));
    Order.require(
        policy.path("max_shares").isIntegralNumber() && policy.path("max_shares").canConvertToInt(),
        "invalid_share_cap");
    text(policy, "reference_date");
    decimals(
        snapshot,
        List.of("nav_sgd", "gross_sgd", "sgd_cash", "usd_cash", "sgd_settled", "usd_settled"));
    for (String field : List.of("account_currency", "stock_currency", "fx_pair"))
      text(snapshot, field);
    for (String field : List.of("stock", "fx")) {
      var quote = snapshot.path(field);
      decimals(quote, List.of("bid", "ask"));
      text(quote, "at");
      Order.require(quote.path("live").isBoolean(), "invalid_quote");
    }
    var mapper = Json.MAPPER.copy().setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
    var p =
        AllocationPolicy.compute(
            mapper.treeToValue(policy, AllocationPolicy.Policy.class),
            mapper.treeToValue(snapshot, AllocationPolicy.Snapshot.class),
            Instant.parse(at));
    var values = new LinkedHashMap<String, Object>();
    values.put("shares", p.shares());
    values.put("stock_limit", p.stockLimit().toPlainString());
    values.put("fx_limit", p.fxLimit().toPlainString());
    values.put("stock_notional_usd", p.stockNotionalUsd().toPlainString());
    values.put("usd_to_buy", p.usdToBuy().toPlainString());
    values.put("sgd_required", p.sgdRequired().toPlainString());
    values.put("target_sgd", p.targetSgd().toPlainString());
    boolean funding = p.usdToBuy().signum() > 0;
    var legs = new ArrayList<Map<String, Object>>();
    if (funding)
      legs.add(
          Map.of(
              "stage",
              "fx",
              "pair",
              "USD/SGD",
              "side",
              "BUY",
              "quantity",
              p.usdToBuy().toPlainString(),
              "limit_price",
              p.fxLimit().toPlainString(),
              "time_in_force",
              "IOC",
              "requires_fresh_checks",
              true));
    legs.add(
        Map.of(
            "stage",
            "stock",
            "side",
            "BUY",
            "quantity",
            p.shares(),
            "limit_price",
            p.stockLimit().toPlainString(),
            "time_in_force",
            "IOC",
            "requires_confirmed_fx_fill",
            funding,
            "requires_fresh_checks",
            true));
    return Json.write(
        Map.of(
            "schema_version",
            "paper.allocation.plan.v1",
            "execution",
            "disabled",
            "broker",
            "not_connected",
            "ordersEnabled",
            false,
            "cutoverReady",
            false,
            "policy_sha256",
            Json.sha256(policyText),
            "snapshot_sha256",
            Json.sha256(snapshotText),
            "plan",
            values,
            "legs",
            legs,
            "unverified",
            List.of(
                "broker_fx_contract",
                "ioc_transport",
                "durable_stage_orchestration",
                "live_recovery",
                "cutover")));
  }

  static void decimals(JsonNode object, List<String> fields) {
    Order.require(object.isObject(), "object_required");
    for (String field : fields) text(object, field);
  }

  static void text(JsonNode object, String field) {
    Order.require(object.path(field).isTextual(), "text_field_required");
  }

  static String read(String name) throws Exception {
    Path p = Path.of(name);
    Order.require(Files.size(p) <= 4 * 1024 * 1024, "input_too_large");
    return Files.readString(p);
  }
}

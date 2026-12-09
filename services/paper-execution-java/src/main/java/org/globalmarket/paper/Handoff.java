package org.globalmarket.paper;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public record Handoff(
    String strategyId,
    String market,
    Instant asOf,
    List<Target> targets,
    String targetSha256,
    String lineageSha256) {
  public record Target(String symbol, BigDecimal weight, BigDecimal quantity) {}

  public Handoff {
    targets = List.copyOf(targets);
  }

  public static Handoff parse(String targetJson, String lineageJson) {
    try {
      JsonNode root = Json.MAPPER.readTree(targetJson), lineage = Json.MAPPER.readTree(lineageJson);
      Order.require(root.isObject() && lineage.isObject(), "object_required");
      only(root, Set.of("schema_version", "strategy_id", "market", "as_of", "targets"));
      Order.require(text(root, "schema_version").equals("1.0"), "unsupported_schema");
      String strategy = text(root, "strategy_id").trim(), market = text(root, "market");
      Order.require(
          !strategy.isBlank() && Set.of("JP", "US").contains(market), "invalid_strategy_or_market");
      OffsetDateTime at = OffsetDateTime.parse(text(root, "as_of"));
      Order.require(at.getOffset().equals(ZoneOffset.UTC), "utc_required");
      for (String field : List.of("strategy_id", "market"))
        if (lineage.has(field) && !lineage.get(field).isNull())
          Order.require(lineage.get(field).equals(root.get(field)), "lineage_identity_mismatch");
      JsonNode values = root.get("targets");
      Order.require(values != null && values.isArray() && !values.isEmpty(), "targets_required");
      var targets = new ArrayList<Target>();
      var seen = new HashSet<String>();
      BigDecimal total = BigDecimal.ZERO;
      for (var value : values) {
        only(value, Set.of("symbol", "weight", "quantity"));
        String symbol = text(value, "symbol").trim().toUpperCase(Locale.ROOT);
        Order.require(
            symbol.matches("[A-Z0-9]{1,12}\\." + (market.equals("JP") ? "T" : "US"))
                && seen.add(symbol),
            "invalid_or_duplicate_symbol");
        BigDecimal weight = decimal(value, "weight", "^(0|0\\.[0-9]+|1(?:\\.0+)?)$");
        BigDecimal quantity =
            value.has("quantity") ? decimal(value, "quantity", "^[0-9]+(?:\\.[0-9]+)?$") : null;
        if (quantity != null)
          Order.require(
              quantity.remainder(BigDecimal.valueOf(lot(symbol))).signum() == 0,
              "invalid_quantity_lot");
        targets.add(new Target(symbol, weight, quantity));
        total = total.add(weight);
      }
      Order.require(total.compareTo(BigDecimal.ONE) <= 0, "overallocated_weights");
      return new Handoff(
          strategy,
          market,
          at.toInstant(),
          targets,
          Json.sha256(targetJson),
          Json.sha256(lineageJson));
    } catch (IllegalArgumentException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalArgumentException("invalid_handoff", e);
    }
  }

  static int lot(String symbol) {
    return symbol.endsWith(".US")
            || Set.of("1306.T", "1320.T", "1321.T", "1348.T", "2558.T", "2568.T", "2569.T")
                .contains(symbol)
        ? 1
        : 100;
  }

  private static void only(JsonNode node, Set<String> allowed) {
    Order.require(node.isObject(), "object_required");
    node.fieldNames().forEachRemaining(k -> Order.require(allowed.contains(k), "unknown_field"));
  }

  private static String text(JsonNode node, String key) {
    var v = node.get(key);
    Order.require(v != null && v.isTextual(), "text_field_required");
    return v.textValue();
  }

  private static BigDecimal decimal(JsonNode node, String field, String pattern) {
    String raw = text(node, field);
    Order.require(raw.matches(pattern), "decimal_string_required");
    return new BigDecimal(raw);
  }
}

package org.globalmarket.paper;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;

abstract class DatabaseTest {
  String url;
  Ledger ledger;

  @BeforeEach
  void database() throws Exception {
    String base =
        Objects.requireNonNull(
            System.getenv("PAPER_TEST_JDBC_URL"), "isolated PostgreSQL test URL required");
    String schema = "paper_test_" + UUID.randomUUID().toString().replace("-", "");
    try (var c = DriverManager.getConnection(base);
        var s = c.createStatement()) {
      s.execute("create schema " + schema);
    }
    url = base + (base.contains("?") ? "&" : "?") + "currentSchema=" + schema;
    ledger = new Ledger(url);
    try (var s = ledger.account("DU_TEST")) {
      s.initializePositions(Map.of(1001, BigDecimal.ZERO));
    }
  }
}

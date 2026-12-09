package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import com.ib.client.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class IbkrFactsTest extends DatabaseTest {
  static final Instant NOW = Instant.parse("2026-12-09T15:00:00Z");

  @Test
  void obtainsQualifiedContractLiveQuoteAndBaseCurrencyFunds() {
    try (var s = ledger.account("DU_TEST")) {
      var cb = new IbkrCallbacks(() -> NOW);
      var wire = new DataWire(cb);
      var provider =
          new IbkrFacts(
              s,
              cb,
              wire,
              List.of("AAPL.US"),
              new BigDecimal("5000"),
              () -> NOW,
              Duration.ofMillis(100));
      var f = provider.get();
      assertEquals("USD", f.baseCurrency());
      assertEquals(new BigDecimal("10000"), f.nav());
      assertEquals(1001, f.instruments().get("AAPL.US").conId());
      assertTrue(f.instruments().get("AAPL.US").sessionOpen());
      assertEquals(new BigDecimal("0.05"), f.instruments().get("AAPL.US").priceTick());
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {"delayed", "closed", "ambiguous", "foreign-currency", "incomplete"})
  void rejectsUnsafeBrokerFacts(String failure) {
    try (var s = ledger.account("DU_TEST")) {
      var cb = new IbkrCallbacks(() -> NOW);
      var wire = new DataWire(cb);
      wire.failure = failure;
      var provider =
          new IbkrFacts(
              s,
              cb,
              wire,
              List.of("AAPL.US"),
              new BigDecimal("5000"),
              () -> NOW,
              Duration.ofMillis(30));
      assertThrows(IllegalStateException.class, provider::get);
      assertTrue(s.blocked());
    }
  }

  @Test
  void quoteWaitCrossingTheCloseMustNotReturnAnOpenSession() {
    try (var s = ledger.account("DU_TEST")) {
      var at =
          new java.util.concurrent.atomic.AtomicReference<>(Instant.parse("2026-12-09T20:59:59Z"));
      var cb = new IbkrCallbacks(at::get);
      var wire =
          new DataWire(cb) {
            @Override
            public void quote(int id, int conId, String currency) {
              super.quote(id, conId, currency);
              at.set(Instant.parse("2026-12-09T21:00:00Z"));
            }
          };
      var provider =
          new IbkrFacts(
              s,
              cb,
              wire,
              List.of("AAPL.US"),
              new BigDecimal("5000"),
              at::get,
              Duration.ofMillis(100));
      assertThrows(IllegalStateException.class, provider::get);
    }
  }

  @Test
  void multipleStreamingQuotesFinishWithoutSnapshotEnd() {
    try (var session = ledger.account("DU_TEST")) {
      var cb = new IbkrCallbacks(() -> NOW);
      var provider =
          new IbkrFacts(
              session,
              cb,
              new DataWire(cb),
              List.of("AAPL.US", "MSFT.US"),
              new BigDecimal("5000"),
              () -> NOW,
              Duration.ofMillis(100));
      var facts = provider.get();
      assertEquals(2, facts.instruments().size());
      assertEquals(1002, facts.instruments().get("MSFT.US").conId());
    }
  }

  @Test
  void staleStreamingFieldsAreNotRelabelledWithTheQueryCompletionTime() {
    try (var session = ledger.account("DU_TEST")) {
      var cb = new IbkrCallbacks(() -> NOW.minusSeconds(16));
      var provider =
          new IbkrFacts(
              session,
              cb,
              new DataWire(cb),
              List.of("AAPL.US"),
              new BigDecimal("5000"),
              () -> NOW,
              Duration.ofMillis(100));
      assertThrows(IllegalStateException.class, provider::get);
    }
  }

  @Test
  void rejectsClosedAndMalformedSessions() {
    assertTrue(IbkrFacts.sessionOpen("20261209:0930-20261209:1600", "US/Eastern", NOW));
    assertFalse(IbkrFacts.sessionOpen("20261209:CLOSED", "US/Eastern", NOW));
    assertFalse(
        IbkrFacts.sessionOpen(
            "20261209:0930-20261209:1600", "US/Eastern", Instant.parse("2026-12-09T21:00:00Z")));
    assertThrows(
        IllegalArgumentException.class,
        () -> IbkrFacts.sessionOpen("unrecognized", "US/Eastern", NOW));
  }

  static class DataWire implements IbkrFacts.Wire {
    final IbkrCallbacks cb;
    String failure = "";

    DataWire(IbkrCallbacks cb) {
      this.cb = cb;
    }

    public void assertConnected() {}

    public void qualify(int id, String symbol) {
      var c = new Contract();
      c.conid(symbol.equals("MSFT.US") ? 1002 : 1001);
      c.symbol(symbol.substring(0, symbol.lastIndexOf('.')));
      c.currency("USD");
      c.secType("STK");
      var details = new ContractDetails();
      details.contract(c);
      details.minTick(0.05);
      details.timeZoneId("US/Eastern");
      details.liquidHours(
          failure.equals("closed") ? "20261209:CLOSED" : "20261209:0930-20261209:1600");
      cb.contractDetails(id, details);
      if (failure.equals("ambiguous")) cb.contractDetails(id, details);
      cb.contractDetailsEnd(id);
    }

    public void quote(int id, int conId, String currency) {
      cb.marketDataType(id, failure.equals("delayed") ? 3 : 1);
      cb.tickPrice(id, 1, 100, new TickAttrib());
      if (!failure.equals("incomplete")) cb.tickPrice(id, 2, 100.25, new TickAttrib());
    }

    public void accountFacts(int id, String account) {
      String currency = failure.equals("foreign-currency") ? "SGD" : "USD";
      cb.accountSummary(id, account, "NetLiquidation", "10000", currency);
      cb.accountSummary(id, account, "SettledCash", "6000", currency);
      cb.accountSummaryEnd(id);
      var c = new Contract();
      c.conid(1001);
      c.symbol("AAPL");
      c.currency("USD");
      c.secType("STK");
      cb.positionMulti(id, account, "", c, Decimal.get(0), 0);
      cb.positionMultiEnd(id);
    }

    public void endFacts(int id) {}

    public void endQuote(int id) {}
  }
}

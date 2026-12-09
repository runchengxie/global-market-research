package org.globalmarket.paper;

import java.math.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;

/** Broker-sourced, bounded read-only preflight. Supports funded base-currency equities only. */
public final class IbkrFacts implements Supplier<Planner.Facts> {
  public interface Wire {
    void assertConnected();

    void qualify(int id, String symbol);

    void quote(int id, int conId, String currency);

    void accountFacts(int id, String account);

    void endFacts(int id);

    void endQuote(int id);
  }

  private final Ledger.Session session;
  private final IbkrCallbacks callbacks;
  private final Wire wire;
  private final List<String> symbols;
  private final BigDecimal maxNotional;
  private final Supplier<Instant> clock;
  private final Duration timeout;
  private final AtomicInteger requests = new AtomicInteger(20000);
  private boolean poisoned;

  public IbkrFacts(
      Ledger.Session session,
      IbkrCallbacks callbacks,
      Wire wire,
      List<String> symbols,
      BigDecimal maxNotional,
      Supplier<Instant> clock,
      Duration timeout) {
    this.session = session;
    this.callbacks = callbacks;
    this.wire = wire;
    this.symbols = List.copyOf(symbols);
    this.maxNotional = maxNotional;
    this.clock = clock;
    this.timeout = timeout;
    Order.require(
        !symbols.isEmpty()
            && new HashSet<>(symbols).size() == symbols.size()
            && maxNotional.signum() > 0
            && timeout.toMillis() > 0,
        "invalid_preflight_configuration");
  }

  @Override
  public Planner.Facts get() {
    session.assertHealthy();
    wire.assertConnected();
    if (poisoned) throw new IllegalStateException("facts_session_requires_reconnect");
    long began = clock.get().toEpochMilli();
    try {
      int accountRequest = requests.incrementAndGet();
      var values = new HashMap<String, BigDecimal>();
      var currencies = new HashSet<String>();
      var positions = new HashMap<Integer, BigDecimal>();
      boolean[] ends = {false, false};
      wire.accountFacts(accountRequest, session.account());
      try {
        await(
            accountRequest,
            n -> {
              switch (n.kind()) {
                case "accountValue" -> {
                  if (!session.account().equals(n.data().get("account")))
                    throw new IllegalArgumentException("account_mismatch");
                  String tag = String.valueOf(n.data().get("tag"));
                  if (Set.of("NetLiquidation", "SettledCash").contains(tag)) {
                    BigDecimal v = new BigDecimal(String.valueOf(n.data().get("value")));
                    BigDecimal old = values.putIfAbsent(tag, v);
                    Order.require(
                        old == null || old.compareTo(v) == 0, "account_changed_during_preflight");
                    currencies.add(String.valueOf(n.data().get("currency")));
                  }
                }
                case "position" -> {
                  Order.require(
                      session.account().equals(n.data().get("account")), "account_mismatch");
                  int id = ((Number) n.data().get("conId")).intValue();
                  BigDecimal qty = new BigDecimal(String.valueOf(n.data().get("position")));
                  BigDecimal old = positions.putIfAbsent(id, qty);
                  Order.require(
                      old == null || old.compareTo(qty) == 0, "position_changed_during_preflight");
                }
                case "accountEnd" -> ends[0] = true;
                case "positionsEnd" -> ends[1] = true;
                default -> throw new IllegalArgumentException("unexpected_account_callback");
              }
              return ends[0] && ends[1];
            });
      } finally {
        wire.endFacts(accountRequest);
      }
      Order.require(
          values.keySet().containsAll(Set.of("NetLiquidation", "SettledCash"))
              && currencies.size() == 1,
          "account_funds_incomplete");
      String base = currencies.iterator().next();
      var expected = session.expectedPositions();
      var all = new HashSet<>(expected.keySet());
      all.addAll(positions.keySet());
      for (int id : all)
        Order.require(
            expected
                    .getOrDefault(id, BigDecimal.ZERO)
                    .compareTo(positions.getOrDefault(id, BigDecimal.ZERO))
                == 0,
            "position_discrepancy");
      var instruments = new TreeMap<String, Planner.Instrument>();
      for (String symbol : symbols) {
        int contractRequest = requests.incrementAndGet();
        var contracts = new ArrayList<Map<String, Object>>();
        wire.qualify(contractRequest, symbol);
        await(
            contractRequest,
            n -> {
              if (n.kind().equals("contract")) contracts.add(n.data());
              return n.kind().equals("contractsEnd");
            });
        Order.require(contracts.size() == 1, "ambiguous_contract_qualification");
        var c = contracts.getFirst();
        String currency = String.valueOf(c.get("currency"));
        int conId = ((Number) c.get("conId")).intValue();
        Order.require(
            symbol.matches("[A-Z0-9]{1,12}\\.(US|T)")
                && symbol.substring(0, symbol.lastIndexOf('.')).equals(c.get("symbol"))
                && "STK".equals(c.get("secType"))
                && conId > 0,
            "contract_identity_mismatch");
        Order.require(
            currency.equals(symbol.endsWith(".US") ? "USD" : "JPY") && base.equals(currency),
            "explicit_base_currency_funding_required");
        Order.require(
            sessionOpen(
                String.valueOf(c.get("liquidHours")),
                String.valueOf(c.get("timeZone")),
                clock.get()),
            "market_session_closed");
        int quoteRequest = requests.incrementAndGet();
        var prices = new HashMap<String, BigDecimal>();
        int[] type = {0};
        var received = new HashMap<String, Instant>();
        wire.quote(quoteRequest, conId, currency);
        try {
          await(
              quoteRequest,
              n -> {
                if (n.kind().equals("marketDataType"))
                  type[0] = ((Number) n.data().get("type")).intValue();
                else if (n.kind().equals("bid") || n.kind().equals("ask")) {
                  prices.put(n.kind(), new BigDecimal(String.valueOf(n.data().get("price"))));
                  received.put(
                      n.kind(),
                      Instant.ofEpochMilli(((Number) n.data().get("receivedAt")).longValue()));
                }
                return type[0] != 0 && prices.keySet().containsAll(Set.of("bid", "ask"));
              });
        } finally {
          wire.endQuote(quoteRequest);
        }
        var sessionEnd =
            sessionEnd(
                String.valueOf(c.get("liquidHours")),
                String.valueOf(c.get("timeZone")),
                clock.get());
        Order.require(sessionEnd != null, "market_session_closed");
        Instant quoteAt = received.values().stream().min(Comparator.naturalOrder()).orElseThrow();
        Order.require(
            type[0] == 1 && prices.keySet().containsAll(Set.of("bid", "ask")),
            "fresh_live_quote_required");
        var i =
            new Planner.Instrument(
                conId,
                currency,
                Handoff.lot(symbol),
                prices.get("bid"),
                prices.get("ask"),
                quoteAt,
                true,
                true,
                true,
                BigDecimal.ONE,
                positions.getOrDefault(conId, BigDecimal.ZERO),
                new BigDecimal(String.valueOf(c.get("minTick"))),
                sessionEnd);
        Planner.validate(i, clock.get());
        instruments.put(symbol, i);
      }
      Planner.fresh(Instant.ofEpochMilli(began), clock.get(), 15);
      for (var instrument : instruments.values()) Planner.validate(instrument, clock.get());
      var facts =
          new Planner.Facts(
              session.account(),
              values.get("NetLiquidation"),
              values.get("SettledCash"),
              base,
              Instant.ofEpochMilli(began),
              instruments,
              maxNotional,
              false);
      Order.require(
          facts.nav().signum() > 0 && facts.settledCash().signum() >= 0, "invalid_account_funds");
      session.recordEvidence("preflight:" + UUID.randomUUID(), facts);
      return facts;
    } catch (RuntimeException e) {
      poisoned = true;
      session.block("reconciliation_required");
      throw new IllegalStateException("broker_preflight_failed", e);
    }
  }

  private void await(int request, Predicate<IbkrCallbacks.Notice> consumer) {
    long deadline = System.nanoTime() + timeout.toNanos();
    while (System.nanoTime() < deadline) {
      var n = callbacks.next(Math.max(1, (deadline - System.nanoTime()) / 1_000_000));
      if (n == null) continue;
      session.recordEvidence("facts:" + request + ":" + Json.hash(n), n);
      if (Set.of("order", "status", "execution", "error").contains(n.kind()))
        throw new IllegalStateException("broker_event_requires_reconciliation");
      if (n.requestId() == request && consumer.test(n)) return;
    }
    throw new IllegalStateException("broker_preflight_query_timeout");
  }

  public static boolean sessionOpen(String hours, String zone, Instant now) {
    return sessionEnd(hours, zone, now) != null;
  }

  private static Instant sessionEnd(String hours, String zone, Instant now) {
    ZoneId timezone = ZoneId.of(zone);
    var format = DateTimeFormatter.ofPattern("yyyyMMdd:HHmm");
    for (String day : hours.split(";")) {
      if (day.matches("[0-9]{8}:CLOSED")) continue;
      for (String interval : day.split(",")) {
        String[] bounds = interval.split("-");
        Order.require(bounds.length == 2, "unsupported_session_hours");
        var start = LocalDateTime.parse(bounds[0], format).atZone(timezone).toInstant();
        var end = LocalDateTime.parse(bounds[1], format).atZone(timezone).toInstant();
        Order.require(end.isAfter(start), "invalid_session_interval");
        if (!now.isBefore(start) && now.isBefore(end)) return end;
      }
    }
    return null;
  }
}

package org.globalmarket.paper;

import java.math.BigDecimal;
import java.util.*;

/** Narrow transport exposes no order, cancel, market-data or database operation. */
public final class ReadOnlyPaperProbe implements ProbeWorkflow.Connection {
  interface Wire extends AutoCloseable {
    void connect(ProbeWorkflow.Config config);

    void requestContract(int id, String symbol);

    @Override
    void close();
  }

  private final IbkrCallbacks callbacks;
  private final Wire wire;
  private boolean attempted;
  private String stage = "not_started", callbackKind, exchange, primary;
  private Integer expectedRequest, observedRequest, observedBrokerError;
  private final Set<ProbeWorkflow.ServiceWarning> serviceWarnings = new LinkedHashSet<>();

  @Override
  public ProbeWorkflow.Diagnostic diagnostic() {
    return new ProbeWorkflow.Diagnostic(
        stage,
        callbackKind,
        observedBrokerError != null
            ? observedBrokerError
            : Set.of("connection", "account_identity").contains(stage)
                ? callbacks.lastErrorCode
                : null,
        expectedRequest,
        observedRequest,
        safeVenue(exchange),
        safeVenue(primary),
        List.copyOf(serviceWarnings));
  }

  private static String safeVenue(String v) {
    return v != null && v.matches("[A-Z][A-Z0-9.]{0,15}") && !v.startsWith("DU") ? v : null;
  }

  public ReadOnlyPaperProbe() {
    callbacks = new IbkrCallbacks();
    wire =
        new Wire() {
          IbkrSocket socket;

          public void connect(ProbeWorkflow.Config c) {
            socket = new IbkrSocket(callbacks, c.account(), c.clientId(), true);
            socket.connect(
                c.host(), c.port(), true, java.time.Duration.ofSeconds(c.timeoutSeconds()));
          }

          public void requestContract(int id, String symbol) {
            socket.qualify(id, symbol);
          }

          public void close() {
            if (socket != null) socket.close();
          }
        };
  }

  ReadOnlyPaperProbe(IbkrCallbacks callbacks, Wire wire) {
    this.callbacks = callbacks;
    this.wire = wire;
  }

  @Override
  public List<ProbeWorkflow.Qualified> qualify(ProbeWorkflow.Config config) {
    if (attempted) throw new IllegalStateException("probe_connection_already_used");
    attempted = true;
    long deadline = System.nanoTime() + config.timeoutSeconds() * 1_000_000_000L;
    try {
      stage = "connection";
      wire.connect(config);
      stage = "account_identity";
      assertAccount(config);
      var result = new ArrayList<ProbeWorkflow.Qualified>();
      int request = 30000;
      for (String symbol : config.symbols()) {
        stage = "qualification";
        callbackKind = null;
        observedRequest = null;
        observedBrokerError = null;
        exchange = null;
        primary = null;
        int id = ++request;
        expectedRequest = id;
        wire.requestContract(id, symbol);
        var contracts = new ArrayList<Map<String, Object>>();
        boolean ended = false;
        while (System.nanoTime() < deadline) {
          var n = callbacks.next(Math.max(1, (deadline - System.nanoTime()) / 1_000_000));
          if (n == null) continue;
          if (n.kind().equals("error")
              && n.requestId() == -1
              && Integer.valueOf(2157).equals(n.data().get("code"))) {
            String message = String.valueOf(n.data().get("message"));
            String farm =
                message.substring(message.lastIndexOf(':') + 1).trim().toLowerCase(Locale.ROOT);
            if (!farm.matches("secdef[a-z0-9_-]{0,24}")) farm = null;
            var warning = new ProbeWorkflow.ServiceWarning(2157, farm);
            if (!serviceWarnings.contains(warning) && serviceWarnings.size() >= 64)
              throw new IllegalStateException("excessive_service_warnings");
            serviceWarnings.add(warning);
            // A global farm notice is not the result of this particular query.
            // Still require its matching contract and end marker within the same deadline.
            continue;
          }
          callbackKind = n.kind();
          observedRequest = n.requestId();
          if (n.kind().equals("error"))
            observedBrokerError = ((Number) n.data().get("code")).intValue();
          if (n.kind().equals("error") && Integer.valueOf(2157).equals(observedBrokerError))
            throw new IllegalStateException("security_definition_service_unavailable");
          if (Set.of("error", "order", "status", "execution").contains(n.kind()))
            throw new IllegalStateException("unexpected_broker_activity");
          if (n.requestId() != id) throw new IllegalStateException("unexpected_probe_request_id");
          if (n.kind().equals("contract")) contracts.add(n.data());
          else if (n.kind().equals("contractsEnd")) {
            ended = true;
            break;
          } else throw new IllegalStateException("unexpected_probe_callback");
        }
        if (!ended || contracts.size() != 1)
          throw new IllegalStateException("incomplete_or_ambiguous_qualification");
        stage = "contract_identity";
        var c = contracts.getFirst();
        String currency = symbol.endsWith(".US") ? "USD" : "JPY";
        int conId = ((Number) c.get("conId")).intValue();
        BigDecimal tick = new BigDecimal(String.valueOf(c.get("minTick")));
        if (conId <= 0
            || !currency.equals(c.get("currency"))
            || !"STK".equals(c.get("secType"))
            || !symbol.substring(0, symbol.lastIndexOf('.')).equals(c.get("symbol"))
            || tick.signum() <= 0) throw new IllegalStateException("qualified_contract_mismatch");
        exchange = String.valueOf(c.get("exchange"));
        primary = String.valueOf(c.get("primaryExchange"));
        boolean venue =
            symbol.endsWith(".T")
                ? exchange.equals("TSEJ") && primary.equals("TSEJ")
                : exchange.equals("SMART")
                    && Set.of("NASDAQ", "NYSE", "ARCA", "AMEX", "BATS", "IEX", "ISLAND")
                        .contains(primary);
        if (!venue) throw new IllegalStateException("qualified_exchange_mismatch");
        result.add(
            new ProbeWorkflow.Qualified(
                symbol,
                conId,
                currency,
                exchange,
                primary,
                tick.stripTrailingZeros().toPlainString()));
      }
      assertAccount(config);
      stage = "complete";
      return List.copyOf(result);
    } catch (RuntimeException e) {
      throw new IllegalStateException("paper_probe_not_verified", e);
    }
  }

  private void assertAccount(ProbeWorkflow.Config c) {
    if (!callbacks.accounts.contains(c.account())
        || callbacks.accounts.stream().anyMatch(a -> !a.startsWith("DU"))
        || callbacks.nextId.get() < 0)
      throw new IllegalStateException("managed_paper_account_not_verified");
  }

  @Override
  public void close() {
    wire.close();
  }
}

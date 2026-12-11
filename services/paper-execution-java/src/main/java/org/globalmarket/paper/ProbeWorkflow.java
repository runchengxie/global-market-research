package org.globalmarket.paper;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

/** Single-use, explicitly approved read-only Paper verification; never admits orders. */
public final class ProbeWorkflow {
  private ProbeWorkflow() {}

  public record Config(
      @JsonProperty("schema_version") String schemaVersion,
      String account,
      String host,
      int port,
      @JsonProperty("client_id") int clientId,
      List<String> symbols,
      @JsonProperty("timeout_seconds") int timeoutSeconds) {
    public Config {
      Order.require("paper.probe.config.v1".equals(schemaVersion), "unsupported_probe_config");
      Order.require(
          account != null
              && account.matches("DU[A-Za-z0-9_]+")
              && "127.0.0.1".equals(host)
              && (port == 4002 || port == 7497)
              && clientId > 0,
          "explicit_paper_identity_required");
      Order.require(
          symbols != null
              && !symbols.isEmpty()
              && symbols.size() <= 16
              && new HashSet<>(symbols).size() == symbols.size(),
          "bounded_unique_symbols_required");
      for (String symbol : symbols)
        Order.require(
            symbol != null && symbol.matches("[A-Z0-9]{1,12}\\.(US|T)"),
            "unsupported_probe_symbol");
      Order.require(timeoutSeconds >= 1 && timeoutSeconds <= 60, "bounded_timeout_required");
      symbols = List.copyOf(symbols);
    }
  }

  public record Request(
      String schemaVersion,
      String createdAt,
      String configPath,
      String requestPath,
      String configSha256,
      String runtimeSha256,
      String accountSha256,
      List<String> symbols,
      String host,
      int port,
      int clientId,
      int timeoutSeconds) {}

  public record Qualified(
      String symbol,
      int conId,
      String currency,
      String exchange,
      String primaryExchange,
      String minTick) {}

  public record Result(
      String schemaVersion,
      String requestSha256,
      String runtimeSha256,
      String accountSha256,
      String startedAt,
      String completedAt,
      String status,
      String failureCode,
      Diagnostic diagnostic,
      List<Qualified> contracts,
      boolean ordersEnabled,
      boolean cutoverReady,
      List<String> remainingGates) {}

  public record ServiceWarning(int brokerErrorCode, String farm) {}

  public record Diagnostic(
      String stage,
      String callbackKind,
      Integer brokerErrorCode,
      Integer expectedRequestId,
      Integer observedRequestId,
      String exchange,
      String primaryExchange,
      List<ServiceWarning> serviceWarnings) {
    public Diagnostic {
      serviceWarnings = serviceWarnings == null ? List.of() : List.copyOf(serviceWarnings);
    }

    public Diagnostic(
        String stage,
        String callbackKind,
        Integer brokerErrorCode,
        Integer expectedRequestId,
        Integer observedRequestId,
        String exchange,
        String primaryExchange) {
      this(
          stage,
          callbackKind,
          brokerErrorCode,
          expectedRequestId,
          observedRequestId,
          exchange,
          primaryExchange,
          List.of());
    }
  }

  public interface Connection extends AutoCloseable {
    List<Qualified> qualify(Config config) throws Exception;

    default Diagnostic diagnostic() {
      return null;
    }

    @Override
    void close();
  }

  public static String prepare(Path configPath, Path requestPath, String runtimeSha256)
      throws Exception {
    digest(runtimeSha256);
    String raw = ProbeFiles.readPrivate(configPath);
    var config = Json.read(raw, Config.class);
    ProbeFiles.writeNew(
        requestPath,
        new Request(
            "paper.probe.request.v1",
            Instant.now().toString(),
            configPath.toString(),
            requestPath.toString(),
            Json.sha256(raw),
            runtimeSha256,
            Json.sha256(config.account()),
            config.symbols(),
            config.host(),
            config.port(),
            config.clientId(),
            config.timeoutSeconds()));
    return Json.sha256(ProbeFiles.readPrivate(requestPath));
  }

  public static Result connect(
      Path requestPath, String approvedDigest, String runtimeSha256, Supplier<Connection> connector)
      throws Exception {
    String raw = ProbeFiles.readPrivate(requestPath);
    String requestDigest = Json.sha256(raw);
    digest(approvedDigest);
    digest(runtimeSha256);
    Order.require(requestDigest.equals(approvedDigest), "request_approval_mismatch");
    var request = Json.read(raw, Request.class);
    Order.require(
        "paper.probe.request.v1".equals(request.schemaVersion())
            && runtimeSha256.equals(request.runtimeSha256())
            && requestPath.toString().equals(request.requestPath()),
        "runtime_or_request_mismatch");
    Instant created = Instant.parse(request.createdAt());
    long age = java.time.Duration.between(created, Instant.now()).toSeconds();
    Order.require(age >= -1 && age <= 3600, "prepared_request_expired");
    String configRaw = ProbeFiles.readPrivate(Path.of(request.configPath()));
    Order.require(
        Json.sha256(configRaw).equals(request.configSha256()), "config_changed_after_review");
    var config = Json.read(configRaw, Config.class);
    Order.require(
        Json.sha256(config.account()).equals(request.accountSha256())
            && config.symbols().equals(request.symbols())
            && config.host().equals(request.host())
            && config.port() == request.port()
            && config.clientId() == request.clientId()
            && config.timeoutSeconds() == request.timeoutSeconds(),
        "request_config_mismatch");
    Path attempt = Path.of(requestPath + ".attempt.json"),
        report = Path.of(requestPath + ".result.json");
    ProbeFiles.external(report);
    if (Files.exists(attempt) || Files.exists(report))
      throw new IllegalStateException("probe_request_already_attempted");
    String started = Instant.now().toString();
    ProbeFiles.writeNew(
        attempt,
        Map.of(
            "schema_version",
            "paper.probe.attempt.v1",
            "request_sha256",
            requestDigest,
            "started_at",
            started));
    List<Qualified> contracts = List.of();
    Diagnostic diagnostic = null;
    String status = "not_verified", failure = "broker_probe_failed";
    try (var connection = connector.get()) {
      try {
        contracts = List.copyOf(connection.qualify(config));
      } finally {
        diagnostic = connection.diagnostic();
      }
      Order.require(contracts.size() == config.symbols().size(), "incomplete_qualification");
      var seen = new HashSet<String>();
      for (var c : contracts)
        Order.require(
            config.symbols().contains(c.symbol())
                && seen.add(c.symbol())
                && c.conId() > 0
                && (c.symbol().endsWith(".US") ? "USD" : "JPY").equals(c.currency())
                && new java.math.BigDecimal(c.minTick()).signum() > 0,
            "invalid_qualification");

    } catch (Exception e) {
      contracts = List.of();
      failure = safeFailureCode(e);
    }
    if (!contracts.isEmpty()) {
      status = "paper_connection_and_contracts_verified";
      failure = null;
    }
    var result =
        new Result(
            "paper.probe.result.v1",
            requestDigest,
            runtimeSha256,
            request.accountSha256(),
            started,
            Instant.now().toString(),
            status,
            failure,
            diagnostic,
            contracts,
            false,
            false,
            List.of(
                "supervised_order_lifecycle",
                "restart_and_reconciliation",
                "python_java_plan_parity",
                "single_executor_cutover"));
    ProbeFiles.writeNew(report, result);
    return result;
  }

  private static String safeFailureCode(Throwable error) {
    var known =
        Set.of(
            "security_definition_service_unavailable",
            "managed_paper_account_not_verified",
            "incomplete_or_ambiguous_qualification",
            "qualified_contract_mismatch",
            "qualified_exchange_mismatch",
            "unexpected_broker_activity",
            "unexpected_probe_request_id",
            "unexpected_probe_callback",
            "paper_connection_not_verified",
            "paper_connection_timeout",
            "paper_connection_failed",
            "paper_connection_interrupted",
            "broker_connection_closed",
            "invalid_broker_callback",
            "callback_queue_overflow");
    String code = "broker_probe_failed";
    for (int i = 0; i < 8 && error != null; i++, error = error.getCause())
      if (known.contains(String.valueOf(error.getMessage()))) code = error.getMessage();
    return code;
  }

  static void digest(String value) {
    Order.require(value != null && value.matches("[a-f0-9]{64}"), "sha256_required");
  }
}

package org.globalmarket.paper;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** PostgreSQL is authoritative; account sessions hold a connection-scoped advisory lock. */
public final class Ledger {
  private final String url;

  public Ledger(String url) {
    this.url = Objects.requireNonNull(url);
    try (var c = connect();
        var s = c.createStatement()) {
      s.execute(
          "create table if not exists paper_accounts(account text primary key, blocked boolean not"
              + " null default false, reason text, baseline jsonb)");
      s.execute(
          "create table if not exists paper_orders(account text not null references paper_accounts,"
              + " intent_id text not null, fingerprint text not null, client_id int not null,"
              + " order_id int not null, perm_id bigint not null, view jsonb not null, primary"
              + " key(account,intent_id), unique(account,client_id,order_id))");
      s.execute(
          "create unique index if not exists paper_perm_identity on paper_orders(account,perm_id)"
              + " where perm_id>0");
      s.execute(
          "create table if not exists paper_events(seq bigserial primary key, account text not"
              + " null, intent_id text not null, event_id text not null, payload jsonb not null,"
              + " initial boolean not null, at timestamptz not null default clock_timestamp(),"
              + " unique(account,event_id), foreign key(account,intent_id) references"
              + " paper_orders(account,intent_id))");
      s.execute(
          "create table if not exists paper_broker_evidence(account text not null, event_id text"
              + " not null, payload jsonb not null, at timestamptz not null default"
              + " clock_timestamp(), primary key(account,event_id))");
      s.execute(
          "create table if not exists paper_recovery(id bigserial primary key, account text not"
              + " null, evidence jsonb not null, at timestamptz not null default"
              + " clock_timestamp())");
    } catch (SQLException e) {
      throw failure(e);
    }
  }

  private Connection connect() throws SQLException {
    return DriverManager.getConnection(url);
  }

  public Session account(String account) {
    Order.require(account != null && account.matches("DU[A-Za-z0-9_]+"), "paper_account_required");
    Connection c = null;
    try {
      c = connect();
      try (var s = c.prepareStatement("select pg_try_advisory_lock(hashtextextended(?, 0))")) {
        s.setString(1, "gmr-paper:" + account);
        try (var r = s.executeQuery()) {
          r.next();
          if (!r.getBoolean(1)) throw new IllegalStateException("account_executor_already_active");
        }
      }
      try (var s =
          c.prepareStatement(
              "insert into paper_accounts(account) values (?) on conflict do nothing")) {
        s.setString(1, account);
        s.executeUpdate();
      }
      return new Session(c, account);
    } catch (Exception e) {
      if (c != null)
        try {
          c.close();
        } catch (SQLException ignored) {
        }
      throw failure(e);
    }
  }

  private static IllegalStateException failure(Exception e) {
    return e instanceof IllegalStateException x
        ? x
        : new IllegalStateException("ledger_operation_failed", e);
  }

  public static final class Session implements AutoCloseable {
    private final Connection c;
    private final String account;

    private Session(Connection c, String account) {
      this.c = c;
      this.account = account;
    }

    public String account() {
      return account;
    }

    public void assertHealthy() {
      try (var s = c.createStatement();
          var r = s.executeQuery("select 1")) {
        if (!r.next()) throw new IllegalStateException("ledger_unavailable");
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public boolean blocked() {
      try (var s = c.prepareStatement("select blocked from paper_accounts where account=?")) {
        s.setString(1, account);
        try (var r = s.executeQuery()) {
          r.next();
          return r.getBoolean(1);
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public void block(String reason) {
      try (var s =
          c.prepareStatement(
              "update paper_accounts set blocked=true, reason=? where account=? and (not blocked or"
                  + " reason in ('submission_unknown','reconciliation_required'))")) {
        s.setString(1, reason);
        s.setString(2, account);
        s.executeUpdate();
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    void assertReconciliationAllowed() {
      try (var q =
          c.prepareStatement("select reason from paper_accounts where account=? and blocked")) {
        q.setString(1, account);
        try (var r = q.executeQuery()) {
          if (r.next()
              && !Set.of("submission_unknown", "reconciliation_required").contains(r.getString(1)))
            throw new IllegalStateException("operator_review_required");
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public void initializePositions(Map<Integer, BigDecimal> positions) {
      Order.require(orders().isEmpty(), "orders_already_exist");
      try (var s =
          c.prepareStatement(
              "update paper_accounts set baseline=?::jsonb where account=? and baseline is null")) {
        s.setString(1, Json.write(positions));
        s.setString(2, account);
        if (s.executeUpdate() != 1) throw new IllegalStateException("baseline_already_initialized");
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public Map<Integer, BigDecimal> expectedPositions() {
      try (var s =
          c.prepareStatement("select baseline::text from paper_accounts where account=?")) {
        s.setString(1, account);
        try (var r = s.executeQuery()) {
          r.next();
          String raw = r.getString(1);
          if (raw == null) throw new IllegalStateException("reviewed_position_baseline_required");
          Map<Integer, BigDecimal> result = new TreeMap<>();
          Json.MAPPER
              .readTree(raw)
              .fields()
              .forEachRemaining(
                  e -> result.put(Integer.parseInt(e.getKey()), e.getValue().decimalValue()));
          for (var order : orders())
            result.merge(
                order.intent().conId(),
                order.intent().side().equals("BUY") ? order.filled() : order.filled().negate(),
                BigDecimal::add);
          return result;
        }
      } catch (Exception e) {
        throw failure(e);
      }
    }

    public Order.View find(String intentId) {
      try (var s =
          c.prepareStatement(
              "select view::text from paper_orders where account=? and intent_id=?")) {
        s.setString(1, account);
        s.setString(2, intentId);
        try (var r = s.executeQuery()) {
          return r.next() ? Json.read(r.getString(1), Order.View.class) : null;
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public List<Order.View> orders() {
      try (var s =
          c.prepareStatement(
              "select view::text from paper_orders where account=? order by intent_id")) {
        s.setString(1, account);
        try (var r = s.executeQuery()) {
          var result = new ArrayList<Order.View>();
          while (r.next()) result.add(Json.read(r.getString(1), Order.View.class));
          return List.copyOf(result);
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public boolean admit(Order.Intent intent, Order.Binding binding) {
      Order.require(
          account.equals(intent.account()) && intent.intentId().equals(binding.orderRef()),
          "account_or_order_ref_mismatch");
      var existing = find(intent.intentId());
      if (existing != null) {
        if (!existing.intent().equals(intent)) {
          block("conflicting_intent");
          throw new IllegalStateException("conflicting_intent");
        }
        return false;
      }
      if (blocked()) throw new IllegalStateException("account_requires_reconciliation");
      expectedPositions();
      var view = new Order.View(intent, binding, Order.State.SUBMISSION_UNKNOWN, BigDecimal.ZERO);
      return transaction(
          () -> {
            try (var s =
                c.prepareStatement("insert into paper_orders values (?,?,?,?,?,?,?::jsonb)")) {
              s.setString(1, account);
              s.setString(2, intent.intentId());
              s.setString(3, Json.hash(intent));
              s.setInt(4, binding.clientId());
              s.setInt(5, binding.orderId());
              s.setLong(6, binding.permId());
              s.setString(7, Json.write(view));
              s.executeUpdate();
            }
            insertEvent(intent.intentId(), "intent:" + intent.intentId(), Json.write(view), true);
            try (var s =
                c.prepareStatement(
                    "update paper_accounts set blocked=true, reason='submission_unknown' where"
                        + " account=?")) {
              s.setString(1, account);
              s.executeUpdate();
            }
            return true;
          });
    }

    public boolean apply(String intentId, Order.Event event) {
      var current = find(intentId);
      if (current == null) {
        block("unknown_intent_event");
        throw new IllegalStateException("unknown_intent_event");
      }
      String payload = Json.write(event);
      try (var s =
          c.prepareStatement(
              "select intent_id,payload::text from paper_events where account=? and event_id=?")) {
        s.setString(1, account);
        s.setString(2, event.eventId());
        try (var r = s.executeQuery()) {
          if (r.next()) {
            if (!intentId.equals(r.getString(1))
                || !Json.MAPPER.readTree(payload).equals(Json.MAPPER.readTree(r.getString(2))))
              throw new IllegalArgumentException("conflicting_duplicate_event");
            return false;
          }
        }
        var next = current.apply(event);
        return transaction(
            () -> {
              insertEvent(intentId, event.eventId(), payload, false);
              try (var update =
                  c.prepareStatement(
                      "update paper_orders set view=?::jsonb,perm_id=? where account=? and"
                          + " intent_id=?")) {
                update.setString(1, Json.write(next));
                update.setLong(2, next.binding().permId());
                update.setString(3, account);
                update.setString(4, intentId);
                update.executeUpdate();
              }
              return true;
            });
      } catch (Exception e) {
        block("conflicting_broker_evidence");
        throw failure(e);
      }
    }

    boolean hasAppliedEvent(String intentId, String eventId) {
      try (var q =
          c.prepareStatement(
              "select 1 from paper_events where account=? and intent_id=? and event_id=? and not"
                  + " initial")) {
        q.setString(1, account);
        q.setString(2, intentId);
        q.setString(3, eventId);
        try (var r = q.executeQuery()) {
          return r.next();
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public Order.View rebuild(String intentId) {
      try (var s =
          c.prepareStatement(
              "select payload::text,initial from paper_events where account=? and intent_id=? order"
                  + " by seq")) {
        s.setString(1, account);
        s.setString(2, intentId);
        try (var r = s.executeQuery()) {
          Order.View view = null;
          while (r.next())
            view =
                r.getBoolean(2)
                    ? Json.read(r.getString(1), Order.View.class)
                    : Objects.requireNonNull(view)
                        .apply(Json.read(r.getString(1), Order.Event.class));
          return view;
        }
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    public boolean recordEvidence(String eventId, Object evidence) {
      String json = Json.write(evidence);
      try (var q =
          c.prepareStatement(
              "select payload::text from paper_broker_evidence where account=? and event_id=?")) {
        q.setString(1, account);
        q.setString(2, eventId);
        try (var r = q.executeQuery()) {
          if (r.next()) {
            if (!Json.MAPPER.readTree(json).equals(Json.MAPPER.readTree(r.getString(1))))
              throw new IllegalStateException("conflicting_raw_broker_evidence");
            return false;
          }
        }
        try (var insert =
            c.prepareStatement(
                "insert into paper_broker_evidence(account,event_id,payload) values"
                    + " (?,?,?::jsonb)")) {
          insert.setString(1, account);
          insert.setString(2, eventId);
          insert.setString(3, json);
          insert.executeUpdate();
          return true;
        }
      } catch (Exception e) {
        block("conflicting_broker_evidence");
        throw failure(e);
      }
    }

    public void recordRecovery(Broker.Snapshot snapshot) {
      try (var s =
          c.prepareStatement("insert into paper_recovery(account,evidence) values (?,?::jsonb)")) {
        s.setString(1, account);
        s.setString(2, Json.write(snapshot));
        s.executeUpdate();
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    void clearAfterReconciliation() {
      try (var s =
          c.prepareStatement(
              "update paper_accounts set blocked=false,reason=null where account=?")) {
        s.setString(1, account);
        s.executeUpdate();
      } catch (SQLException e) {
        throw failure(e);
      }
    }

    private void insertEvent(String intentId, String eventId, String payload, boolean initial)
        throws SQLException {
      try (var s =
          c.prepareStatement(
              "insert into paper_events(account,intent_id,event_id,payload,initial) values"
                  + " (?,?,?,?::jsonb,?)")) {
        s.setString(1, account);
        s.setString(2, intentId);
        s.setString(3, eventId);
        s.setString(4, payload);
        s.setBoolean(5, initial);
        s.executeUpdate();
      }
    }

    @FunctionalInterface
    private interface Work<T> {
      T run() throws SQLException;
    }

    private <T> T transaction(Work<T> work) {
      try {
        c.setAutoCommit(false);
        try {
          var result = work.run();
          c.commit();
          return result;
        } catch (Exception e) {
          c.rollback();
          throw e;
        } finally {
          c.setAutoCommit(true);
        }
      } catch (Exception e) {
        block("ledger_transaction_failed");
        throw failure(e);
      }
    }

    @Override
    public void close() {
      try {
        c.close();
      } catch (SQLException e) {
        throw failure(e);
      }
    }
  }
}

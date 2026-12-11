package org.globalmarket.paper;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

public final class CrashWorker {
  public static void main(String[] args) throws Exception {
    Path file = Path.of(args[1]);
    Broker broker =
        new Broker() {
          public void preflight(Order.Intent i) {}

          public Order.Binding reserve(Order.Intent i) {
            return new Order.Binding(7, 11, 0, i.intentId());
          }

          public Order.Event submit(Order.Intent i, Order.Binding b) {
            try {
              Files.writeString(
                  file.resolveSibling("sends.txt"),
                  "send\n",
                  StandardOpenOption.CREATE,
                  StandardOpenOption.APPEND);
              var remote =
                  new Order.View(
                      i,
                      new Order.Binding(7, 11, 55, i.intentId()),
                      Order.State.ACCEPTED,
                      BigDecimal.ZERO);
              if (args[0].equals("submit-partial-cancel")) {
                remote =
                    remote.apply(
                        new Order.Event(
                            "partial-fill", Order.State.PARTIALLY_FILLED, new BigDecimal("4"), 55));
                remote =
                    remote.apply(
                        new Order.Event(
                            "cancelled", Order.State.CANCELLED, new BigDecimal("4"), 55));
              }
              String json = Json.write(remote);
              Path stage = file.resolveSibling("broker.stage");
              try (var out =
                  FileChannel.open(
                      stage, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                out.write(ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8)));
                out.force(true);
              }
              Files.move(stage, file, StandardCopyOption.ATOMIC_MOVE);
              Thread.sleep(60000);
              throw new IllegalStateException("expected_kill");
            } catch (Exception e) {
              throw new IllegalStateException(e);
            }
          }

          public void cancel(Order.View o) {
            throw new UnsupportedOperationException();
          }

          public Snapshot snapshot(String account) {
            try {
              var remote = Json.read(Files.readString(file), Order.View.class);
              return new Snapshot(
                  account,
                  "restart-query",
                  1,
                  2,
                  true,
                  true,
                  true,
                  Map.of("intent-1", remote),
                  Map.of(1001, remote.filled()));
            } catch (Exception e) {
              throw new IllegalStateException(e);
            }
          }
        };
    try (var s = new Ledger(System.getenv("CRASH_TEST_JDBC")).account("DU_TEST")) {
      var executor = new Executor(s, broker);
      if (args[0].equals("submit") || args[0].equals("submit-partial-cancel"))
        executor.submit(OrderTest.intent(), true);
      else {
        executor.reconcile();
        executor.submit(OrderTest.intent(), true);
      }
    }
  }
}

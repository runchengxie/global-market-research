package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProcessRecoveryTest extends DatabaseTest {
  @TempDir Path directory;

  @Test
  void killedJvmRecoversAcceptedOrderWithoutSendingAgain() throws Exception {
    assertRecovery("submit", Order.State.ACCEPTED, BigDecimal.ZERO);
  }

  @Test
  void killedJvmRecoversPartialFillThenCancellationWithoutSendingAgain() throws Exception {
    assertRecovery("submit-partial-cancel", Order.State.CANCELLED, new BigDecimal("4"));
  }

  private void assertRecovery(String mode, Order.State expectedState, BigDecimal expectedFilled)
      throws Exception {
    Path broker = directory.resolve("broker.json");
    var child = start(mode, broker);
    try {
      long until = System.nanoTime() + Duration.ofSeconds(20).toNanos();
      while (!Files.exists(broker) && child.isAlive() && System.nanoTime() < until)
        Thread.sleep(25);
      assertTrue(Files.exists(broker), "child must persist broker acceptance before kill");
      child.destroyForcibly();
      assertTrue(child.waitFor(10, TimeUnit.SECONDS));
      try (var s = ledger.account("DU_TEST")) {
        assertEquals(Order.State.SUBMISSION_UNKNOWN, s.find("intent-1").state());
        assertEquals(0, BigDecimal.ZERO.compareTo(s.find("intent-1").filled()));
        assertEquals(0, BigDecimal.ZERO.compareTo(s.expectedPositions().get(1001)));
        assertTrue(s.blocked());
      }
      for (int restart = 0; restart < 2; restart++) {
        var restarted = start("recover", broker);
        try {
          assertTrue(restarted.waitFor(20, TimeUnit.SECONDS), "recovery JVM must finish");
          assertEquals(
              0, restarted.exitValue(), Files.readString(directory.resolve("recover.log")));
        } finally {
          if (restarted.isAlive()) {
            restarted.destroyForcibly();
            assertTrue(restarted.waitFor(10, TimeUnit.SECONDS));
          }
        }
        try (var s = ledger.account("DU_TEST")) {
          var recovered = s.find("intent-1");
          assertEquals(expectedState, recovered.state());
          assertEquals(0, expectedFilled.compareTo(recovered.filled()));
          assertEquals(0, expectedFilled.compareTo(s.expectedPositions().get(1001)));
          assertEquals(55, recovered.binding().permId());
          assertFalse(s.blocked());
          assertEquals(recovered, s.rebuild("intent-1"));
        }
        assertEquals(1, Files.readAllLines(directory.resolve("sends.txt")).size());
      }
    } finally {
      if (child.isAlive()) child.destroyForcibly();
    }
  }

  Process start(String mode, Path broker) throws Exception {
    var pb =
        new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-cp",
            System.getProperty("surefire.test.class.path"),
            CrashWorker.class.getName(),
            mode,
            broker.toString());
    pb.environment().put("CRASH_TEST_JDBC", url);
    pb.redirectErrorStream(true).redirectOutput(directory.resolve(mode + ".log").toFile());
    return pb.start();
  }
}

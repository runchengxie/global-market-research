package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProcessRecoveryTest extends DatabaseTest {
  @TempDir Path directory;

  @Test
  void killedJvmRecoversAcceptedOrderWithoutSendingAgain() throws Exception {
    Path broker = directory.resolve("broker.json");
    var child = start("submit", broker);
    try {
      long until = System.nanoTime() + Duration.ofSeconds(20).toNanos();
      while (!Files.exists(broker) && child.isAlive() && System.nanoTime() < until)
        Thread.sleep(25);
      assertTrue(Files.exists(broker), "child must persist broker acceptance before kill");
      child.destroyForcibly();
      assertTrue(child.waitFor(10, TimeUnit.SECONDS));
      try (var s = ledger.account("DU_TEST")) {
        assertEquals(Order.State.SUBMISSION_UNKNOWN, s.find("intent-1").state());
        assertTrue(s.blocked());
      }
      var restarted = start("recover", broker);
      assertTrue(restarted.waitFor(20, TimeUnit.SECONDS));
      assertEquals(0, restarted.exitValue());
      try (var s = ledger.account("DU_TEST")) {
        assertEquals(Order.State.ACCEPTED, s.find("intent-1").state());
        assertFalse(s.blocked());
        assertEquals(s.find("intent-1"), s.rebuild("intent-1"));
      }
      assertEquals(1, Files.readAllLines(directory.resolve("sends.txt")).size());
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

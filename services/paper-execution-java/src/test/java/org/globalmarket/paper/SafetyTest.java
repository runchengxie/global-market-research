package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafetyTest extends DatabaseTest {
  @TempDir Path directory;

  @Test
  void finalPreflightRejectsKillSwitchPositionChangeAndUnfundedCurrency() throws Exception {
    var kill = directory.resolve("STOP");
    try (var session = ledger.account("DU_TEST")) {
      var safety =
          new ExecutionSafety(session, () -> PlanningTest.facts(), () -> PlanningTest.NOW, kill);
      var planned =
          Planner.plan(
                  Handoff.parse(PlanningTest.TARGET, "{}"), PlanningTest.facts(), PlanningTest.NOW)
              .getFirst();
      // The reviewed baseline is zero, while the supplied facts claim ten shares.
      assertThrows(IllegalArgumentException.class, () -> safety.accept(planned));
      var facts = PlanningTest.facts();
      var i = facts.instruments().get("AAPL.US");
      var clean =
          new Planner.Facts(
              facts.account(),
              facts.nav(),
              facts.settledCash(),
              facts.baseCurrency(),
              facts.at(),
              Map.of(
                  "AAPL.US",
                  new Planner.Instrument(
                      i.conId(),
                      i.currency(),
                      i.lot(),
                      i.bid(),
                      i.ask(),
                      i.at(),
                      true,
                      true,
                      true,
                      i.fxToBase(),
                      BigDecimal.ZERO,
                      i.priceTick(),
                      i.sessionClosesAt())),
              facts.maxOrderNotional(),
              false);
      var ready = new ExecutionSafety(session, () -> clean, () -> PlanningTest.NOW, kill);
      ready.accept(planned);
      Files.writeString(kill, "stop");
      assertThrows(IllegalArgumentException.class, () -> ready.accept(planned));
      Files.delete(kill);
      var foreign =
          new Planner.Facts(
              clean.account(),
              clean.nav(),
              clean.settledCash(),
              "SGD",
              clean.at(),
              clean.instruments(),
              clean.maxOrderNotional(),
              false);
      assertThrows(
          IllegalArgumentException.class,
          () ->
              new ExecutionSafety(session, () -> foreign, () -> PlanningTest.NOW, kill)
                  .accept(planned));
    }
  }

  @Test
  void killSwitchCreatedWhileRefreshingFactsBlocksTheSend() throws Exception {
    var kill = directory.resolve("STOP");
    try (var session = ledger.account("DU_TEST")) {
      var f = PlanningTest.facts();
      var i = f.instruments().get("AAPL.US");
      var clean =
          new Planner.Facts(
              f.account(),
              f.nav(),
              f.settledCash(),
              f.baseCurrency(),
              f.at(),
              Map.of(
                  "AAPL.US",
                  new Planner.Instrument(
                      i.conId(),
                      i.currency(),
                      i.lot(),
                      i.bid(),
                      i.ask(),
                      i.at(),
                      true,
                      true,
                      true,
                      i.fxToBase(),
                      BigDecimal.ZERO,
                      i.priceTick(),
                      i.sessionClosesAt())),
              f.maxOrderNotional(),
              false);
      var planned =
          Planner.plan(Handoff.parse(PlanningTest.TARGET, "{}"), clean, PlanningTest.NOW)
              .getFirst();
      var safety =
          new ExecutionSafety(
              session,
              () -> {
                try {
                  Files.writeString(kill, "stop");
                } catch (Exception e) {
                  throw new IllegalStateException(e);
                }
                return clean;
              },
              () -> PlanningTest.NOW,
              kill);
      assertThrows(IllegalArgumentException.class, () -> safety.accept(planned));
    }
  }
}

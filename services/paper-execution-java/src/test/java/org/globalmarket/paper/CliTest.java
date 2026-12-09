package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {
  @TempDir Path directory;

  @Test
  void defaultIsDisabledWithoutDatabaseOrBroker() throws Exception {
    var result = Json.MAPPER.readTree(Cli.run(new String[0]));
    assertEquals("disabled", result.get("execution").asText());
    assertEquals("not_connected", result.get("broker").asText());
    assertThrows(IllegalArgumentException.class, () -> Cli.run(new String[] {"submit"}));
  }

  @Test
  void localPlanningConsumesOnlyExplicitFilesAndPreservesHandoffDigests() throws Exception {
    Path target = directory.resolve("targets.json"),
        lineage = directory.resolve("lineage.json"),
        facts = directory.resolve("facts.json");
    Files.writeString(target, PlanningTest.TARGET);
    Files.writeString(lineage, "{}");
    Files.writeString(facts, Json.write(PlanningTest.facts()));
    var result =
        Json.MAPPER.readTree(
            Cli.run(
                new String[] {
                  "plan",
                  target.toString(),
                  lineage.toString(),
                  facts.toString(),
                  PlanningTest.NOW.toString()
                }));
    assertEquals("disabled", result.get("execution").asText());
    assertEquals(39, result.get("orders").get(0).get("quantity").decimalValue().intValueExact());
    assertEquals(
        Handoff.parse(PlanningTest.TARGET, "{}").targetSha256(),
        result.get("target_sha256").asText());
  }
}

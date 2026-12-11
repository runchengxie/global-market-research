package org.globalmarket.paper;

import java.nio.file.*;
import java.time.Instant;
import java.util.Map;

/** Offline control only. This entry point has no connection or submit command. */
public final class Cli {
  private Cli() {}

  public static String run(String[] args) throws Exception {
    if (args.length == 0 || (args.length == 1 && args[0].equals("status")))
      return Json.write(
          Map.of("execution", "disabled", "broker", "not_connected", "migration", "experimental"));
    if (args.length == 4 && args[0].equals("allocation-plan"))
      return AllocationCli.run(args[1], args[2], args[3]);
    Order.require(
        args.length == 5 && args[0].equals("plan"),
        "usage: status | plan TARGETS LINEAGE FACTS UTC_TIME | allocation-plan POLICY SNAPSHOT"
            + " UTC_TIME");
    Path target = Path.of(args[1]), lineage = Path.of(args[2]);
    Order.require(!Files.isSameFile(target, lineage), "target_and_lineage_must_differ");
    var handoff = Handoff.parse(read(target), read(lineage));
    var facts = Json.read(read(Path.of(args[3])), Planner.Facts.class);
    var orders = Planner.plan(handoff, facts, Instant.parse(args[4]));
    return Json.write(
        Map.of(
            "execution",
            "disabled",
            "broker",
            "not_connected",
            "target_sha256",
            handoff.targetSha256(),
            "lineage_sha256",
            handoff.lineageSha256(),
            "orders",
            orders));
  }

  private static String read(Path path) throws Exception {
    Order.require(Files.size(path) <= 4 * 1024 * 1024, "input_too_large");
    return Files.readString(path);
  }
}

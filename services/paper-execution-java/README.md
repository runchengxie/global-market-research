# Java Paper execution experiment

[简体中文](README.zh-CN.md)

Independent Java 21 / Spring Boot / PostgreSQL execution candidate inside the
research monorepo. The default CLI is offline and execution is disabled. Python
remains the operational owner.

See [build, contracts, official SDK, recovery and cutover](../../docs/operations/java-paper-execution.md).
The independent Java workflow exercises PostgreSQL, concurrent admission, actual
JVM kill/restart and official IBKR callback mappings without a Gateway connection.

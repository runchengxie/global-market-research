# Java Paper 执行试验

[English](README.md)

研究 Monorepo 内独立构建的 Java 21 / Spring Boot / PostgreSQL 执行候选。默认 CLI 离线运行，下单功能保持禁用，实际执行仍由 Python 负责。

[构建、文件契约、官方 SDK、恢复与切换说明](../../docs/operations/java-paper-execution.zh-CN.md)记录完整使用边界。独立 Java 工作流验证 PostgreSQL、并发请求、实际 JVM 强制终止后的重启恢复及官方 IBKR 回调映射，不连接 Gateway。

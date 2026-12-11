# Java Paper 执行迁移试验

[English](java-paper-execution.md) · [发布检查](release-checks.md)

Java 服务目前是通过离线验证的迁移候选，实际执行仍由 Python 负责。安装和构建不会切换账户、定时任务、Gateway 会话或执行配置。打包后的 CLI 只提供 `status` 和离线 `plan`，不能连接券商或下单。

## 构建与离线验证

使用 JDK 21 和 Maven 3.9.12 或更新版本。Python 研究环境不需要安装这些工具。准备独立的 PostgreSQL 18 测试数据库，不使用生产数据或用户。`PAPER_TEST_JDBC_URL` 必须指向该数据库。测试创建独立的 `paper_test_*` schema 和子 JVM，不调用 Gateway。

```bash
export PAPER_TEST_JDBC_URL='jdbc:postgresql://localhost:5432/paper_java_test?user=paper_ci&password=synthetic_ci_only'
mvn -B -f services/paper-execution-java/pom.xml \
  -Dpaper.build.directory="$DATA_ROOT/global-market-research/tasks/java-validation/core" verify
java -jar "$DATA_ROOT/global-market-research/tasks/java-validation/core/paper-execution-0.1.0-SNAPSHOT.jar" status
```

预期状态为 `execution=disabled`、`broker=not_connected`。Maven 依赖使用指定的外部缓存，构建目录放在源码之外，各任务使用独立路径。缺少测试数据库时测试失败，不跳过 PostgreSQL 或强制终止后的恢复测试。报告保留在私人数据目录。

独立的 `Java Paper execution` 工作流先在未安装 IBKR SDK 时验证核心，再用单独的构建目录编译官方适配器并执行测试。CI 使用合成样本和独立 PostgreSQL 服务。

## 官方 SDK profile

适配器固定使用官方 TWS API `1050.02`。准备脚本分别校验 Linux 安装包与 Java JAR 的 SHA256。官方 stable URL 会变化，哈希变化时必须重新审查依赖。

```bash
export SDK_WORK="$DATA_ROOT/global-market-research/tasks/java-validation/sdk"
bash services/paper-execution-java/scripts/prepare-ibkr-sdk.sh
mvn -B -f services/paper-execution-java/pom.xml -Pibkr \
  -Dpaper.build.directory="$DATA_ROOT/global-market-research/tasks/java-validation/ibkr" verify
```

`SDK_WORK` 必须是源码之外尚不存在的绝对路径。先设置 `JAVA_HOME`，可以用 `MVN` 选择 Maven 可执行文件，用标准 `MAVEN_ARGS` 指定外部缓存和设置文件。脚本仅下载和安装 SDK，不安装、启动或登录 Gateway。其他系统可获取同版本官方 API，校验 JAR 后安装为 `com.ib:tws-api:1050.02`。SDK 自带许可证及声明，仓库不复制其源码，SDK profile 不生成捆绑 SDK 的 Spring Boot 可执行 JAR。

以下来源核对于 2026-12-09：[官方 SDK 下载](https://download2.interactivebrokers.com/installers/tws-api/index.html)、[API 文档](https://www.interactivebrokers.com/docs/tws-api)、[Spring Boot 环境要求](https://docs.spring.io/spring-boot/system-requirements.html)。

## 文件契约、计划与预检

CLI 读取原始 v1 `targets.json` 和单独的 JSON 对象 `lineage.json`。与 Python 兼容加载器相比，Java 暂不接受内嵌或 envelope lineage，也不接受 v2 interchange。执行范围限于 JP/US 股票及已有单位手数的日本 ETF。未知字段、数字类型权重、重复 JSON 键、市场与代码不符、权重总和超限，以及 lineage 策略或市场冲突都会被拒绝。两份原始文件的 SHA256 均被保留。

```bash
java -jar "$DATA_ROOT/global-market-research/tasks/java-validation/core/paper-execution-0.1.0-SNAPSHOT.jar" \
  plan /absolute/targets.json /absolute/lineage.json /absolute/facts.json 2026-12-09T15:00:00Z
```

`facts.json` 是私人 `Planner.Facts` 快照，包括账户、以基础币种表示的净值和已结算现金、快照时间、风险上限、停止开关状态，以及按标准代码索引的合约 ID、币种、手数、买卖价、行情时间、实时/资格/开市标志、转基础币种汇率、当前持仓、最小价位和本交易时段结束时间。数值保持十进制，时间使用 UTC ISO 8601。离线计划按提供的时间复现，输出只作为证据。意图 ID 绑定输入文件、账户和代码，刷新行情不会产生第二个 ID。

计划先按整手向下取整目标持仓，再减去现有持仓，预留 0.5% 现金缓冲并检查单笔名义金额。不平掉未列出的持仓，不自动换汇。Java 券商路径目前要求股票币种等于账户基础币种，现有 SGD/USD 资金处理仍归 Python。未支持的币种、价位或手数会停止执行，不自动回退。

`IbkrFacts` 单独查询账户资金和持仓、确认唯一合约、请求并及时取消实时行情订阅，并核对行情类型、最小价位和交易所时区下带日期的常规交易时段。缺少查询结束标记、延迟行情、休市、持仓变化或无法识别的时段格式会阻塞账户。买卖价分别保留接收时间，来源实际新鲜度仍需 Paper 验证。`ExecutionSafety` 在发送前刷新这些事实，并在查询完成后复查交易时段和私人绝对路径下的停止开关，并阻止其他未完成订单。仅支持常规时段、无做空、基础币种已有资金支持的 DAY 限价单。离线文件不能替代券商预检。

## 账本与恢复

`Ledger` 在选定数据库 schema 中创建初始 `paper_*` 表。未来启用时使用专用运行数据库和角色，不指向无关数据库。必须先明确审查并初始化起始持仓，不能在重启时自动采纳券商持仓。

每个账户会话持有数据库 advisory lock。发送前先持久化不可变意图、券商 client/order/reference 身份和 `SUBMISSION_UNKNOWN`。重复请求返回已有意图，同 ID 内容变化会永久阻塞账户。事件和投影在同一事务提交。原始 IBKR 回调保留永久身份、成交 ID、价格、数量和券商时间。重复成交 ID 不会重复增加成交量，冲突证据和成交修正/撤销必须人工核对，普通对账不能清除这类阻塞。

超时、断线、撤单尝试或查询不完整都会保留持久阻塞。恢复查询未完成订单、已完成订单、成交和持仓，记录请求 ID 与结束标记，核对所有已知订单，并比较实际持仓与已审查起始持仓加成交的结果。空结果不授权重发。IBKR 已完成订单和成交查询存在可见时间范围，历史订单不可见时，第一版继续阻塞，不自动清理历史或重置基线。旧 JSONL 日志、运行声明和不确定状态标记全部保留，不自动导入或删除。

## 人工切换与回滚门槛

目前未执行运行切换。Java 适配器的显式库连接仅接受回环地址下的 Paper 端口，并要求确认 managed Paper 账户。开发者可以将 `IbkrSocket`、`IbkrFacts`、`ExecutionSafety` 和 `IbkrBroker.attach` 与账户账本会话组合。默认 CLI 不提供下单、后台驻留激活或自动登录；独立只读验证入口见下文。

运行前必须逐项完成以下检查。

1. 停止该账户的 Python 执行器和调度，确认没有未管理或结果不确定的订单，保留全部旧状态和证据。
2. 明确审查 Paper 账户、client ID、数据库、起始持仓、停止开关、产品范围、资金币种和固定部署源码版本。
3. 分别授权连接与合约确认，再人工监督提交、撤单、部分/全部成交、强制终止、重启和对账。
4. 用相同的保留输入比较 Python/Java 计划。已支持范围内的数量、币种、手数、限价和风控决策必须一致。
5. 同一账户只分配一个执行器。Java 数据库锁与 Python 文件锁不能保证跨语言互斥。变更执行归属前，保留重启和对账证据。

验证失败时先禁用 Java，核对全部订单后再启动 Python。不能自动重放任一系统的意图，也不能删除不确定状态。本次迁移授权不包含实盘交易。

## 可直接运行的只读 Paper 验证

独立的 Linux/POSIX 入口 `PaperProbeMain` 可以执行连接与合约确认，不必再手工组合 Java 对象。它不使用 PostgreSQL、起始持仓或可执行目标，只请求合约详情，不提交或撤销订单，不修改账户，不订阅行情。所用 socket 也会在本地拒绝下单和撤单调用。这一步不会激活执行器。

先按前文安装固定版本 SDK，再从干净且已通过 Java CI 的源码版本构建。构建助手只打包、不运行测试，因此不能用它代替 CI。选择新的外部构建目录，助手不会登录 Gateway。

```bash
export PROBE_BUILD="$DATA_ROOT/global-market-research/tasks/paper-readiness/build"
bash services/paper-execution-java/scripts/build-paper-probe.sh "$PROBE_BUILD"
export PROBE_CP="$PROBE_BUILD/classes:$(cat "$PROBE_BUILD/classpath.txt")"
```

把[合成配置模板](../../config/paper-probe.example.json)复制到源码之外的私人配置文件，填写已审查的 Paper 账户，选择未被占用的 client ID，并核对具体代码。示例 client ID 和代码不构成账户授权。账户必须以 `DU` 开头，仅接受 `127.0.0.1` 以及 `4002`/`7497` 端口。配置文件权限设为 `0600`，另建权限为 `0700` 的证据目录，用 `PROBE_CONFIG` 和 `PROBE_EVIDENCE` 指定这两个位置。

```bash
java -cp "$PROBE_CP" org.globalmarket.paper.PaperProbeMain \
  prepare "$PROBE_CONFIG" "$PROBE_EVIDENCE/request.json"
```

准备命令离线运行。审查 `request.json` 及返回的 SHA256，请求绑定当前请求文件的绝对路径、原始配置、按顺序排列的完整运行 classpath（包括依赖文件内容）及固定 SDK。请求一小时后过期，配置或运行代码改变时需要重新准备和审查。配置文件本身不授权连接。

单独批准该具体请求，并手动登录 Paper Gateway、将 API 设为只读后，才执行以下命令。

```bash
java -cp "$PROBE_CP" org.globalmarket.paper.PaperProbeMain \
  connect "$PROBE_EVIDENCE/request.json" --approve-request-sha256 APPROVED_REQUEST_SHA256
```

命令先持久化请求使用声明，再连接并确认 managed Paper 账户及每个代码的唯一股票合约及返回交易所（US 使用 SMART 和已支持的美国主上市交易所，JP 使用 TSEJ）。成功或失败都会关闭连接，并在请求旁保存私人 attempt/result 文件。失败或中断后的请求也不能重复使用，应先核对证据，再生成新的审核请求，不能盲目重试。标准输出只显示稳定摘要，不显示券商异常原文或账户 ID。结果只保留账户哈希，供匹配使用，不保证匿名，全部证据仍须保密。

成功状态为 `paper_connection_and_contracts_verified`，但 `ordersEnabled` 和 `cutoverReady` 仍为 false。人工监督的订单生命周期、强制重启恢复、Python/Java 计划对照和单执行者切换仍需分别验收。默认 Spring CLI 依然不能连接或下单。新工具不启动 Gateway、不处理 MFA、不修改 API 设置、不停止 Python，也不修改调度。

`timeout_seconds` 的 1–60 秒预算覆盖 TCP 连接、SDK 握手和全部合约查询。未知交易所或不完整结果会停止验证，不作为成功回执。

## 已观察的 Paper 进度（2026-12-10）

经授权，已有 IBC 启动器完成 Paper 登录，官方 Java API 已连接并匹配所选 Paper 账户。SPY 合约确认仍被 IBKR `2157` 阻塞，即合约定义数据服务连接断开。没有完成订单、撤单、成交、交易进程重启或执行者切换验收。私人回执保留两次失败请求，没有重复使用。失败回执现保留白名单错误码和不含敏感信息的边界诊断，不再丢弃具体原因。

参见[IBKR 官方错误码说明](https://www.interactivebrokers.com/docs/tws-api/doc/error/codes)（核对于 2026-12-10）。服务恢复后需要新的审核请求，登录和账户匹配不能证明合约、行情服务或执行已就绪。


## Python 与 Java 的离线对比

数量对比命令用同一份原始 v1 targets、独立 lineage 和 facts，分别调用现有 Python
`plan_rebalance` 和打包后的 Java `plan`。它不连接 Gateway，也不创建账本。
输入应保持不变。回执记录三个文件的 SHA256，在 Java 运行前后检查文件，并核对
Java 返回的 targets、lineage 哈希。

```bash
python -m competition_tools.java_plan_parity \
  --java "$JAVA_HOME/bin/java" --jar "$JAVA_CORE_JAR" \
  --targets "$TARGETS" --lineage "$LINEAGE" --facts "$FACTS" --at "$UTC_TIME"
```

将 stdout 重定向到外部新建的私有证据文件。退出码为零只代表
`quantity_delta_match`，即按顺序比较的标的、BUY/SELL 和十进制数量相同。
`difference` 和 `not_comparable` 返回非零。输出不包含账户值或 Java 原始诊断。
回执始终保留 `cutoverReady=false` 和未验证语义列表。请同时保留 Java JAR、源码
版本及验证日志。未设置 `PAPER_PARITY_JAR` 时，根 Python 测试跳过真实 JAR 矩阵。
Java CI 会设置该变量并强制运行。`PAPER_PARITY_JAVA` 可指定 Java 可执行文件。

这些结果只覆盖部分行为。Python 通用调仓器只计算明确数量的差额，没有对应的权重
推导和 Java 风控。Python 拒绝目标数量为零，Java 则允许以零目标清仓。Python 独立
的 SGD 资金分配策略还包含换汇、滑点及 IOC 限价，Java 适配器使用 DAY，执行时要求
标的货币与账户基础货币相同。数量一致不能证明风控、限价、有效期、资金或发送前
安全检查一致。正式迁移前仍需审阅并明确这些策略选择。

## 验收状态（2026-12-11）

前一 Gateway 会话的私有日志记录了 2026-12-10 23:45 的关闭流程。旧设置及保留的
启动声明均未修改。本次用隔离设置执行了一次 Paper 登录，API 端口恢复监听。
新建的官方 Java 只读合约请求再次匹配到指定 Paper 账户，随后在 SPY 合约查询阶段
因 `security_definition_service_unavailable` / IBKR `2157` 失败。
没有自动重试、下单、撤单、行情订阅或执行器切换。服务故障原因尚未解决，不能将
此结果算作合约验收通过。针对官方公布的美国东部及香港主服务器，4000 和 4001
端口的四次限时 TCP 探测均成功。这缩小了排查范围，但不能证明合约定义服务正常，
也不能确定其故障连接。下一次准备请求前，应先检查 Gateway 连接状态和券商服务、
网络诊断。不得关闭只读模式或修改网络安全设置绕过验收。

确定性测试还增加了一个场景，模拟券商持久化 4/10 部分成交和随后撤单后，强制杀掉
JVM。两个新恢复进程必须还原撤单状态、成交数量、持仓及券商身份，重建相同账本，
并保持仅一次发送。这验证了模拟快照恢复，尚未证明真实券商撤单回调或对账通过。

网络探测依据：[IBKR 连接诊断说明](https://www.interactivebrokers.com/support/faq/content/check-solve-connectivity-issues-affecting-104945705)（2026-12-11 核查）。

## 下一次受监督验收记录

启用任何提交能力前，先准备私有审阅记录，列明具体 Paper 账户及 client、源码和
JAR 哈希、独立数据库及 schema、审核后的起始现金和持仓、现存及结果未知的订单、
标的和 conId、数量、价格上限、最小变动价位、货币、DAY/IOC 策略、时段及紧急停止
文件。还需写明撤单触发条件、可能成交结果、杀进程时点，以及预期的重启、订单、
成交和持仓查询。明确回退负责人，并在受监督试验期间停止 Python。缺少查询完成
标记时，不能推定持仓或订单为空。

先完成合约验收和上述语义选择，再将具体记录交由用户单独授权下单。当前打包入口
仍只有离线规划和只读合约探测，没有增加实际提交命令或账户执行权切换。将来切换
还需真实订单生命周期及恢复回执通过，并明确指定单一执行者。在此之前，Python
继续承担现有执行职责。

## 保留 SGD 资金分配与 IOC 描述

用户于 2026-12-11 选择保留现有 SGD 资金分配和 IOC 策略。新增的纯 Java
`AllocationPolicy` 移植了 Python `compute_allocation`，包括现金与已结算金额取小值、
现有敞口、参考价格区间、股数上限、股票和换汇滑点、最小价位取整、默认 0.5% 现金
缓冲，以及买入 USD 向上取整到整美元。算术保留每次运算的 28 位有效数字和
银行家舍入，不模拟 Python Decimal 的指数边界或溢出、下溢标志，极端指数输入
不在等价声明范围内。通用规划器及现有股票账本、适配器保持各自原有语义。

独立离线命令读取 snake_case 策略与快照对象。十进制字段必须是字符串，股数上限为
正的 32 位整数，行情 live 标记为 JSON 布尔值。输入需包含全部策略字段、明确货币
和带时区时间戳。未知字段、缺失字段和隐式类型转换均被拒绝。以下模板是历史合成
样例，不是当前行情或已获批准的订单。

```bash
java -jar "$JAVA_CORE_JAR" allocation-plan \
  config/paper-allocation-policy.example.json \
  config/paper-allocation-snapshot.example.json 2026-12-11T15:00:00Z
python -m competition_tools.java_allocation_parity \
  --java "$JAVA_HOME/bin/java" --jar "$JAVA_CORE_JAR" \
  --policy config/paper-allocation-policy.example.json \
  --snapshot config/paper-allocation-snapshot.example.json --at 2026-12-11T15:00:00Z
```

真实私有输入和输出回执应放在源码之外。Java 输出包含七项分配结果、先换汇后买股
的 IOC 阶段描述、输入哈希，以及刷新检查和确认换汇全额成交的前提。现有已结算
USD 足够覆盖带缓冲的股票金额时，不生成换汇阶段。描述对象不含运行账户和股票
合约身份，不能提交。对比工具调用实际 Python 策略与 Java JAR，逐项核对七个结果
以及阶段的货币对、方向、数量、限价和 IOC，仅在此范围内返回
`allocation_plan_match`。回执记录计算时间和输入哈希，拒绝变动的输入，始终保持
`cutoverReady=false`。

真实 JAR CI 覆盖已有 USD 全额或部分资金、现有敞口、精度、股票和换汇行情过期，
以及参考价、货币、股数上限、现金拒绝场景。拒绝样例还会直接交给 Java 检查，但
不能据此证明所有非法输入的拒绝码完全相同。这些是策略计算证据，资金执行器尚未
接通。IOC 券商传输、CASH 合约身份、what-if、换汇结算确认、股票数量刷新、持久化
阶段推进和重启对账仍需单独实现并进行受监督 Paper 验收。旧通用适配器仍使用 DAY，
不能发送这些阶段描述。本次没有增加换汇、下单、常驻执行或切换命令。


## 排查更新（2026-12-11）

全局 `2157/secdefhk` 告警没有阻止 SPY 或 USD/SGD 合约查询。旧探针在读取具体结果
之前就退出了。详见 [最新探索](java-execution-exploration.zh-CN.md)。下单与执行器切换仍未启用。


## 后续资金分配协议试验

[资金分配与恢复离线试验](allocation-recovery-experiment.zh-CN.md)记录了 34 个合成场景和生产设计建议，不会启用执行器。

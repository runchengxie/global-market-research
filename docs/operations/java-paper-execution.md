# Experimental Java Paper execution

[简体中文](java-paper-execution.zh-CN.md) · [Release checks](release-checks.md)

The Java service is an offline-validated migration candidate. Python remains the
operational execution owner. No account, scheduler, Gateway session or execution
configuration is switched by installing or building it. The packaged CLI provides
`status` and offline `plan` only. It cannot connect or submit orders.

## Build and offline validation

Use JDK 21 and Maven 3.9.12 or later. Python research does not need either tool.
Create a dedicated PostgreSQL 18 test database with no production data or users.
`PAPER_TEST_JDBC_URL` must identify that database. Tests create distinct
`paper_test_*` schemas and child JVMs. They never call Gateway.

```bash
export PAPER_TEST_JDBC_URL='jdbc:postgresql://localhost:5432/paper_java_test?user=paper_ci&password=synthetic_ci_only'
mvn -B -f services/paper-execution-java/pom.xml \
  -Dpaper.build.directory="$DATA_ROOT/global-market-research/tasks/java-validation/core" verify
java -jar "$DATA_ROOT/global-market-research/tasks/java-validation/core/paper-execution-0.1.0-SNAPSHOT.jar" status
```

Expected status is `execution=disabled`, `broker=not_connected`. Maven dependencies
use the selected external Maven cache. Build directories must be external and
unique to the task. Tests fail when the test database is absent; PostgreSQL and
hard-kill recovery tests are not silently skipped. Retain their reports privately.

The independent `Java Paper execution` workflow runs core verification without the
IBKR SDK, then compiles the official adapter and executes its tests in a separate
build directory. It uses synthetic fixtures and an isolated PostgreSQL service.

## Official SDK profile

The adapter is pinned to official TWS API `1050.02`. The Linux installer and Java
JAR have separately checked SHA256 values in the preparation script. The official
stable URL can change; a changed checksum requires explicit dependency review.

```bash
export SDK_WORK="$DATA_ROOT/global-market-research/tasks/java-validation/sdk"
bash services/paper-execution-java/scripts/prepare-ibkr-sdk.sh
mvn -B -f services/paper-execution-java/pom.xml -Pibkr \
  -Dpaper.build.directory="$DATA_ROOT/global-market-research/tasks/java-validation/ibkr" verify
```

`SDK_WORK` must be a new absolute directory outside source. Set `JAVA_HOME` first;
`MVN` can select a Maven executable and standard `MAVEN_ARGS` can select an external
cache/settings file. The script downloads and installs SDK files only. It does not
install, launch or log in to Gateway. On other systems, obtain the same official
API version, verify the JAR checksum and install it as `com.ib:tws-api:1050.02`.
The downloaded SDK carries its own license and notices. No SDK source is vendored,
and the SDK profile does not produce a bundled executable Spring Boot JAR.

Sources checked on 2026-12-09: [official SDK download](https://download2.interactivebrokers.com/installers/tws-api/index.html),
[API documentation](https://www.interactivebrokers.com/docs/tws-api),
[Spring Boot requirements](https://docs.spring.io/spring-boot/system-requirements.html).

## Contracts, planning and preflight

The CLI accepts raw v1 `targets.json` and a separate JSON object `lineage.json`.
Unlike Python's compatibility loader, it does not accept embedded/enveloped lineage
or v2 interchange. JP/US stocks and the existing unit-lot Japanese ETFs are the
only accepted target scope. It rejects unknown fields, numeric rather than string
weights, duplicate JSON keys, wrong market symbols, overallocated weights and
lineage strategy/market conflicts. It records the SHA256 of both original files.

```bash
java -jar "$DATA_ROOT/global-market-research/tasks/java-validation/core/paper-execution-0.1.0-SNAPSHOT.jar" \
  plan /absolute/targets.json /absolute/lineage.json /absolute/facts.json 2026-12-09T15:00:00Z
```

`facts.json` is a private `Planner.Facts` snapshot: account, base-currency NAV and
settled cash, snapshot time, risk cap, kill-switch state and a map of canonical
symbols to contract ID, currency, lot, bid/ask, quote time, live/qualified/session
flags, FX-to-base, current position, price tick and current session closing time. Decimal fields stay decimal;
JSON times use UTC ISO 8601. Offline planning is reproducible at the supplied time.
Its output is evidence, not broker authorization. Plan IDs bind the input files,
account and symbol; refreshing facts cannot create a second intent ID.

Plans round desired holdings down to whole lots, subtract current positions,
reserve a 0.5% cash buffer and enforce order notional limits. They do not liquidate
unmentioned holdings or fund trades through implicit FX. The Java broker path
currently requires the stock's currency to equal the account base currency. Existing
Python SGD/USD funding policies remain Python-owned. Unsupported currencies or
price/lot semantics stop execution; there is no fallback.

`IbkrFacts` separately queries account funds/positions, qualifies exactly one
contract, requests and promptly cancels live streaming quotes and checks its market-data type, min tick
and dated liquid-hours intervals in the exchange time zone. Missing query ends,
delayed data, closed sessions, changed positions and unrecognized session formats
block the account. Bid and ask retain separate receipt times; actual source freshness still needs
Paper validation. `ExecutionSafety` refreshes those facts immediately before sends,
rechecks session closing time and a private absolute kill-switch path after the queries and blocks other unfinished orders.
It permits only long-only, base-currency-funded limit DAY orders during regular
hours. Published offline facts never replace these broker checks.

## Ledger and recovery

`Ledger` creates the initial `paper_*` PostgreSQL tables in the selected database
schema. Use a dedicated operational database/role if this experiment is later
activated; do not point it at an unrelated database. Reviewed starting positions
must be initialized explicitly before admitting orders, never inferred on restart.

Each account session holds an advisory lock. Admission persists the immutable
intent, broker client/order/reference identities and `SUBMISSION_UNKNOWN` before
sending. A duplicate returns the existing intent; changed payloads under the same
ID permanently block the account. Events and projections commit together. Raw IBKR
callbacks retain permanent and execution identities, price, quantity and broker
time. Repeated execution IDs cannot increment fills. Conflicting evidence and
execution corrections/busts require operator review; ordinary reconciliation
cannot clear their block.

A timeout, disconnect, cancellation attempt or incomplete query leaves a durable
block. Recovery queries open orders, completed orders, executions and positions,
records query IDs and end markers, verifies every known order and compares actual
positions with the reviewed baseline plus fills. Empty results never authorize
resubmission. IBKR completed-order/execution visibility is limited; if a historical
order is no longer visible, this first version stays blocked. It has no automatic
history pruning or baseline reset. Keep old JSONL journals, claims and uncertainty
markers; they are not imported or deleted automatically.

## Supervised cutover and rollback gate

No operational migration has been performed. The Java adapter's explicit library
connection accepts loopback Paper ports only and requires a verified managed Paper
account. A developer can compose `IbkrSocket`, `IbkrFacts`, `ExecutionSafety` and
`IbkrBroker.attach` with an account ledger session. There is deliberately no CLI
submission, background daemon activation or auto-login. A separate read-only probe is described below.

Before any operational use:

1. Stop Python's account executor and its scheduler. Confirm the account has no
   unmanaged or uncertain orders and preserve all existing state/evidence.
2. Explicitly review the selected Paper account, client ID, database, baseline,
   kill switch, supported instruments, funding and fixed deployed source revision.
3. Separately authorize connection and qualification, then supervised submission,
   cancellation, partial/full fills, process kill/restart and reconciliation.
4. Compare Python/Java plans using identical retained inputs. Require matching
   quantities, currency, lot, limit and risk decisions for the supported subset.
5. Assign exactly one executor to the account. Java DB locks and Python file locks
   do not establish cross-language exclusion. Preserve restart and reconciliation
   evidence before changing the operational owner.

If validation fails, disable Java and reconcile all orders before restarting
Python. Do not automatically replay either system's intents or erase uncertain
state. Live trading remains outside this migration authorization.

## Runnable read-only Paper gate

The separate Linux/POSIX `PaperProbeMain` now makes the connection/qualification
stage executable without composing Java objects. It uses no PostgreSQL database,
starting position or executable targets. It requests contract details only: no
orders, cancellations, account mutation or market-data subscriptions. Its socket
also rejects order and cancel calls locally. This does not activate the executor.

First install the pinned SDK as above. Build from a clean reviewed revision; the
helper skips tests for packaging, so use a revision whose Java CI already passed.
Select a new external build directory. This helper never logs in to Gateway.

```bash
export PROBE_BUILD="$DATA_ROOT/global-market-research/tasks/paper-readiness/build"
bash services/paper-execution-java/scripts/build-paper-probe.sh "$PROBE_BUILD"
export PROBE_CP="$PROBE_BUILD/classes:$(cat "$PROBE_BUILD/classpath.txt")"
```

Copy [the synthetic template](../../config/paper-probe.example.json) to a private
configuration file outside source. Replace the placeholder with the reviewed Paper
account, choose an unused client ID and review the exact symbols. The example
client ID and symbols are not an account authorization. The account must start
with `DU`; only `127.0.0.1` and ports `4002`/`7497` are accepted. Set the file to
`0600`, create a separate evidence directory with mode `0700`, and keep these
paths in shell variables `PROBE_CONFIG` and `PROBE_EVIDENCE`.

```bash
java -cp "$PROBE_CP" org.globalmarket.paper.PaperProbeMain \
  prepare "$PROBE_CONFIG" "$PROBE_EVIDENCE/request.json"
```

Preparation is offline. Review `request.json` and its returned SHA256. It binds its own absolute request path, the
original configuration, the ordered runtime classpath (including dependency bytes)
and the pinned SDK. Requests expire after one hour; changes to config or runtime
require a new reviewed request. No connection approval is inferred from config.

Only after separately approving that concrete request and logging in to Paper
Gateway manually, with its API in read-only mode, run:

```bash
java -cp "$PROBE_CP" org.globalmarket.paper.PaperProbeMain \
  connect "$PROBE_EVIDENCE/request.json" --approve-request-sha256 APPROVED_REQUEST_SHA256
```

The command durably claims the request before connecting, then verifies the managed
Paper account and an unambiguous stock contract and returned exchange for each selected symbol (US SMART with a supported US primary venue, or JP TSEJ). It closes
the connection on success or failure and writes owner-private attempt/result files
beside the request. A request is single-use even after failure or interruption;
inspect the evidence and create a fresh reviewed request rather than blindly retry.
Main stdout contains stable summaries, not broker exception text or account IDs.
The result retains only an account hash, which is a matching identifier rather than
an anonymization guarantee. Keep all evidence private.

A successful result is `paper_connection_and_contracts_verified`; `ordersEnabled`
and `cutoverReady` remain false. Supervised order lifecycle, hard-restart recovery,
Python/Java plan parity and single-executor cutover remain separate required gates.
The default Spring CLI still cannot connect or submit. The tool does not start
Gateway, answer MFA, change API settings, stop Python or alter any scheduler.

The 1–60 second `timeout_seconds` budget covers TCP connection, SDK handshake and all contract queries. Unknown venues and incomplete results cannot produce a successful verification.

## Observed Paper milestone (2026-12-10)

The authorized existing IBC launcher logged into Paper, and the official Java API
connected and matched the selected Paper account. The SPY contract-qualification
gate remained blocked by IBKR code `2157` (security-definition data service
connection broken). No order, cancellation, fill, trading restart or executor
cutover was accepted. Private receipts preserve both failed requests; neither was
reused. Failure receipts now retain whitelisted codes and non-secret boundary
diagnostics instead of discarding the reason.

See [IBKR's error-code documentation](https://www.interactivebrokers.com/docs/tws-api/doc/error/codes)
(checked 2026-12-10). Service recovery needs a new reviewed request. Login and
account matching do not establish that contract/data services or execution are ready.


## Offline Python/Java comparison

The quantity comparison command invokes the existing Python `plan_rebalance` and
the packaged Java `plan` command on the same raw v1 targets, explicit lineage and
facts. It does not connect to Gateway or create a ledger. Use immutable inputs:
the receipt hashes all three files, checks them before/after Java, and requires
Java's target/lineage hashes to match.

```bash
python -m competition_tools.java_plan_parity \
  --java "$JAVA_HOME/bin/java" --jar "$JAVA_CORE_JAR" \
  --targets "$TARGETS" --lineage "$LINEAGE" --facts "$FACTS" --at "$UTC_TIME"
```

Redirect stdout to a new private external evidence file. Exit zero means only
`quantity_delta_match`: ordered symbol, BUY/SELL and decimal quantity agree.
`difference` and `not_comparable` exit nonzero. Raw Java diagnostics and account
values are omitted. The receipt always has `cutoverReady=false` and lists the
unverified semantics. Preserve the Java JAR, source revision and validation logs
with the receipt. Root Python tests skip the actual-JAR matrix when
`PAPER_PARITY_JAR` is absent; Java CI supplies that variable and requires the real
paired tests. `PAPER_PARITY_JAVA` optionally selects a Java executable.

This is deliberately partial evidence. Python's generic rebalance computes only
explicit quantity deltas. It has no corresponding weight derivation or Java risk
checks. Python rejects zero target quantities, while Java permits a zero target
for liquidation. Python's separate SGD-funded allocation policy adds FX stages,
slippage and IOC limits; the Java adapter uses DAY and currently requires
base-currency funding at execution. Matching quantity deltas cannot establish
matching risk, limit, time-in-force, funding or send-time safety decisions. These
remain operational migration blockers until an explicit policy choice is reviewed.

## Acceptance status (2026-12-11)

The previous Gateway session's private lifecycle log recorded shutdown at 23:45
on 2026-12-10. Its old settings and retained lease were preserved. A fresh isolated
single-attempt Paper login restored the API listener. A new official-Java
contract-only request again matched the selected Paper account, then failed SPY
qualification with `security_definition_service_unavailable` / IBKR `2157`.
No automated retry, order, cancellation, market-data subscription or cutover was
performed. The broker service cause remains unresolved; do not reinterpret this
as successful qualification. Bounded TCP-only checks to the officially documented
US East and Hong Kong primary servers succeeded on both ports 4000 and 4001.
That narrows the diagnosis but does not prove the security-definition farm is
healthy or identify its failing connection. Check Gateway connection status and
the broker's service/network diagnostics before preparing another request. Do not disable
read-only mode or alter network/security settings to bypass this gate.

Deterministic tests now also kill a JVM after the simulated broker has durably
recorded a partial fill of 4/10 followed by cancellation. Two fresh recovery JVMs
must restore the cancelled state, filled quantity, position and broker identity,
rebuild the same ledger and retain exactly one send. This validates simulated
snapshot recovery, not real broker cancellation callbacks or live reconciliation.

Network-check reference (checked 2026-12-11): [IBKR connectivity diagnostics](https://www.interactivebrokers.com/support/faq/content/check-solve-connectivity-issues-affecting-104945705).

## Next supervised acceptance record

Before enabling any submission capability, prepare a private review record with
the exact Paper account/client, source and JAR hashes, dedicated database/schema,
reviewed starting cash/positions, existing and uncertain orders, symbol/conId,
quantity, price cap, tick, currency, DAY/IOC policy decision, session window and
kill-switch path. Specify the cancellation trigger, possible fill outcome,
process-kill point and expected restart/order/execution/position queries. Agree a
rollback owner and keep Python stopped for the supervised trial. Do not infer
zero holdings or empty orders from missing query completion markers.

Contract qualification and the semantics above must be resolved first. Present
that concrete record for separate order authorization. The current packaged
entry points still provide offline planning and contract-only probing; no
operational submission command or account-owner switch has been added. A future
cutover requires successful real lifecycle/recovery receipts and an explicit
single-executor assignment. Until then Python remains the operational owner.

## Preserved SGD allocation and IOC descriptions

The user selected preserving the existing SGD-funded IOC policy on 2026-12-11.
The new pure Java `AllocationPolicy` ports Python's `compute_allocation`, including
settled-cash minimums, existing exposure, reference bands, share caps, stock/FX
slippage, tick rounding, 0.5% default cash buffer and whole-dollar USD funding
ceiling. Arithmetic preserves 28-significant-digit half-even operation rounding. It does
not emulate Python Decimal's exponent bounds or overflow/underflow flags;
pathological exponent inputs are outside the equivalence claim.
It does not change the generic planner or existing stock-only ledger/transport.

The separate offline CLI accepts explicit snake_case policy/snapshot objects.
All decimal fields are strings; share caps are positive 32-bit integers and quote
live flags are JSON booleans. Include all policy fields, explicit currencies and
aware timestamps. Unknown fields, missing fields and implicit scalar coercions
are rejected. The templates below are synthetic historical fixtures, not current
quotes or approved orders:

```bash
java -jar "$JAVA_CORE_JAR" allocation-plan \
  config/paper-allocation-policy.example.json \
  config/paper-allocation-snapshot.example.json 2026-12-11T15:00:00Z
python -m competition_tools.java_allocation_parity \
  --java "$JAVA_HOME/bin/java" --jar "$JAVA_CORE_JAR" \
  --policy config/paper-allocation-policy.example.json \
  --snapshot config/paper-allocation-snapshot.example.json --at 2026-12-11T15:00:00Z
```

Keep real private inputs and output receipts outside source. The Java output
contains all seven allocation values plus FX-before-stock IOC leg descriptions,
input hashes, and explicit fresh-check/confirmed-FX-fill prerequisites. When
existing settled USD covers the buffered notional there is no FX leg. These
objects omit operational account/stock contract identity and cannot be submitted.
The comparison invokes the actual Python policy and actual Java JAR, checks all
seven values and leg pair/side/quantity/limit/IOC semantics and returns
`allocation_plan_match` only for that scoped comparison. It records the evaluation
time and hashes, rejects changed inputs and always keeps `cutoverReady=false`.

Actual-JAR CI covers funded/unfunded USD balances, existing exposure, precision,
stale stock/FX, reference/currency/share-cap/cash rejection. Rejected fixtures are
also checked directly against Java; they do not establish identical rejection
codes for all invalid inputs. This is policy calculation evidence, not a running
funding executor. IOC broker transport, qualified CASH identity, what-if,
confirmed FX settlement, refreshed stock sizing, durable stage progression and
restart reconciliation still need separate implementation and supervised Paper
acceptance. The old generic adapter still uses DAY and cannot send these leg
descriptions. No FX/order submission, daemon or cutover command was introduced.


## Investigation update (2026-12-11)

The global `2157/secdefhk` warning did not prevent SPY or USD/SGD contract lookup.
The old probe stopped before reading those results. See [Latest investigation](java-execution-exploration.md). Orders and cutover remain disabled.


## Next allocation protocol experiment

[Offline allocation recovery experiment](allocation-recovery-experiment.md) records 34 synthetic scenarios and the production design proposal. It does not activate an executor.

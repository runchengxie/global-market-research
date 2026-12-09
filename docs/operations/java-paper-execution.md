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
submission, background daemon activation or auto-login.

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

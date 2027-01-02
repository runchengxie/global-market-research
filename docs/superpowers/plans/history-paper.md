# Paper execution · Implementation history

These plans describe gateway experiments and acceptance criteria. They grant no access or trading permission.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-11-04 · Linux Paper Gateway</summary>

[2026-11-04-linux-paper-gateway.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-04-linux-paper-gateway.md)

# Linux Paper Gateway Implementation Plan

Goal: deliver an independently tested single-attempt launcher and deploy without login.
Architecture: stdlib-only Python validation and process supervisor, invoking the original IBC Java entry point with external configuration and a reviewed file manifest.
Spec: ../specs/2026-11-04-linux-paper-gateway-design.md

- ☐ Add failing tests for config safety, redaction, non-launching checks, manifest tampering, process/lease exclusion, timeout and explicit activation.
- ☐ Implement `competition_tools.linux_gateway_launcher` and a public example configuration; keep Windows behavior unchanged.
- ☐ Synchronize English and Chinese operations guidance. Run root validation and review the branch.
- ☐ Merge checked PR, deploy stable code and IBC externally, and run check/dry-run only. Record retention evidence.

Review focus: special characters in credentials must remain in Java Properties; symlinks and weak permissions fail closed; occupied sessions/leases are not taken over; timeouts retain recoverable state; no local test claims actual broker compatibility.

</details>

<details>
<summary>2026-11-08 · Prospective shadow workflow</summary>

[2026-11-08-shadow-workflow.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-shadow-workflow.md)

# Prospective shadow workflow Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline.

**Goal:** Save prospective drafts/decisions, evaluate later paired outcomes and reconcile reported NAV components offline.
**Architecture:** Compose strategy_case and immutable evidence helpers in shadow.py/CLI. Independent nav_change.py owns broker-reported component arithmetic; no execution/research imports.
**Tech Stack:** Python stdlib and existing locked root test environment.
**Spec:** docs/superpowers/specs/2026-11-08-shadow-workflow-design.md

## Global Constraints

No orders, broker login, scheduler or public account data. Preserve missing strategy parameters as null. Real prospective entries use current UTC, no CLI backdating. Outputs external, fresh and sealed. English and zh-CN guides aligned. No claim of full price/FX attribution or model efficacy.

## Review Focus

- Blocked or tampered historical entries cannot become actionable strategy performance.
- Later observations bind exact decision, account, currency and causal interval.
- Unknown NAV fields and mixed profit modes cannot silently disappear.
- Preserve component overlap/FX limitations and reject malformed numeric values.
- Keep observed holdings separate from an approved risk budget and research lanes separate.

### Task 1: Prospective draft, diary and later observation evaluation

Files: create competition_review/shadow.py and shadow_cli.py; tests/competition_tools/test_shadow_workflow.py.
Interfaces: prepare(case_file, output, now=None), record(case_file, output, now=None), evaluate(entry_root, outcome_file, output, now=None). Injectable clock is Python-only for deterministic tests; CLI always current UTC.
- ☐ Write failing draft/record/evaluation tests and observe RED.
- ☐ Implement using build_case, verify_seal, new_output, digest, Decimal, full return-key/causal bindings.
- ☐ Verify GREEN, static checks and commit.

### Task 2: Reported NAV bridge and operations

Files: create competition_review/nav_change.py; extend same CLI with nav --snapshot --output; tests/competition_tools/test_nav_change.py; EN/zh-CN docs/operations/prospective-strategy.md, link competition-review docs.
Interfaces: explain_nav(raw, expected_account, base_currency) -> dict; explain_bundle(snapshot_root, output) -> dict. Compare latest period-endingNAV to recomputed snapshot.
- ☐ Write failing component/overlap/identity/mode/tamper tests; observe RED.
- ☐ Implement conservative report arithmetic and bilingual guides; run actual retained report and save private draft/entry/NAV outputs.
- ☐ Final full root tests, fresh whole-branch review and exact-head PR checks; integrate under standing authorization, verify main/Pages, retain artifacts/runtime and remove only task Git assets.

</details>

<details>
<summary>2026-12-09 · Java Paper execution</summary>

[2026-12-09-java-paper-execution.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-09-java-paper-execution.md)

# Java Paper execution implementation plan

> Execute serially with `superpowers:executing-plans`; the user approved the design.

**Goal:** Build an experimental Java execution service through offline IBKR adapter validation.

**Architecture:** Independent Maven/Spring Boot application, PostgreSQL ledger,
local control and simulated/official brokers. Preserve Python research and execution.

**Tech Stack:** Java 21, Spring Boot 4.2.0, PostgreSQL JDBC, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-09-java-paper-execution-design.md`

## Global constraints

No broker connection or submission during development. Operational execution stays
disabled. JP/US v1 only; private state and generated builds remain outside source.

## Review focus

Concurrent duplicate intents, conflicting callback identity, empty recovery
snapshots, late fills after cancellation, and database connection loss must block
unsafe sends rather than produce optimistic success.

### Task 1: Durable lifecycle

Files: `services/paper-execution-java/pom.xml`, `src/main/java/org/globalmarket/paper/{Order,Ledger,Executor,Broker}.java`, corresponding JUnit tests.

Interfaces: immutable intent, order and event records; `Ledger.admit`,
`Ledger.apply`, account session and `Executor.submit/reconcile`.

- ☑ Write tests for duplicate admission, conflicts, partial fill/cancel,
  timeout, incomplete recovery and real process kill/restart.
- ☑ Run tests and observe missing lifecycle behavior.
- ☑ Implement transactional ledger and fail-closed simulator execution.
- ☑ Run unit and isolated PostgreSQL suites; commit.

### Task 2: Input planning and IBKR boundary

Files: `Handoff.java`, `Planner.java`, `IbkrBroker.java`, official SDK Maven profile,
matching tests and shared v1 fixtures.

Interfaces: validated handoff becomes decimal order intents using explicit market
facts; broker callback identities become ledger events and complete snapshots.

- ☑ Write rejection/planning tests and broker callback/recovery tests.
- ☑ Observe failures, implement v1 planning and the official SDK adapter.
- ☑ Compile pinned SDK profile and run callback tests with no Gateway.
- ☑ Commit adapter and contract work.

### Task 3: Independent delivery

Files: Spring entry point, local CLI, Java CI workflow, bilingual service and
operations docs, architecture and release-check links.

- ☑ Add default-disabled CLI acceptance test and execute it before wiring.
- ☑ Implement local control and independent CI, document exact commands.
- ☑ Run Java verification and existing root checks; independent branch review.
- ☑ Fix substantive findings with regression tests; commit and deliver PR.
- ☐ Merge after applicable checks, verify and clean only this task's resources.

## Progress

Design approved in conversation on 2026-12-09. Native serial implementation is used
because lifecycle, database and broker contracts share state. Builder review added
coverage requirements, mandatory official SDK compilation and strict recovery.

Independent review found five substantive lifecycle/timing issues. Each was reproduced by a regression test and fixed before delivery: raw evidence without committed projection, STOP created during queries, crossing the close, pending submission states, and serial snapshot latency. Streaming quote receipt times and explicit session closing times now bound final checks. No deferred review findings.

</details>

<details>
<summary>2026-12-10 · Java Paper readiness continuation</summary>

[2026-12-10-java-paper-readiness.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-10-java-paper-readiness.md)

# Java Paper readiness continuation

Continue the approved Java migration design with a directly runnable, read-only
Paper connection and contract-qualification workflow. Python remains the execution
owner. This task does not authorize login, orders or scheduler/account cutover.

1. Add failing tests for a prepared, hash-bound request, private external files,
   changed config/runtime rejection, explicit approval and single-use attempts.
2. Implement the SDK-independent workflow and durable result receipts. Every
   receipt identifies the actual runtime and separates preparation, observed
   connection/qualification and still-required trading lifecycle gates.
3. Add an official-SDK main class and restricted read-only adapter; test real
   callback mapping, duplicate/ambiguous contracts, timeout and disconnect cleanup.
4. Document exact prepare/connect commands in both languages and run the full
   Java profiles plus relevant Python gates. Review the complete change, deliver
   by PR and integrate under standing authorization after applicable checks.
5. Inspect local prerequisites without changing Gateway or production settings.
   If Paper Gateway/login is unavailable, report that operational gate explicitly
   with the prepared command; do not claim the execution owner has switched.

Actual local inspection on 2026-12-10 found no listener on 4002 or 7497. The existing
Nodit research timer and locked Paper allocation worktree are outside this task.

</details>

<details>
<summary>2026-12-11 · Execution exploration and contract-probe correction</summary>

[2026-12-11-execution-exploration.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-11-execution-exploration.md)

# Execution exploration and contract-probe correction

Observed one authorized contract-only diagnostic on the existing Paper connection.
It retained global2157/secdefhk, then a valid SPY contract and its query-end marker
about 4.4 seconds after connection. No orders or account mutation occurred.

The production probe currently exits on any2157 before observing the request's
actual outcome. Correct only its read-only classification: global(-1)2157 is a
retained service warning, not proof that this specific query failed. Success still
requires exactly one matching contract, expected request ID and end marker before
the original deadline. Request-specific2157, unknown errors, unexpected callback
identities, order activity and incomplete/ambiguous/mismatched contracts fail.
Keep all order/cutover gates false. Do not relax operational broker handling.

- ☑ Add failing fixtures for warning+complete contract, warning-only timeout,
  warning+request error and request-specific2157.
- ☑ Add bounded sanitized service-warning diagnostics, preserving old diagnostic
  constructors for existing callers; implement scoped classification.
- ☑ Run offline tests and independent review. Repeat the reviewed production
  probe once with a fresh request to establish contract-only acceptance.
- ☑ Publish bilingual exploration report covering actual IOC/facts/stage/cash
  recovery gaps and a three-PR implementation sequence. Do not present planning
  or generic stock recovery as a completed allocation executor.
- ☐ PR/checks/current-combined merge, main/Pages verification, private retention
  and task-only branch/worktree cleanup.

</details>

<details>
<summary>2026-12-11 · Java acceptance continuation</summary>

[2026-12-11-java-acceptance.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-11-java-acceptance.md)

# Java acceptance continuation

Implements the already approved 2026-12-09 Java Paper migration design.

- ☑ Inspect Paper shutdown/service evidence. Use a new single-attempt launcher profile referencing existing credential source, preserve old profiles/settings/lease. Retest connection and contract-only gate with a fresh reviewed request. No submission or cutover.
- ☑ Add offline Python/Java parity harness invoking actual planners on identical inputs. Explicit quantity deltas are comparable; weight derivation/risk and SGD funding are reported as separate/unverified semantics. Include matching BUY/SELL/no-op/JP lots and rejected/different inputs. Never report full cutover parity from partial comparison.
- ☑ Extend hard JVM process-death recovery coverage to partial fills/cancel/positions, retaining no-resend assertion.
- ☑ Document observed gates and concrete supervised lifecycle/cutover prerequisites; preserve private evidence.
- ☐ Run tests, independent review, PR CI, merge current combined result, verify main and Pages, cleanup only this task.

Broker order submission and production activation remain gated by separately reviewed concrete account/order/baseline proposal.

Observed limitation: fresh 2026-12-11 read-only request again failed qualification with IBKR 2157 after account match. The broker gate remains not_verified. No order gate or cutover was performed. Quantity-only comparison is intentionally insufficient for operational parity.

</details>

<details>
<summary>2026-12-11 · SGD IOC allocation migration plan</summary>

[2026-12-11-java-sgd-ioc.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-11-java-sgd-ioc.md)

# SGD IOC allocation migration plan

Implements `../specs/2026-12-11-java-sgd-ioc-design.md` and the user's explicit policy decision.

- ☑ Port pure policy with red/green Java tests; retain validation/error ordering and Decimal arithmetic.
- ☑ Add disconnected allocation-plan JSON bridge and explicit IOC stage descriptions. No send path.
- ☑ Add actual Python/Java policy comparison and required real-JAR fixture matrix in Java CI.
- ☑ Document policy parity versus still-unverified transport/stage recovery and retain evidence.
- ☐ Independent review, tests, PR checks, integrate current combined revision, verify main/Pages, task-only cleanup.

</details>

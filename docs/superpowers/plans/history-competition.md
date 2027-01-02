# Competition and reconciliation · Implementation history

The competition plans describe the original scope. Later records cover statements, reconciliation and missing evidence.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-09-03 · Competition Execution Platform</summary>

[2026-09-03-competition-execution-platform.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-03-competition-execution-platform.md)

# Competition Execution Platform Implementation Plan

> Historical implementation plan for the competition execution platform. Tasks are recorded as originally proposed; see current code and tests for completion status.

**Goal:** Implement standard target handoff, NautilusTrader/IBKR execution, event logging, recovery, and competition audit.

**Architecture:** Keep Nira and `research-workspace` as independent research sources. This repository is a local execution monorepo. A Windows runner connects to IBKR Gateway; Linux produces target files. Event logs and reconciliation establish order facts and recover state.

**Stack:** Python 3.12, NautilusTrader, IBKR TWS API, Pydantic/dataclass schemas, JSON/JSONL, pytest, and uv.

## Constraints

- Do not copy research code into the competition project; connect with `targets.json`, `lineage.json`, and stable schemas.
- The Windows runner defaults to IBKR Paper Gateway at `127.0.0.1:4002`.
- Live execution requires separate configuration, explicit safety switches, and human supervision.
- Unknown order status must be resolved through events or reconciliation.
- Never commit credentials, account details, order logs, or run artifacts.
- Use an isolated worktree and feature branch for each task; merge through a reviewed PR.

## Planned tasks

1. Freeze contracts and market model: test target validation, Japan symbols, currency, exchange, and lot-size rules; implement typed contracts and market normalization.
2. Add Nira target handoff: test reading an external target without importing Nira source paths; preserve lineage and validate output.
3. Add the NautilusTrader execution boundary: test Paper-only defaults, environment resolution, and dry-run behavior.
4. Implement the IBKR event adapter: test contract mapping and order/fill/error/disconnect event normalization; conduct a supervised Paper contract smoke test.
5. Add durable event journal and projections: test duplicate events, restart recovery, and idempotency.
6. Add broker reconciliation and competition evidence export.

Each task requires focused tests and a reviewed commit. This is a historical plan; current tests and source code are authoritative for actual implementation status.

</details>

<details>
<summary>2026-09-03 · Competition MVP</summary>

[2026-09-03-competition-mvp.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-03-competition-mvp.md)

# Competition MVP Implementation Plan


**Goal:** Freeze a competition-specific configuration and artifact, then safely convert current positions into Paper-only broker-neutral rebalance intents.

**Architecture:** Keep research outside this repository. A checked-in non-secret competition config describes the run, while each immutable run directory contains normalized targets, lineage, resolved config, and evidence. A pure rebalance planner compares target quantities with a position snapshot and emits signed order intents; broker adapters consume those intents without making portfolio decisions.

**Tech Stack:** Python 3.12, dataclasses, JSON, pytest, existing contract and audit packages.

**Spec:** `docs/superpowers/specs/2026-09-03-competition-execution-platform-design.md` and the approved chat design for the competition MVP.

## Global Constraints

- Research code remains outside this repository and crosses the boundary only through `targets.json` and `lineage.json`.
- Windows runner defaults to Paper and dry-run; no test places a real order.
- Live execution requires explicit environment guards and human supervision.
- Existing run artifacts are immutable by default and credentials never enter config or evidence.
- Every production behavior change is introduced by a failing test first.

### Task 1: Add the competition run configuration

**Files:**
- Create: `config/competition-2026-hk.json`
- Create: `tests/test_competition_config.py`

**Interfaces:**
- Produces a JSON object with explicit strategy, market, benchmark, portfolio, eligibility, cost, and execution fields.

- ☐ **Step 1: Write the failing test**

```python
def test_competition_config_is_explicit_and_paper_safe():
    config = json.loads(Path("config/competition-2026-hk.json").read_text())
    assert config["market"] == "HK"
    assert config["benchmark"] == "HSCI"
    assert config["execution"]["environment"] == "paper"
    assert config["execution"]["dry_run"] is True
    assert config["eligibility"]["min_holding_rate"] == 0.5
```

- ☐ **Step 2: Run the test and verify it fails**

Run: `pytest tests/test_competition_config.py -q`
Expected: FAIL because `config/competition-2026-hk.json` does not exist.

- ☐ **Step 3: Add the minimal non-secret JSON configuration**

Use `HK` and `HSCI` as the initial explicit choices, with a comment-free JSON file and a `pending_confirmations` array for rules still awaiting written confirmation.

- ☐ **Step 4: Run the test and verify it passes**

Run: `pytest tests/test_competition_config.py -q`
Expected: PASS.

- ☐ **Step 5: Commit**

```bash
git add config/competition-2026-hk.json tests/test_competition_config.py
git commit -m "chore: freeze initial competition configuration"
```

### Task 2: Publish immutable frozen run artifacts

**Files:**
- Create: `packages/audit/artifacts.py`
- Create: `tests/audit/test_artifacts.py`
- Modify: `packages/audit/__init__.py`

**Interfaces:**
- `publish_frozen_run(run_root: str | Path, *, targets: Mapping[str, Any], lineage: Mapping[str, Any], config: Mapping[str, Any], metrics: Mapping[str, Any]) -> Path`
- The function creates `targets.json`, `lineage.json`, `resolved-config.json`, `metrics.json`, and `evidence.json`; it raises `FileExistsError` if the run directory already exists.

- ☐ **Step 1: Write the failing tests**

```python
def test_publish_frozen_run_writes_complete_artifact(tmp_path):
    run = publish_frozen_run(tmp_path / "run-001", targets=TARGETS, lineage=LINEAGE,
                             config=CONFIG, metrics={"sharpe": 0.8})
    assert run.joinpath("targets.json").is_file()
    assert json.loads(run.joinpath("evidence.json").read_text())["environment"] == "paper"

def test_publish_frozen_run_does_not_overwrite_existing_run(tmp_path):
    publish_frozen_run(tmp_path / "run-001", targets=TARGETS, lineage=LINEAGE,
                       config=CONFIG, metrics={})
    with pytest.raises(FileExistsError):
        publish_frozen_run(tmp_path / "run-001", targets=TARGETS, lineage=LINEAGE,
                           config=CONFIG, metrics={})
```

- ☐ **Step 2: Run the tests and verify they fail**

Run: `pytest tests/audit/test_artifacts.py -q`
Expected: FAIL because `publish_frozen_run` is not defined.

- ☐ **Step 3: Implement the smallest artifact publisher**

Validate the target payload through `NiraTargetHandoff`, validate evidence through `validate_release_evidence`, write JSON with UTF-8 and a final newline, and create the destination only after checking that it does not exist.

- ☐ **Step 4: Run the tests and verify they pass**

Run: `pytest tests/audit/test_artifacts.py -q`
Expected: PASS.

- ☐ **Step 5: Commit**

```bash
git add packages/audit tests/audit
git commit -m "feat: publish immutable competition run artifacts"
```

### Task 3: Add signed rebalance planning and Paper adapter support

**Files:**
- Create: `packages/contracts/orders.py`
- Create: `packages/execution_policies/rebalance.py`
- Create: `tests/execution/test_rebalance.py`
- Modify: `adapters/ibkr/events.py`
- Modify: `apps/execution_runner/runner.py`

**Interfaces:**
- `PositionSnapshot = Mapping[str, Decimal]`
- `OrderIntent(order_id: str, symbol: str, side: Literal["BUY", "SELL"], quantity: Decimal)`
- `plan_rebalance(targets: Sequence[ExecutionCandidate], positions: PositionSnapshot) -> tuple[OrderIntent, ...]`
- Positive target-minus-current quantity produces BUY; negative produces SELL; zero produces no intent.

- ☐ **Step 1: Write failing tests**

```python
def test_plan_rebalance_emits_buy_and_sell_deltas():
    intents = plan_rebalance(
        (ExecutionCandidate("0700.HK", Decimal("10"), Decimal("10")),
         ExecutionCandidate("0005.HK", Decimal("2"), Decimal("2"))),
        {"0700.HK": Decimal("4"), "0005.HK": Decimal("5")},
    )
    assert [(i.symbol, i.side, i.quantity) for i in intents] == [
        ("0700.HK", "BUY", Decimal("6")),
        ("0005.HK", "SELL", Decimal("3")),
    ]

def test_plan_rebalance_is_empty_when_positions_match():
    assert plan_rebalance((ExecutionCandidate("0700.HK", Decimal("10"), Decimal("10")),),
                          {"0700.HK": Decimal("10")}) == ()
```

- ☐ **Step 2: Run the tests and verify they fail**

Run: `pytest tests/execution/test_rebalance.py -q`
Expected: FAIL because `plan_rebalance` and `OrderIntent` do not exist.

- ☐ **Step 3: Implement the pure planner and adapter direction**

Keep planning independent of IBKR. Add `side` to the adapter’s order creation and submit each intent with its signed direction. Preserve the existing safety guard and never infer fills from `placeOrder` returning.

- ☐ **Step 4: Run focused and regression tests**

Run: `pytest tests/execution/test_rebalance.py tests/adapters/test_ibkr_events.py tests/execution -q`
Expected: PASS.

- ☐ **Step 5: Commit**

```bash
git add packages/contracts packages/execution_policies tests/execution tests/adapters adapters/ibkr/events.py apps/execution_runner/runner.py
git commit -m "feat: plan safe paper rebalances"
```

### Final verification

- ☐ Run `pytest -q`.
- ☐ Run `python -m strategies.nira.handoff validate --targets <paper-targets.json> --lineage <lineage.json>` with a non-secret sample artifact.
- ☐ Confirm no `.env.local`, credentials, account data, or order logs are staged.
- ☐ Record that IBKR connection, contract qualification, and order lifecycle still require a supervised Paper smoke test.

</details>

<details>
<summary>2026-11-07 · Competition strategy evidence</summary>

[2026-11-07-competition-review.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-competition-review.md)

# Competition strategy evidence implementation plan


**Goal:** Deliver a private declaration-aligned participation audit and daily review without changing positions.
**Architecture:** Focused root stdlib modules for participation math, evidence loading, daily review and CLI/report. Optional calendar provider remains lazy. Actual evidence and user-pasted declaration stay outside Git.
**Tech Stack:** Python3.12, Decimal, existing external storage/seal helpers and optional pinned exchange_calendars.
**Spec:** `docs/superpowers/specs/2026-11-07-competition-review-design.md`

## Global Constraints
No broker/network collection, orders, platform/scheduler/config changes or raw private data in Git. Unknown is not zero; local snapshots are not official daily facts. Daily report is not a trading handoff. Existing declaration and edit-lock govern proposals; no retroactive policy claims.

## Review Focus
- Same-time conflicting snapshots cannot be silently selected by file ordering.
- UTC/HKT dates and market session labels must not be conflated, including the contest end at06:00HKT.
- Partial daily information cannot establish flat days or route eligibility.
- Fresh targets require a causally prior PIT/Ranker chain; stale or future inputs must block.
- A proposed policy and advertised account capabilities cannot become execution authorization or proof of registration/account binding.

### Task 1: Participation evidence and arithmetic
Files: `src/competition_tools/competition_review/{__init__,participation,evidence}.py`, `tests/competition_tools/test_competition_review.py`.
Interfaces: `summarize_days(rows)` computes elapsed-only three-valued route statuses; `future_bounds(known_sum,known_days,unknown_past,remaining)` is conditional unlevered planning; `load_observations(root,as_of)` returns private observations+source hashes/errors; `calendar_scenario(name,as_of)` returns completed/full contest sessions; `daily_rows(sessions,facts)` preserves unknown fields.
- ☑ Test complete/unknown/OR/intraday cases, duplicate/conflicting inputs and time/session boundaries; observe failures.
- ☑ Implement pure arithmetic and strict offline evidence loading; verify focused tests, commit.

### Task 2: Declaration-aligned daily review
Files: `competition_review/{decision,cli}.py`, additional tests; EN/zh-CN guides under `docs/operations/competition-review*`.
Interfaces: `review_decision(policy,inputs,decision_time)` returns blocked/review_required/maintain_candidate, binding hashes and no order fields. CLI consumes explicit external declaration/snapshot root/optional normalized-facts input, writes a new sealed private report. Draft policy retains required nulls and prospective-only options.
- ☑ Test stale/future/unbound/incomplete sources, causal source chain and valid maintain versus drift/risk review; observe failures.
- ☑ Implement scoped report/CLI and private draft contract; document normalized inputs, official-rule uncertainty, local-vs-platform collection and recovery checklist.
- ☑ Run actual read-only audit, relevant/full tests and independent finalreview; fix findings RED/GREEN; PR/CI/merge/main verification, private retention and task cleanup.

## Implemented scope adjustment

The CLI inventories snapshots and leaves all official daily facts unknown. A normalized statement importer is deferred until the organizer calendar, account binding and rate definitions are established; pure arithmetic remains directly testable. Actual audits are sealed private bundles, not execution promotion. Independent review identified policy type validation, effective-versus-available freshness and parent-hash lineage; regression cases now cover these. No broker verification was attempted.

</details>

<details>
<summary>2026-11-07 · Reviewed statements</summary>

[2026-11-07-competition-statements.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-competition-statements.md)

# Reviewed statements implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline; one whole-branch review at the end.

**Goal:** Make reviewed daily account evidence consumable and document actual strategy implementation gaps.
**Architecture:** One focused statement validator under competition_review and a small extension of its existing CLI. Pure participation arithmetic remains canonical. Actual records stay external.
**Tech Stack:** Python 3.12 stdlib, existing Decimal/path/hash/seal helpers; optional calendar dependency unchanged.
**Spec:** docs/superpowers/specs/2026-11-07-competition-statements-design.md

## Global constraints
No network/broker collection, credentials, executable targets, platform or scheduler edits. Existing sealed evidence is immutable. Missing/partial days unknown. All public docs English/zh-CN aligned. Input claims do not certify official eligibility.

## Review focus
- Source paths cannot escape input parent or point into output.
- Future or partial-day observations cannot establish completed-day facts.
- Calendar completeness is a reviewed assertion, not inferred from supplied days.
- Mixed account/currency and declaration binding fail closed.
- Reproducible CLI reports must change when supplied daily evidence changes.

### Task 1: Statements and CLI
- ☑ Add failing synthetic statement tests for complete/missing/intraday/OR cases and malformed provenance, dates and source paths.
- ☑ Implement statements.py validation and add CLI optional bundle and paired policy/decision arguments; preserve old calls.
- ☑ Test CLI ingestion end to end, dynamic summaries, hash checking and no overwrite; document exact normalized contract and export preparation.

### Task 2: Evidence exploration and delivery
- ☑ Inventory existing exports and strategy evidence, retaining scope/exclusions/hash receipts outside Git; write private EN/zh-CN findings and recovery/research sequence.
- ☐ Run focused/full tests, lint/import checks and fresh-context whole-branch review; fix material findings with regression coverage.
- ☐ PR, exact-head CI, authorized integration, main/deployment verification, private retention and task-only cleanup.

## Execution ruling

User clarified they did not manually export statements and prior Codex may have implemented collection. Read-only inspection confirmed existing snapshot/monitor/settlement scripts but no saved official statement within the recorded active-data scope. Existing scripts/jobs were not modified or started. Independent review identified remote date labels paired with historical windows; regression tests now reject implausible labels while allowing adjacent civil-day conventions. Calendar completeness and source authenticity remain attributed assertions.

</details>

<details>
<summary>2026-11-07 · Flex collection</summary>

[2026-11-07-flex-collection.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-flex-collection.md)

# Flex collection implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline, with one whole-branch final review.

**Goal:** Collect private account reporting via explicitly supplied Flex configuration and make its coverage inspectable.
**Architecture:** Three focused stdlib modules beside existing private-review code; no changes to execution core or the registered strategy.
**Tech Stack:** Python3.12 urllib/XML/Decimal, existing external path/hash/seal helpers.
**Spec:** docs/superpowers/specs/2026-11-07-flex-collection-design.md

## Global constraints
Private explicit config only; no token/query/account values in public code or logs; no broker login, orders, template/token/scheduler edits. Unknown coverage is not zero. No derived official eligibility or executable targets.

## Review focus
Redirect/response-URL credential leakage; XML entity expansion/oversize; wrong linked account; SUMMARY/LOT duplication; missing section or date coverage mistaken for complete history.

### Task1: Client and parser
- ☑ Write failing tests for placeholder/no network, bounded polling, rejected redirect/host, sanitized errors, exact account binding, dates and position units.
- ☑ Implement config/client and bounded XML report inspection; verify relevant tests.

### Task2: CLI and delivery
- ☑ Test collect/inspect sealed external artifacts and overlap/no-overwrite; implement CLI and EN/zh-CN guide.
- ☑ Preserve local placeholder and first-run status; write private holding and corporate-action review using primary sources.
- ☐ Run root tests/lint/import boundaries; whole-branch review and regression fixes; PR/exact-head CI/authorized merge/main deployment verification/retention/task-only cleanup.

## Execution updates

User filled the local credential placeholder and authorized collection. Read-only acquisition succeeded and yielded source data for offline inspection; no private statistics are included here. Explicit dash aggregate placeholders are not accounts/positions. NAV-in-base may establish observed base currency without AccountInformation. Discovery retains no unbound raw report. Independent review required conid-aware execution grouping and statement-period checks; regressions also cover XML-encoded credential echoes. Official ratios and registration/model linkage remain unverified.

</details>

<details>
<summary>2026-11-08 · Daily evidence reconciliation</summary>

[2026-11-08-daily-reconciliation.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-daily-reconciliation.md)

# Daily evidence reconciliation implementation plan

> Implement inline with superpowers:executing-plans and a fresh whole-branch review.

**Goal:** Produce a reproducible, missing-aware daily platform/broker evidence table.
**Architecture:** One offline daily_reconciliation module reuses existing declaration/snapshot/statement contracts; private holiday and checkpoint evidence remain unaccepted.
**Tech stack:** Existing locked root daily-data profile, no new dependency.
**Spec:** ../specs/2026-11-08-daily-reconciliation-design.md

## Global constraints

No official-rate inference, eligibility certificate, generic unreviewed importer, platform/broker action, scheduler or changed frozen policy. Same labels/numbers do not prove semantic equivalence. Preserve raw evidence and all missing rows; keep private materials external.

## Review focus

Account/currency/declaration mismatches; tampered/future inputs; platform dates absent at broker and reverse; duplicated executions; zero/missing metric distinction and non-equivalent rates.

### Task1: Reconciliation table

- ☐ RED tests for missing-platform rows, partial/platform-only days, zero vs null, descriptive gap, mismatched account/base/declaration, tampered sources/ledger, immutable output.
- ☐ Implement run(declaration_root,snapshot_root,output,*,statement_bundle=None,now=None), _join(broker_rows,execution_counts,platform_rows), current-time CLI. Reuse validation before fresh sealed bilingual output. No backdating CLI.
- ☐ GREEN targeted and existing statement/Flex regression tests, bilingual operations docs and competition-review links.

### Task2: Concrete private evidence and delivery

- ☐ Generate real current missing-platform reconciliation using existing sealed declaration/Flex inputs; preserve export-search scope and browser limitation.
- ☐ Inspect holiday blockers against exact last completed XTKS session, source presence and mark age. Keep frozen72-hour policy unchanged and record future policy options separately.
- ☐ Preserve first checkpoint preparation/status with no fabricated future observation; explicit missing official export and source contract checklist.
- ☐ Full/static tests, fresh whole-branch review, exact-head CI, standing-authorized integration/deployment verification, retention and task-only Git cleanup.

</details>

<details>
<summary>2026-11-08 · Flex reconciliation</summary>

[2026-11-08-flex-reconciliation.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-flex-reconciliation.md)

# Flex reconciliation implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline with one final whole-branch review.

**Goal:** Produce a checked observed stock/cash snapshot from the expanded read-only Flex report.
**Architecture:** Pure flex_reconciliation.py and a small flex_cli.py integration; use existing strict report/Decimal helpers, never research or execution imports.
**Tech Stack:** Python3.12 stdlib/Decimal and existing private seal workflow.
**Spec:** docs/superpowers/specs/2026-11-08-flex-reconciliation-design.md

## Global constraints
No orders, targets, broker login, token/query/scheduler/production activation. No private account data in Git. Reported dates are not certified official sessions. Observed weights are not target weights.

## Review focus
Mixed-date FX or positions; base summary double counting; short/negative cash handling; incomplete identity/marks; offsetting unsupported assets hiding a zero residual.

### Task 1: Pure reconciliation and CLI
- ☑ Write failing synthetic FX/valuation/NAV/cash/LOT and stale/missing/conflicting-source tests.
- ☑ Implement latest-date checks and component statuses, documented fixed tolerances and conservative weights; emit snapshot.json through existing collector.
- ☑ Verify CLI regression/seal behavior and EN/zh-CN documentation.

### Task 2: Actual verification and integration
- ☐ Offline re-inspect the retained new query result and update the private marked-holdings/cash report and source receipts.
- ☐ Run affected/full tests, Ruff/import boundaries, whole-branch review and necessary regressions.
- ☐ PR/exact-head CI/standing authorized integration/main deployment verification/private retention/task-only cleanup.

## Review ruling

Independent review found that filtered incomplete latest rows could permit an older fallback and unsupported position rows could disappear. The reconciliation now derives position dates before filtering, blocks incomplete current Summary rows and preserves unsupported rows/source diagnostics. Receipt/CLI expose reconciliation status separately from acquisition status. Regression coverage also blocks ambiguous conids and Decimal overflow. No change to query settings or execution promotion.

</details>

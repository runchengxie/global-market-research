# Portfolio research and accounting · Implementation history

Start with the ETF and Hong Kong baselines. Check how each later allocation treats accounting and target definitions.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-09-10 · Global ETF Rotation Baseline: Historical Plan</summary>

[2026-09-10-global-etf-rotation-baseline.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-10-global-etf-rotation-baseline.md)

# Global ETF Rotation Baseline: Historical Plan

> This plan records the approach for the 2026-09-10 research baseline. The strategy is separate from the Hong Kong competition strategy.

**Goal:** Build an auditable multi-market ETF rotation baseline from six stored daily ETF series and compare it with buy-and-hold and pure momentum.

**Architecture:** Add a separate `strategies/global_etf_rotation` module without changing the Hong Kong candidate. Form monthly signals using common trading dates, 3/6/12-month momentum, and 60-day volatility. Hold Top-K assets; move to cash when absolute-momentum or risk conditions fail. Report currency, calendar, and data-coverage limitations.

**Stack:** Python 3.12 standard library, pytest, existing competition metrics, and stored daily ETF CSVs.

## Constraints

- Use only SPY, 2800, ISF, STW, XIU, and ES3 daily close/volume in the recorded snapshot.
- No real-time data, order book, leverage, shorting, or order submission. This is separate research and does not replace the Hong Kong configuration.
- Rebalance monthly using data available before the signal date. Use common dates; do not forward-fill beyond the next common date.
- Default to at most three ETFs, a 45% single-name cap, and at least 10% cash; all settings are configurable.
- Record source snapshot, asset count, common dates, currency/FX limits, costs, and comparison metrics.

## Planned tasks

1. Add daily ETF input and strategy interfaces; test parsing, common-date alignment, look-ahead, and empty-history handling.
2. Implement momentum, volatility, and cash-defensive selection.
3. Add benchmark alignment, costs, metrics, and report output.
4. Run focused tests and record the limitations of the research result.

</details>

<details>
<summary>2026-09-10 · Hong Kong Momentum and Volatility Baseline: Historical Plan</summary>

[2026-09-10-hk-momentum-volatility-baseline.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-10-hk-momentum-volatility-baseline.md)

# Hong Kong Momentum and Volatility Baseline: Historical Plan

> This plan records the approach used for the 2026-09-10 baseline. It is research documentation, not the selected competition strategy.

**Goal:** Build an auditable low-frequency Hong Kong momentum and volatility-control baseline from available daily data and compare it with 2800 buy-and-hold and pure momentum.

**Architecture:** Keep research in the existing `strategies/international_lite` boundary and add a CSV-based Hong Kong portfolio backtest. The execution side remains Paper-first with `dry_run=true`; research backtests do not connect to order submission. Use a fixed data snapshot, lagged signals, explicit costs, and competition diagnostics.

**Stack:** Python 3.12 standard library, pytest, existing `strategies.international_lite` modules, and daily CSV inputs from the audited Hong Kong stock and 2800 snapshots.

## Constraints

- Use only stored Hong Kong daily data that passed basic quality checks; do not claim PIT fundamentals, real-time, Level 1/2, or order-book data.
- Long-only Hong Kong equities; no leverage, shorting, futures, options, or depth signals.
- Rebalance monthly. Signals use only closes known before the rebalance; holding-period returns begin on the next trading day.
- Defaults: 10 names, 12% single-name cap, 2% cash; all parameters configurable.
- Report gross/net returns, costs, turnover, position rate, flat days, and competition diagnostics without claiming award eligibility.
- Do not change IBKR account, order, or live-data permissions; execution remains Paper and dry-run.

## Planned tasks

1. Define daily-bar input and typed backtest interface; test CSV parsing, sorting, missing closes, look-ahead, and empty universe.
2. Implement momentum/volatility ranking, monthly selection, portfolio caps, and turnover buffers.
3. Add benchmark alignment, transaction costs, metrics, and reproducible report output.
4. Run focused and strategy test suites; record the sample and limitations.

</details>

<details>
<summary>2026-10-02 · International Portfolio Research</summary>

[2026-10-02-international-portfolio-research.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-02-international-portfolio-research.md)

# International Portfolio Research Implementation Plan


**Goal:** Implement a reproducible local research path for ETF, individual-equity, and futures sleeves, with point-in-time factor validation and a common cost-aware comparison boundary.

**Architecture:** Keep instrument-specific inputs and sizing inside independent sleeves, then normalize their timestamped return/exposure outputs for comparison. Add a provider-neutral factor observation contract; QuantZone is an optional A-share source behind data-quality and entitlement gates. For non-A markets, factor definitions may inspire locally reconstructed features, but provider values and A-share cutoffs do not transfer.

**Tech Stack:** Python 3.12, existing `src/strategies` package layout, pytest, Ruff; no new mandatory dependencies or GitHub Actions usage.

**Spec:** `docs/superpowers/specs/2026-10-01-international-portfolio-research-design.md`

## Global Constraints

- Use local runs while GitHub Actions quota is unavailable; never place provider or broker credentials in tests, artifacts, Git, Pages, or CI.
- IBKR Paper is the only execution environment; this plan adds no live order path and submits no orders.
- Do not add the QuantZone SDK or authenticated requests until market coverage, point-in-time/revision semantics, quotas, price, and research/publication rights are confirmed.
- External indicator service is limited to the declared digital-asset sleeve; missing or stale observations disable only that overlay.
- Futures outputs must retain contract month, multiplier, tick size, currency, expiry, and roll identity; never represent them as an equity ticker/weight alone.
- Publish no raw licensed responses, credentials, account identifiers, holdings, orders, or unverified returns.

## Review Focus

- Provider revisions or late publication could leak future information; test availability cutoffs against observation and retrieval timestamps.
- Duplicate or conflicting factor rows could silently alter ranks; test deterministic rejection and source-version identity.
- A factor catalogue entry may lack formula or rights metadata; test that incomplete records remain ineligible rather than receiving a default.
- Futures roll gaps and contract multipliers can distort portfolio returns; test contract-boundary accounting and missing metadata rejection.
- Different market calendars and currencies can create mismatched comparison dates; test explicit date alignment and FX absence behavior.

---

## File Map

- Create `src/strategies/international_lite/factors.py` for provider-neutral factor metadata, observations, and point-in-time eligibility checks.
- Extend `src/strategies/international_lite/data_quality.py` only with shared validation helpers if needed; keep existing bar continuity behavior stable.
- Create `tests/strategies/test_factor_observations.py` for factor contract and leakage checks.
- Create `tests/strategies/test_factor_catalog.py` for eligibility and missing metadata checks.
- Modify `docs/operations/market-data-inventory.md` to include a clearly labeled QuantZone candidate status only after entitlement evidence is recorded; do not state coverage that has not been tested.
- Modify `docs/strategy/international-lite.md` to describe sleeve boundaries and known proxy limitations.
- Future sleeve-specific work remains split into subsequent executable chunks: ETF accounting/cost model, point-in-time equity universe, and futures contract/roll model.

## Implementation Tasks

### Task 1: Define point-in-time factor records

**Files:**
- Create: `src/strategies/international_lite/factors.py`
- Test: `tests/strategies/test_factor_observations.py`

**Interfaces:**
- Produces `FactorDefinition` with `provider`, `factor_id`, `name`, `formula_version`, `asset_scope`, `market_scope`, `license_status`, and `validated_markets` fields. `market_scope` is a comma-separated set of market codes; `validated_markets` is a tuple of market codes whose reconstruction/validation has passed.
- Produces `FactorObservation` with `provider`, `symbol`, `factor_id`, `period_end`, `available_at`, `retrieved_at`, `value`, and `source_version` fields.
- Produces `eligible_observation(observation, *, decision_cutoff) -> bool`.
- Produces `ensure_unique_observations(observations) -> None`, raising `ValueError` for duplicate provider/factor/symbol/period/version keys.

- ☑ Add tests that accept an observation only when `available_at <= decision_cutoff` and reject observations published after the cutoff, with missing or naive timestamps, or with non-finite values; test duplicate keys with equal and conflicting values.
- ☑ Run `uv run --locked pytest tests/strategies/test_factor_observations.py -q --basetemp .pytest-tmp` and confirm the new tests fail because the contract is not implemented.
- ☑ Implement immutable dataclasses and strict ISO-8601 datetime parsing; require timezone-aware timestamps and preserve source versions.
- ☑ Add duplicate-key validation for `(provider, factor_id, symbol, period_end, source_version)` and reject duplicate rows.
- ☑ Run `uv run --locked pytest tests/strategies/test_factor_observations.py -q --basetemp .pytest-tmp` and confirm all tests pass.

### Task 2: Gate factor catalogue eligibility

**Files:**
- Modify: `src/strategies/international_lite/factors.py`
- Test: `tests/strategies/test_factor_catalog.py`

**Interfaces:**
- Produces `factor_eligibility(definition, *, market, purpose) -> tuple[bool, tuple[str, ...]]`.
- Eligible purpose values are `research` and `public_summary`; unknown values fail closed.

- ☑ Test that QuantZone-like definitions without formula version, market scope, or confirmed license status are ineligible and return stable reason codes.
- ☑ Test that A-share scope is not eligible for a US/JP/HK market, while an explicitly scoped cross-market definition still requires the requested market to appear in `validated_markets`.
- ☑ Run `uv run --locked pytest tests/strategies/test_factor_catalog.py -q --basetemp .pytest-tmp` and confirm failure before implementation.
- ☑ Implement fail-closed checks; research requires `confirmed_research` or `confirmed_research_and_publication`, while public summaries require `confirmed_research_and_publication`. Do not infer rights from a package license or free-tier availability.
- ☑ Run both new factor test files; full suite pending final verification.

### Task 3: Document QuantZone validation protocol

**Files:**
- Modify: `docs/operations/market-data-inventory.md`
- Modify: `docs/strategy/international-lite.md`

- ☑ Add QuantZone as `candidate / not yet validated`; list required evidence: market/universe coverage, factor ID and formula/version, historical depth, first-available/as-of and revision behavior, survivorship/adjustment treatment, quota/pricing, and use/publication rights.
- ☑ State that non-A-market research may use factor names/definitions as hypotheses only and must rebuild from that market's native data.
- ☑ Do not add API keys, sample licensed payloads, or claims of coverage to the docs.
- ☑ Run the Pages content checker and scan the changed documentation for credentials or local paths.

### Task 4: Verify the local research boundary

**Files:**
- No additional files unless a concrete validation defect is found.

- ☑ Run `uv run --locked ruff check src/strategies/international_lite tests/strategies`.
- ☑ Run `uv run --locked pytest -q --basetemp .pytest-tmp` and `uv run --locked python -m compileall -q src`.
- ☑ Run the repository's Pages content checker and inspect `git diff --check`.
- ☐ Record any failed gate and fix the underlying issue before continuing; do not use GitHub Actions.

### Task 5: Implement independent instrument sleeves in follow-on chunks

**Files:**
- Extend existing `src/strategies/global_etf_rotation/` for ETF total-return/currency/cost assumptions.
- Create a point-in-time equity sleeve under `src/strategies/international_equities/` only after universe and delisting data are identified.
- Create futures instrument/accounting code under `src/strategies/international_futures/` only after contract metadata and roll source manifests are available.

- ☐ For each asset sleeve, first lock its data manifest, timestamp and calendar rules, cost assumptions, and one meaningful test before implementing a signal.
- ☐ Compare all sleeves only on explicitly aligned decision timestamps and common reporting currency; report missing dates and shorter-history limits.
- ☐ Add futures target schema v2 only in a separately reviewed change with v1 readers preserved and round-trip compatibility tests.

## Self-Review

- Spec coverage: factor provenance and QuantZone conditions are covered in Tasks 1–3; local safety and verification in Task 4; ETF/equity/futures sleeves and target v2 are explicit follow-on work in Task 5. Provider C, Index One, and supervised IBKR Paper gates remain covered by the design spec and are not enabled by this initial factor-contract increment.
- Step clarity: each first four tasks names exact files, interface/behavior, and local commands. Task 5 is deliberately a gated follow-on because the repo does not yet contain validated PIT equity/futures manifests; it forbids fabricating those inputs.
- Type consistency: `FactorDefinition` supplies catalog scope/licensing metadata; `FactorObservation` supplies timestamped values; eligibility consumes the definition and explicit market/purpose; point-in-time eligibility consumes the observation and cutoff.
- Review Focus coverage: timestamp leakage and duplicate conflicts are tested in Task 1; incomplete and cross-market definitions in Task 2; futures metadata and cross-market alignment are explicit gates in Task 5 before the respective implementation.
- Proportion: the initial executable scope establishes a small shared contract and licensed-source gate. It does not attempt to implement three separate backtest engines without validated input manifests.

## Execution status — 2026-10-02

- Tasks 1–4 completed locally; the factor contract, fail-closed catalog checks, QuantZone validation docs, and local verification passed.
- Task 5 remains a follow-on: no validated point-in-time A-share, international equity, or futures manifests have been added, and no three-sleeve backtest or target schema v2 is claimed complete.
- The initial baseline and final local suite pass with `uv run --locked pytest -q --basetemp .pytest-tmp` (123 baseline tests; 141 final tests). Ruff, compileall, Pages content check, and `git diff --check` pass.

</details>

<details>
<summary>2026-10-02 · Target Manifest v2</summary>

[2026-10-02-target-manifest-v2.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-02-target-manifest-v2.md)

# Target Manifest v2 Implementation Plan


**Goal:** Parse and serialize an independent international target manifest with explicit futures identity, and prove the existing execution path rejects it before side effects.

**Architecture:** Add a distinct `TargetManifestV2` and instrument variants in the contracts package. Keep the existing v1 wire reader unchanged; guard the runner's two execution entry points at runtime. Publish a separate v2 JSON Schema and explain which portfolio-level checks require Python validation.

**Tech Stack:** Python 3.12, standard-library dataclasses/Decimal/datetime, pytest, Ruff; JSON Schema validation through a test-only `jsonschema[format-nongpl]>=4.23,<5` dependency.

**Spec:** `docs/superpowers/specs/2026-10-02-target-manifest-v2-design.md`

## Global Constraints

- `TargetSet.from_dict` stays v1-only and rejects v2. No v2-to-v1 conversion, automatic version dispatch, or v2 broker adapter is added.
- No provider requests, broker connection, Paper order submission, or live trading is needed for this contract-only change.
- Keep source in `src/`; use synthetic fixtures, with no account identifiers, licensed raw data, or credentials.
- Required root fields: `schema_version`, `strategy_id`, `as_of`, `reporting_currency`, `targets`; reject additional fields and require nonempty targets.
- Weight and quantity use decimal strings. Weight is between zero and one; all target weights sum to at most one. Present quantities must be positive; futures require an integral contract count.
- Currency format is three uppercase letters; MIC format is four uppercase alphanumeric characters. These checks do not prove code assignment or broker support.
- Futures require contract month, expiry date, multiplier, tick size, roll-rule identity, settlement type, and margin-model identity.
- Preserve v1 reader and serializer behavior. Research run-manifest and lineage ownership remains with `quant-platform`.
- Test locally in the isolated worktree. Use `uv run --locked python -m pytest` with a workspace-local temporary directory.

## Review Focus

- Duck-typed or directly supplied v2 objects reaching execution: both runner methods must reject before broker calls or journal writes.
- Wrong JSON types, unknown nested fields, boolean/numeric decimal inputs: reject with `TargetValidationError`, including malformed root/target/instrument containers.
- Expiry on the as-of UTC date and invalid month/calendar dates: reject conservatively without normalizing impossible dates.
- Different futures months versus repeated instruments: distinguish legitimate separate contracts while rejecting repeated identity even with conflicting metadata.
- Schema/parser disagreement: wire types and variant requirements agree; document cross-row sums, compound uniqueness, and relative expiry as Python-only semantic checks.

---

## File Map

- Create `src/packages/contracts/targets_v2.py`: immutable instrument/target/manifest types, parsing and serialization.
- Modify `src/packages/contracts/__init__.py`: export the v2 types without changing v1 exports.
- Modify `src/apps/execution_runner/runner.py`: shared v1 runtime guard used at the start of `run` and `run_rebalance`.
- Create `schemas/targets.v2.schema.json`: standalone Draft 2020-12 schema; leave `schemas/targets.schema.json` unchanged.
- Create `tests/contracts/test_targets_v2.py`: independent synthetic fixtures and Python validation cases.
- Create `tests/fixtures/targets.v2.valid.json`: one complete synthetic payload shared by contract, schema, and execution-boundary tests; load it with `json.loads` relative to the test directory.
- Create `tests/contracts/test_targets_v2_schema.py`: schema shape and cross-validator checks against the shared JSON fixture.
- Create `tests/execution/test_manifest_version_boundary.py`: execution rejection and zero side-effect tests.
- Modify `pyproject.toml` and `uv.lock`: add and lock the schema validator only in test extras.
- Create `docs/strategy/target-manifest-v2.md`: complete synthetic example and compatibility/validation boundary.

## Task 1: Independent typed v2 contract

**Interfaces:**
- `SecurityInstrumentV2(asset_type: str, symbol: str, market: str, exchange_mic: str, currency: str)` for `equity`/`etf`.
- `FuturesInstrumentV2(asset_type: str, symbol: str, market: str, exchange_mic: str, currency: str, contract_month: str, expiry_date: date, multiplier: Decimal, tick_size: Decimal, roll_rule_id: str, settlement_type: str, margin_model_id: str)` for `future`.
- `TargetV2(instrument: SecurityInstrumentV2 | FuturesInstrumentV2, weight: Decimal, quantity: Decimal | None)`.
- `TargetManifestV2(schema_version: str, strategy_id: str, as_of: datetime, reporting_currency: str, targets: tuple[TargetV2, ...])` with `from_dict(payload: Mapping[str, Any]) -> TargetManifestV2` and `to_dict() -> dict[str, Any]`.
- Use the existing public `TargetValidationError` for all malformed input; do not import private v1 parsing helpers.

- ☑ Write the shared fixture with version `2.0`, strategy ID `synthetic-international`, USD reporting currency, and as-of `2026-10-02T08:00:00Z`: US/USD ETF `ETF_TEST` at `XNYS`, JP/JPY equity `EQUITY_TEST` at `XTKS`, and US/USD future `FUT_TEST` at `XCME`. Future metadata: month `202612`, expiry `2026-12-18`, multiplier `50`, tick `0.25`, cash settlement, roll ID `synthetic-roll.v1`, margin model ID `synthetic-margin.v1`, quantity `2`; target weights `0.30`, `0.20`, `0.10`.
- ☑ Test typed values and JSON round trip; assert decimal precision and exact v2 fields, including absence of root `market`.
- ☑ Test `TargetSet.from_dict(v2_payload)` rejects with TargetValidationError, and the existing v1 fixture still round-trips unchanged.
- ☑ Test missing fields at each nesting level, non-object containers, empty targets, unsupported versions/asset types, unknown root/target/instrument keys, and non-string decimal values.
- ☑ Test nonpositive quantity/multiplier/tick, fractional futures count, invalid month (`202600`, `202613`), invalid calendar date, expiry equal to or before as-of date, naive/non-UTC as-of, lowercase/malformed currency and MIC.
- ☑ Test total weight greater than one, duplicate security identity, duplicate future identity with conflicting multiplier, and acceptance of two distinct future contract months.
- ☑ Run `uv run --locked python -m pytest tests/contracts/test_targets_v2.py -q --basetemp .pytest-tmp` and observe failure before implementation.
- ☑ Implement parsing in `targets_v2.py` using exact property allowlists and strict string/type checks. Require as-of form `YYYY-MM-DDTHH:MM:SS[.1–6 fractional digits](Z|+00:00)` and validate the resulting calendar/time. Validate date/month shapes before calendar parsing; parse only decimal strings with unsigned plain-decimal syntax. Futures counts must have positive integral value. Require nonblank symbols/identifiers and an uppercase market code matching `[A-Z][A-Z0-9_-]*`.
- ☑ Serialize Decimal fields as strings and UTC time as ISO format with `Z`; preserve instrument identity and variant metadata. Reject duplicate keys `(asset_type, market, exchange_mic, symbol[, contract_month])` and validate total weight after individual targets.
- ☑ Export new types; rerun focused tests and existing `tests/contracts/test_targets.py` to green.

## Task 2: Enforce v1 at execution entry points

**Interfaces:**
- An internal runner guard requires `isinstance(value, TargetSet)` and `value.schema_version == "1.0"`, otherwise raises `TargetValidationError("execution requires a v1 TargetSet")`.
- Keep `run` and `run_rebalance` public signatures accepting `TargetSet`; callers must not rely on annotations for runtime protection.

- ☑ Write parameterized tests for both runner methods with dry-run enabled and disabled, using an actual parsed v2 manifest and a submission spy. Assert rejection, zero `submit`/`submit_intents` calls, and no journal file/order event.
- ☑ Add a duck-typed fake exposing `.targets` with valid legacy-style target fields to prove the check occurs before candidate preparation; add a directly constructed `TargetSet` carrying a non-v1 version.
- ☑ Test the existing Nira wire loader rejects a v2 payload without changing loader behavior.
- ☑ Run `uv run --locked python -m pytest tests/execution/test_manifest_version_boundary.py -q --basetemp .pytest-tmp` and observe failure before the guard.
- ☑ Add the shared guard as the first operation in both runner methods, before target inspection or rebalance planning; do not add futures routing.
- ☑ Rerun boundary tests and the existing execution/handoff tests to green.

## Task 3: Publish and verify the v2 JSON Schema

**Interfaces:**
- `schemas/targets.v2.schema.json` is Draft 2020-12 with const version `2.0`, strict root/target/instrument properties, and discriminated security/futures variants.
- `Draft202012Validator(schema, format_checker=FormatChecker(formats=["date", "date-time"]))` validates shared wire fixtures in tests.

- ☑ Add `jsonschema[format-nongpl]>=4.23,<5` to the `test` extra and run `uv lock`, then `uv sync --locked --extra test`. It must not enter runtime dependencies.
- ☑ Write schema tests that first require the new schema file, validate schema correctness, accept the mixed fixture and each security type, and reject missing futures fields, extra fields, numeric decimal values, malformed dates/months/currency/MIC, and zero/fractional future quantity.
- ☑ Run schema tests and observe failure from the missing schema.
- ☑ Create the schema: root targets `minItems: 1`; `oneOf` instrument variants; `additionalProperties: false` throughout. Security quantity is a positive decimal string; future quantity is required and positive integral decimal string (allow trailing zero fractional digits if the numeric value is integral). Match Python wire patterns and require nonblank text.
- ☑ Include a schema description explaining that Python validation also enforces aggregate weights, compound identities, and expiry relative to the manifest date. JSON Schema `format` checking is required for timestamps/calendar dates.
- ☑ Rerun parser and schema tests on the shared syntactic cases; keep semantic-only negative cases in Python tests.

## Task 4: Documentation, local verification, and review

**Files:** `docs/strategy/target-manifest-v2.md`, implementation plan status.

- ☑ Document the complete synthetic payload, type/API usage, decimal preservation, conservative expiry rule, and schema versus Python validation scope. State that explicit v2 parsing does not enable execution.
- ☑ Document that MIC is instrument identity rather than an IBKR routing exchange; later qualification must map it explicitly. Currency syntax and metadata do not establish current permissions or broker margin.
- ☑ Run `uv run --locked ruff check src tests`, `uv run --locked python -m pytest -q --basetemp .pytest-tmp`, `uv run --locked python -m compileall -q src`, and `git diff --check`.
- ☑ Review the entire diff for unexpected v1 changes, installed runtime dependencies, raw provider data, and any v2-to-v1 coercion. Obtain a fresh contract/execution-boundary review and fix consequential findings with regression tests.
- ☑ Commit the verified work, then follow the user's PR → merge main → delete feature branch/worktree workflow. Recheck main after merge; keep unrelated branches and stashes intact.

## Self-review

- Spec coverage: typed fields and round-trip behavior are in Task 1; execution and v1 handoff protection in Task 2; schema requirements and precision in Task 3; public usage and actual metadata limits in Task 4.
- Type consistency: separate immutable instrument variants feed `TargetV2`; only `TargetManifestV2` holds them. Legacy runner methods still require `TargetSet`; no union reader is introduced.
- Review Focus coverage: type/side-effect cases are owned by Task 2; malformed containers, dates, decimals, expiry and compound identity by Task 1; schema agreement and semantic limits by Task 3.
- Runtime checks supplement the approved boundary rather than adding v2 execution. The root's empty-array illustration is explicitly illustrative; real manifests require targets.
- The JSON Schema cannot express cross-row sum/compound identity or relative expiry in standard Draft 2020-12, so the plan tests and documents those as Python-only checks rather than claiming full equivalence.

## Implementation verification

Implemented in the isolated feature worktree. Full suite: 277 passed; Ruff, compileall and diff checks passed. An independent whole-branch reviewer found no Critical, Important or Minor issues. The reviewer independently ran 135 new tests and exercised 624 malformed-type substitutions. PR integration and cleanup are recorded in GitHub and the session after this commit. No v2 broker execution was added.

Integration completed through [PR #21](https://github.com/runchengxie/2026-quant-competition/pull/21). Main passed 277 tests, Ruff and compileall. The feature branch and worktree were removed.

</details>

<details>
<summary>2026-10-20 · Standalone Accounting</summary>

[2026-10-20-standalone-accounting.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-20-standalone-accounting.md)

# Standalone Accounting Implementation Plan

**Goal:** Remove framework dependencies from optional competition experiments.

**Architecture:** Preserve the existing CLI adapters and vendor only their
required accounting dependency closure into a competition-owned namespace.

**Tech stack:** Python 3.12, pandas, NumPy, PyArrow, exchange-calendars, pytest, uv.

**Spec:** ../specs/2026-10-20-standalone-accounting-design.md

## Global constraints

Keep all environments, baseline artifacts and test outputs under the configured
external competition data root. Preserve historical artifacts and existing user
work. Retain the upstream Apache-2.0 license separately from MIT adapters.

## Review focus

- No eager imports of framework packages through package initializers.
- Both HK/US comparison and five-market next-open paths remain runnable.
- New engine identity cannot falsely attest to historical provider artifacts.
- Wheel installation includes the accounting closure and license files.
- Bundle tampering, future prices and missing bars still fail closed.

## Tasks

1. Capture baseline optional tests and eight-case accounting outputs. Add and run
   failing isolation tests that block framework imports and inspect wheel metadata.
2. Vendor the pinned accounting closure and relevant ledger tests with provenance;
   switch adapters, dependency declarations and locks to the local implementation.
   Preserve monetary results and explicit historical ancestry.
3. Update root identity checks, schemas where needed, CI and bilingual guides.
   Keep framework profile as a compatibility alias. Ignore rebuildable build/.
4. Run full suites, baseline comparison and installed-wheel isolation checks;
   review the complete branch, resolve findings, create PR, wait for applicable
   checks, merge and verify target/deployment, then clean only this task's resources.

## Progress

- Inspection: root build/ is entirely reproducible; unrelated docs PR #42 retained.
- Implementation follows the migration scope the user approved in conversation.

- RED: original optional suite 55 passed; three new isolation checks failed on actual
  framework metadata/imports. Expanded root lock/import boundary checks also failed.
- GREEN: 173 standalone tests, 562 root tests, five outside-source installed-wheel
  checks passed. Exact parity: eight cases/64 tables and 36 next-open scenarios/288
  tables; all diagnostics equal and cost-sensitivity CSV bytes identical.
- Independent review found no Critical/Important issues. Clarified both languages'
  license boundary and recorded schema-namespace changes in provenance metadata.
- Root build/ removed after rechecking all 86 source hashes and rejecting reparse
  points (312,092 duplicate bytes). Existing docs worktree and PR #42 preserved.
- Equity test invocation initially omitted DATA_ROOT and failed collection; rerun
  with an explicit task-owned external DATA_ROOT, matching the repository CI.

</details>

<details>
<summary>2026-11-06 · Paper Allocation</summary>

[2026-11-06-paper-allocation.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-06-paper-allocation.md)

# Paper Allocation Implementation Plan


**Goal:** Recover allocation logic as a configurable, auditable Paper-only workflow.
**Architecture:** Pure Decimal policy, strict private execution specification, durable account/run guards and journal, optional IBKR port and CLI. Existing runners retain their behavior.
**Tech Stack:** Python 3.12, stdlib, optional ib-insync, pytest/Ruff.
**Spec:** `docs/superpowers/specs/2026-11-06-paper-allocation-design.md`

## Global Constraints

- Only US stock/USD with optional SGD funding; account valuation SGD.
- Default CLI is offline planning. No broker order is authorized by this implementation task.
- Real Paper lifecycle verification is required before merging execution-chain changes.
- Credentials and generated artifacts remain outside source; preserve recovered originals.

## Review Focus

- Numeric and timestamp non-finite/bool/naive values must fail closed (Task 1/2).
- Different run IDs must not bypass unresolved account mutations (Task 2).
- Lost submission responses and partial FX must never trigger stock submission (Task 2/3).
- Broker observations require account/contract/execution identity, not just status (Task 3).
- Changed positions/cash/quotes/STOP during what-if must block submission (Task 2/3).

### Task 1: Pure allocation policy

**Files:** Create `src/packages/execution_policies/paper_allocation.py`, `tests/execution/test_paper_allocation_policy.py`.
**Interfaces:** `AllocationPolicy`, `Quote`, `Snapshot`, `AllocationPlan`, `compute_allocation(policy, snapshot, now)`; Decimal values with explicit currency contract.
- ☐ Write tests for hand-calculated cash funding, variable ticks/weights, existing USD, spreads, freshness, invalid numerics and bounds.
- ☐ Run pytest on the new file: expect missing-module failure.
- ☐ Implement pure validated types and calculation; no broker imports.
- ☐ Run policy tests: expect all pass; commit.

### Task 2: Specification, durable state and orchestration

**Files:** Create `src/apps/execution_runner/paper_spec.py`, `paper_state.py`, `paper_allocation.py`, `tests/execution/test_paper_allocation_workflow.py`.
**Interfaces:** Strict `AllocationSpec.from_dict`, `PaperAllocationRunner(spec, root, broker, clock)`, `run(submit=False)`, `reconcile()`; port snapshot/qualification/what-if/execute/reconcile methods. Limit command wraps existing `OrderIntent`. Reuse EventJournal and project storage aliases.
- ☐ Write workflow tests: offline default, confirmed funding, partial/unknown stop, final rechecks, no retry, account-wide unresolved state, concurrent guards, replay/dedup/reconciliation.
- ☐ Run new tests: expect missing-module failure.
- ☐ Implement strict parsing, guards, event persistence and orchestrator with a narrow injected port.
- ☐ Run workflow and existing execution/adapters/audit tests: expect all pass; commit.

### Task 3: IBKR adapter and CLI

**Files:** Create `src/adapters/ibkr/paper_allocation.py`, `src/competition_tools/run_paper_allocation.py`, `tests/adapters/test_paper_allocation.py`, `tests/competition_tools/test_paper_allocation_cli.py`.
**Interfaces:** `IBKRPaperAllocationBroker` implements Task 2 port with bounded qualification/snapshot/what-if/submit/reconcile; CLI plan/submit/reconcile with explicit spec and private root.
- ☐ Write fake-client tests for exact account/contracts/session/ticks/IOC references, timeouts and read-only reconciliation; CLI offline exit behavior.
- ☐ Run new files: expect missing-module failure.
- ☐ Implement optional adapter and CLI, retaining existing IBKR behavior.
- ☐ Run new and relevant tests: expect all pass; commit.

### Task 4: Operations, provenance and verification

**Files:** Create `docs/operations/paper-allocation.md`, `.zh-CN.md`; link from operations/architecture docs as appropriate.
**Interfaces:** Document schema/example, commands, finite timeouts, status/reconciliation and bounded real Paper verification procedure.
- ☐ Document recovery mapping and current verification limits without private parameters.
- ☐ Run full pytest, Ruff, compileall and workflow boundaries; inspect all failures.
- ☐ Review entire branch independently, fix important findings with reproducing tests.
- ☐ Preserve private recovery hashes/retention records, push and open PR. Leave unmerged pending required real Paper checks if unavailable.

</details>

<details>
<summary>2026-11-08 · ETF retrospective rehearsal</summary>

[2026-11-08-etf-rehearsal.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-etf-rehearsal.md)

# ETF retrospective rehearsal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline.

**Goal:** Produce actual diagnostic calculations from retained price/FX bytes and trace Ranker artifacts without changing execution or evidence gates.
**Architecture:** Extract shared plain interval arithmetic from shadow.py; new etf_rehearsal.py handles strict public-chart normalization/as-of marks and fixed historical cases. Existing diary and standalone accounting gates remain intact.
**Tech Stack:** Python stdlib and locked exchange_calendars daily-data profile.
**Spec:** docs/superpowers/specs/2026-11-08-etf-rehearsal-design.md

## Global Constraints

Real historical bytes are diagnostic, never synthetic fixtures or accepted backtests. No orders, login, paid requests, schedules, model fits or sibling-source imports. No changed standalone real-source gate. All sources/results external, immutable, hash-bound and private; EN/zh-CN docs align.

## Review Focus

- Public FX response can append a current point outside requested range; exclude visibly.
- Adjusted-price units must not receive dividends a second time or be called executable prices.
- Reference includes Japan; as-of/FX gaps must block rather than delete the asset.
- Current holdings and acquired-after-period data are hindsight, not sample-out evidence.
- No fabricated Ranker/availability metadata to unblock live or standalone ledgers.

### Task 1: Shared arithmetic and strict rehearsal

Files: modify competition_review/shadow.py; create competition_review/etf_rehearsal.py; tests/competition_tools/test_etf_rehearsal.py.
Interfaces: interval_arithmetic(current,target,returns,non_stock_return,benchmark_return,cost_bps)->dict; run(manifest_file,snapshot_root,output)->dict.
- ☐ Add failing arithmetic/normalization/as-of/SMA/tamper tests, observe RED.
- ☐ Extract arithmetic preserving existing daily-review behavior; implement strict source parsing, modeled marks and27fixed cases using the helper.
- ☐ Run new/related tests, verify source/output flags and no future or missing-asset substitution.

### Task 2: Actual data/material evidence and closeout

- ☐ Preserve bounded local discovery, legacyFX/source comparison, four public raw receipts and download scripts. Freeze a source manifest; no overwrite/copy of authoritative datasets.
- ☐ Run real historical rehearsal; report all arms/fees and blockers for first prospective cycle. Trace Ranker labels/training/model artifact expectations and bounded filename audit privately.
- ☐ Add bilingual docs/operations/etf-rehearsal.md and links; final full root/static checks and fresh review.
- ☐ Exact-head PR/main/deployment verification under standing integration authorization; retain source/lock/wheel/runtime/results/ledger, clean only task Git assets.

</details>

<details>
<summary>2026-11-09 · Static allocation</summary>

[2026-11-09-static-allocation.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-09-static-allocation.md)

# Static allocation implementation plan

Goal: test fixed diversified sleeves and low-frequency policies with honest timing and accounting.
Architecture: equity-lab standalone CLI consumes external JSON panel/protocol and writes an immutable JSON ledger; reuse portfolio.cash_rebalance. Root and execution remain untouched.
Spec: ../specs/2026-11-09-static-allocation.md

Constraints: stdlib replay, no new dependencies, USD adjusted-unit diagnostic only, no broker or private data in Git.
Review focus: incomplete panels, malformed numbers/dates/weights, next-open lookahead, entry/exit fees and initial losses, overwrite protection.

1. Add tests/test_static_allocation.py first. Verify import fails, then implement backtest/static_allocation.py replay(panel, target, policy, fee_bps, threshold=.05). Check analytical constant-price fees, cash funding, holding drift, monthly timing, previous-close drift timing, anchored drawdown, strict panel validation and boolean rejection.
2. Add module CLI --input --protocol --output: validate full case matrix, record input SHA256, refuse overwrite, retain marks/trades and explicit limitations. Exercise malformed protocol and CLI round-trip.
3. Freeze external protocol before acquisition. Acquire raw USMV/IEF/IAU with receipts, verify exact XNYS sessions and positive prices, materialize aligned panel. Run all27cases, save continuous/annual outcomes and real-account reported bridge interpretation separately. Fail gaps closed; no post-outcome retuning.
4. Update bilingual leaf usage docs. Run leaf locked dev sync, Ruff and full tests; root Ruff and workflow boundaries. Fresh whole-branch review, exact-head CI, merge under standing authorization; retain source/results/validation/runtime and clean only this task worktree/branch.

</details>

<details>
<summary>2026-12-11 · Offline allocation exploration delivery</summary>

[2026-12-11-allocation-prototype.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-12-11-allocation-prototype.md)

# Offline allocation exploration delivery

- ☑ Inspect current policy, IOC translation, what-if, funds and recovery gaps.
- ☑ Build a private throwaway Java/JDBC model, keep broker effects separate from local stages and count every simulated send.
- ☑ Independently review/compile/rerun 34 synthetic scenarios, including four abrupt child JVM deaths and repeated read-only recovery.
- ☑ Document explicit model limitations, current official account/what-if contracts and a production lifecycle proposal.
- ☐ Review report, CI against current main, merge docs-only delivery, verify Pages and retain prototype/evidence. Preserve the independent Python fix until its merge gate is satisfied.

</details>

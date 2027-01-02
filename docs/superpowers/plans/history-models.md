# Crypto and model studies · Implementation history

Compare the planned follow-up tests with the original model assumptions before interpreting results.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-10-29 · Crypto CNN research publication</summary>

[2026-10-29-crypto-cnn-research.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-crypto-cnn-research.md)

# Crypto CNN research publication implementation plan

**Goal:** Publish the explored low-turnover CNN comparison with clear assumptions and bilingual navigation.

**Architecture:** Add one Astro research page, a curated aggregate JSON and controls that progressively enhance a complete static result table. Keep original source data and execution systems separate.

**Tech Stack:** Astro, static JSON, native SVG, JavaScript, Playwright.

## Steps

- ☐ Check source provenance, time splits, fee accounting and public facts.
- ☐ Add a failing browser test for navigation, no-JavaScript readability, and localized limits.
- ☐ Add a curated aggregate of the tested scenarios and a bilingual research page.
- ☐ Check input and disclosure accuracy, desktop/mobile, light/dark, content allowlist and CI.
- ☐ Obtain independent review, merge and verify deployment.

</details>

<details>
<summary>2026-10-29 · Crypto follow-up publication</summary>

[2026-10-29-crypto-followup-evidence.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-crypto-followup-evidence.md)

# Crypto follow-up publication implementation plan

**Goal:** Add the three 2026 comparisons and explain historical identity and sentiment timing limitations without publishing private provider values.

**Architecture:** Extend the existing Astro research page using a versioned projection of the validated aggregate results and bilingual copy. Preserve the 2023–2025 chart and all original evidence.

**Tech Stack:** Astro, localized JSON, Playwright, Python content checks.

## Tasks

- ☐ Add a failing bilingual browser test for 2026 tables and disclosures.
- ☐ Publish only selected aggregate portfolio metrics with time, cost and target-exposure caveats.
- ☐ Explain the archived sentiment snapshot and point-in-time uncertainty; link authoritative event examples.
- ☐ Validate provenance, content policy, build, accessibility and review; merge and check deployment.

</details>

<details>
<summary>2026-10-31 · Low-turnover tree study</summary>

[2026-10-31-low-turnover-tree-study.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-31-low-turnover-tree-study.md)

# Low-turnover tree study implementation plan


**Goal:** Add a reserved, opt-in retrospective tree and momentum comparison that reuses verified parent accounts.

**Architecture:** A stdlib root orchestrator freezes and verifies parent bindings before invoking an independently installed leaf CLI. The leaf preserves the original training slices and accounting and writes a new report version. Immutable owner-scoped initial/horizon claims and attempt ledgers prevent output-directory resets. The root checks new selections, predictions, cash paths and owner ledgers independently.

**Tech Stack:** Python 3.12; existing pandas, NumPy and scikit-learn in the leaf only; root stdlib only.

**Spec:** `docs/superpowers/specs/2026-10-31-low-turnover-tree-study-design.md`

## Global constraints

- No real fits before the migration owner explicitly authorizes them.
- Two horizons, two exposed 40-session windows; validation60 and 80 prior inner calendar sessions.
- Depths 2/3, at most one selected refit per block; at most six attempts and 1,200 seconds per horizon, two threads.
- Exactly 168 verified parent requested accounts reused; at most 96 new requested accounts; no old trial refits.
- Top50, buffers 0/20, fees 0/20/40, delays 0/1; existing raw-price actual-unit accounting.
- Preserve old modules and acceptance rules. New versions only; six scientific gaps remain blocked.

## Review focus

- Missing or altered parent input, plan, prediction or account must fail before fitting.
- Momentum must reject calendar gaps, action boundaries and identity/ticker changes and ignore future observations.
- An interrupted reserved start consumes the run; hidden/default API paths require owner claims, and attempt records precede fit calls.
- Constant predictions and incomplete grids must preserve unavailable/blocked results.
- Tampered saved prediction, plan, account or paired summary must fail root verification.

### Task 1: leaf causal scoring and bounded runner

**Files:** Create `research/equity-lab/src/equity_lab/predictive/tree_study.py`, `tree_study_cli.py`, `tree_study_guard.py` and `research/equity-lab/tests/test_tree_study.py`.

**Interfaces:** `momentum_scores(base, sessions)` returns causal scores; `run_tree_study(raw, schedule, output, binding)` writes new-only artifacts; CLI consumes the frozen protocol and reservation.

- ☑ Write failing momentum, attempt-budget, selection and full blocked workflow tests.
- ☑ Observe failures, implement the fixed workflow with durable state and strict input/export equality checks.
- ☑ Run leaf suite and Ruff in a separate temporary environment.

### Task 2: root protocol, reservation and independent consumer

**Files:** Create `src/competition_tools/evaluation/tree_study.py`, `tree_study_validation.py`, `tests/competition_tools/test_tree_study.py`, `schemas/research/low-turnover-tree.v1.schema.json`.

**Interfaces:** `prepare(...)` verifies complete parent run and holding exports, freezes hashes/source/locks/output and reserves once; `run(...)` preflights then launches the leaf process; `verify(...)` validates new output and pairs matching accounts.

- ☑ Write failing parent-binding, reservation-restart, changed-source and tampered-output tests.
- ☑ Observe failures, implement stdlib-only verification and bounded subprocess supervision.
- ☑ Run root suite, import boundary checks, schema and Ruff checks.

### Task 3: documentation and handoff

**Files:** Create bilingual `docs/research/low-turnover-tree-study.md` and `.zh-CN.md`.

- ☑ Document exact prepare/run/verify commands, immutable retained parent records, unavailable uncertainty and blocked scientific claims.
- ☑ Review diff; record synthetic verification and prepare the tested implementation commit without pushing, merging or real fits.

## Execution decisions

Native execution was explicitly assigned by the coordinating agent; the design and implementation are approved. Independent whole-branch review follows implementation. Uncertainty remains unavailable (`uncertainty_tooling_not_validated`); paired summaries are cellwise net-return differences and equal-cohort daily RankIC differences with valid-pair counts, never concatenated NAV or confidence intervals.

## Verified implementation record

- Full root suite with existing locked `test` and `daily-data` extras: **1356 passed**, 94 dependency deprecation warnings, 315.03 s.
- Full leaf suite with existing locked `predictive` extra and dev group: **301 passed**, 20 dependency deprecation warnings, 276.70 s.
- Full synthetic integration is included in the leaf suite: 168 saved parent accounts, 96 new accounts, 12 bounded starts, 432 return pairs and 24 RankIC pairs. It independently rejects altered parent/prediction/plan/cash/report/summary evidence, missing validation starts and hidden-worker output rebinding. A synthetic recorded legacy-to-canonical move preserves protocol bytes and passes saved-output verification.
- Root and leaf Ruff passed. Import-direction verification checked 339 source files with zero violations. The root workflow's minimal-environment stdlib tests also passed before installing optional test dependencies.
- Independent review findings were fixed with regression tests: missing ticker parity, durable validation-start proof, strict model metadata, owner-scoped hidden-worker claims, default real-estimator API claims and known-field path relocation. No storage code or old scientific modules changed.
- A final audit-only correction makes failed aggregate counts read the authoritative owner ledger even when an output mirror is interrupted. Its RED-to-GREEN regression and all study unit guards passed afterward: **17 passed, 1 integration deselected**; leaf Ruff passed. Scientific behavior did not change, so unrelated full suites were not repeated for this count-source correction.
- The first full root run used an incomplete test environment and had five missing-optional-dependency failures. Installing the existing locked daily-data extra resolved them without product or lock-file changes. The initial mutable-source integration intentionally failed closed; the final integration ran on frozen source.
- No real input was trained, no PR was created, and nothing was pushed or merged by this implementer. Physical data migration is deferred to the coordinating agent; tests wrote only to the explicitly assigned rehearsal namespace. Full logs, JUnit reports, synthetic artifacts and the execution ledger remain private for later canonical retention.

</details>

<details>
<summary>2026-11-06 · LSTM/MoE Integration</summary>

[2026-11-06-lstm-moe-integration.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-06-lstm-moe-integration.md)

# LSTM/MoE Integration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans for native implementation, or superpowers:subagent-driven-development if the user chooses delegation. Steps use checkbox syntax for tracking.

**Goal:** Integrate corrected, reproducible sequence-model research into Global Market Research and migrate the old project entry points.

**Architecture:** Optional equity-lab neural models consume a verified daily snapshot through a new adapter. A timestamp-aware experiment runner owns folds, model selection and immutable artifacts; a separate account replays long/cash decisions. Root execution remains independent. Global Pages hosts the replacement research route before old entry points redirect.

**Tech Stack:** Python 3.12, optional PyTorch/scikit-learn/exchange-calendars, existing pandas/NumPy cash-rebalance primitives, Astro and selectively bundled ECharts.

**Spec:** [Approved design](../specs/2026-11-06-lstm-moe-integration-design.md), [中文](../specs/2026-11-06-lstm-moe-integration-design.zh-CN.md). Design approved by user on 2026-11-06; the execution plan and native implementation were confirmed by the user.

## Global Constraints

- Neural dependencies stay optional in equity-lab; no research imports in root execution.
- Source daily snapshot is read-only; outputs and environments are external under the owner data root.
- Retain `accepted_research=false`, previously exposed history, fixed-current universe and no-dividend limitations.
- Primary target is next-open to following-open, threshold 0.002, long/cash cutoff 0.5; no test-set threshold selection.
- Use 400 fit / 80 validation / 63 test sessions, timestamp purging, one-session additional embargo and a 12-hour modeled readiness allowance.
- Primary pooled panel excludes SPY; windows stay within symbol; fit-only shared scaling; no identity embeddings.
- Five seeds 11/23/37/53/71, batch 32, maximum 50 epochs, patience 5.
- LSTM stage: 600 fits / 6 hours; secondary stages: 240 fits / 6 hours each; oversized schedules fail preflight, interrupted runs remain partial.
- No raw data or real derived time series on Pages without existing owner review and documented rights; synthetic interactive fixtures are default.
- Preserve old results, legacy APIs and unrelated work. Global provider merges and deploys before old site migration.
- Keep English/Chinese reader-facing documents aligned. Use existing global locale catalogs for UI text.

## Review Focus

1. Labels available exactly at a cutoff: strict inequality prevents selection/entry at the same instant.
2. Empty routing batches and all-flat portfolios: skip unused experts and retain finite initial equity/cash.
3. Snapshot changes after initial verification: end-of-run recheck invalidates the run.
4. Ensemble members consume real fit budget: preflight and resumability never disguise incomplete comparisons.
5. Synthetic versus private real data: public projection refuses private time series, migration only links a deployed route.

## Task 1: Daily input adapter and timestamp-aware samples

**Files:** Create `research/equity-lab/src/equity_lab/data/sequence_daily.py`, `research/equity-lab/src/equity_lab/study/sequence/{__init__,samples,protocol}.py`, `research/equity-lab/tests/test_sequence_data.py`, `research/equity-lab/tests/test_sequence_protocol.py`. Update optional extras/lock in `research/equity-lab/pyproject.toml` and `uv.lock`.

**Interfaces:** `load_daily_snapshot(manifest_path, expected_sha256) -> DailySnapshot` contains aligned OHLCV, exchange schedule and input bindings; `build_samples(snapshot, lookback=20) -> SampleSet` contains arrays, feature order and audit rows; `make_folds(samples) -> list[Fold]` returns fit/validation/test indices and cutoff metadata. Keep date-session indices separate from UTC availability timestamps. New helpers do not import root Python.

- ☐ Write tests first: corrupt payload fails; missing/duplicate/non-session dates fail; 15-minute feature availability and 12-hour readiness enforce strict cutoffs; next-open label matches hand arithmetic; no symbol-crossing windows; legacy minute-derived adapter remains unchanged.
- ☐ Run `uv run --locked --extra predictive pytest tests/test_sequence_data.py tests/test_sequence_protocol.py -q` from equity-lab. Expected: new behavior fails before implementation, existing fixture loading works. Install/update optional dependencies only after the missing behavior is observed.
- ☐ Implement manifest/receipt binding, safe path verification and strict daily normalization; derive the exact relative feature list in the spec; generate sample audit rows and frozen rolling folds. Reject insufficient data with a reason.
- ☐ Run focused tests and equity-lab Ruff. Expected: all pass, including exact cutoff equality and final short-fold cases.
- ☐ Commit adapter/protocol and synchronized data documentation; record source and validation revisions in the task ledger.

## Task 2: Correct sequence models and true sparse dispatch

**Files:** Create `research/equity-lab/src/equity_lab/models/{__init__.py,sequence/__init__.py,sequence/lstm.py,sequence/transformer.py,sequence/checkpoint.py}`, `research/equity-lab/tests/test_sequence_models.py`. Add the optional `neural` extra and refresh the leaf lock; add a dedicated neural job to `.github/workflows/research.yml`.

**Interfaces:** `SequenceModel(config)` exposes `forward(windows) -> ModelOutput` with logits, router probabilities, chosen experts and dispatch counts; `build_model(config)` builds LSTM/dense/sparse/Transformer variants. `parameter_matched_width(config) -> int`; `save_checkpoint(model, path, metadata)` and `load_checkpoint(path)` round-trip architecture and weights. Neural imports stay out of default paths.

- ☐ Write tests first for controlled dense mathematical parity, actual processed sample counts, empty expert batches, top-2 forward weighting, nonzero top-1 task gradient, selected expert gradient, nearest parameter match, model reload parity and historical-window-only Transformer output shape.
- ☐ Run neural tests. Expected: missing model behavior fails. Default environment must still collect non-neural tests without importing PyTorch.
- ☐ Implement equal/dense/sparse LSTMs, selected-softmax top-1 and renormalized top-2, separately measured auxiliary loss, configurable shared-router variants and 2-layer width-64/4-head Transformer with 4-expert top-2 FFN option. Dispatch before expert computation in training and inference.
- ☐ Run `uv run --locked --extra neural pytest tests/test_sequence_models.py -q`, then the full leaf suite with neural extra. Expected: all pass; neural CI exercises gradients/dispatch instead of silently skipping them.
- ☐ Commit model code, provenance note and CI. Do not copy unlicensed original source; independently implement mathematical architecture with source attribution.

## Task 3: Long/cash replay and paired measurements

**Files:** Create `research/equity-lab/src/equity_lab/study/sequence/{account,metrics}.py`, `research/equity-lab/tests/test_sequence_account.py`, `research/equity-lab/tests/test_sequence_metrics.py`.

**Interfaces:** `replay_sequence(observations, plans, calendar, fee_bps) -> AccountResult` produces fills, cash/units, marks, net/gross measures and reasons. `paired_report(results, block_length=20, draws=2000, seed=20261106) -> dict` returns paired fold/seed diagnostics. Consume sample timestamps from Task 1; reuse `portfolio.cash_rebalance.rebalance`, not incompatible legacy account shortcuts.

- ☐ Write tests: starting losses give -19% for two -10% periods; initial/terminal costs counted once; cash-only has zero return and undefined Sharpe reason; missing held price fails; independent folds never become one NAV; panel capital remains conserved; bootstrap draws retain all same-date stocks and never cross folds.
- ☐ Run focused tests and observe intended missing-behavior failures.
- ☐ Implement next-open fills and terminal exits with fees 0/5/20/40 bps; split-adjusted synthetic price-unit accounting, equal initial stock sleeves, separate SPY; add AUC/log-loss/Brier/reliability diagnostics and paired bootstrap. Preserve unavailable values and reasons.
- ☐ Run focused and full leaf tests. Expected: hand-computed cash paths reconcile and existing accounts stay unchanged.
- ☐ Commit account/metrics and bilingual accounting limitations.

## Task 4: Frozen experiment scheduler, models and immutable bundles

**Files:** Create `research/equity-lab/src/equity_lab/study/sequence/{config,runner,artifacts,cli}.py`, `research/equity-lab/tests/test_sequence_runner.py`, `research/equity-lab/tests/test_sequence_artifacts.py`, `docs/research/lstm-moe.md`, `docs/research/lstm-moe.zh-CN.md`. Update equity-lab READMEs and root architecture links.

**Interfaces:** CLI `python -m equity_lab.study.sequence.cli plan|run|inspect` accepts explicit manifest/hash and new output path; `freeze_schedule(config, folds) -> Schedule`; `run_study(schedule, snapshot, output) -> RunSummary`; `verify_bundle(path) -> dict`. Run schema `equity_lab.sequence_study.v1` binds exact source/input/config/model versions. No CLI calls brokers or root acceptance promotion.

- ☐ Write tests first for nine actual fits per full learned candidate set, 600-fit preflight cap, time budget/partial results, exclusive output creation, checkpoint/scaler/feature-order reload, post-run source mutation rejection and private output paths excluded from public summaries.
- ☐ Run tests and observe failures before implementing orchestration.
- ☐ Implement cash/holding/momentum/logistic/LSTM64/matched/equal/independent/dense/top-2 suite and separately scheduled top-1/feature/router/Transformer ablations. Store full probabilities, chosen experts, loss components, per-expert representations/probes, audit times, fills, metrics, checkpoints, environment, schedule and checksums. Never refit to repair a poor test result.
- ☐ Run an installed synthetic CLI smoke, inspect and replay the resulting bundle; run full leaf tests. Expected: all artifacts bind and reload; malformed or partial reports cannot look completed.
- ☐ Commit orchestration and bilingual usage/docs. Keep primary versus secondary and exploratory status visible.

## Task 5: Bounded real exploratory validation

**Files:** No raw data or generated outputs in Git. Any fixes belong to the earlier owning module with a reproducing regression test. Update only reusable documentation if needed.

**Interfaces:** Use Task 4 installed CLI and explicit existing owner manifest/hash. External run records bind source commits, schedule, environment, hashes and run status.

- ☐ Verify actual dataset inventory and session alignment again; execute a single-seed/single-fold SPY smoke within 10 minutes. Expected: complete valid bundle or explicit diagnosed failure, never promoted evidence.
- ☐ Freeze exact pooled-panel fit schedule; run primary suite within 600 fits / 6 hours, checking time and recording progress between fits. Expected: completed comparisons or explicit partial status without altering frozen candidates.
- ☐ If primary completed, run separate Transformer and feature/router ablation schedules within their individual 240-fit / 6-hour caps. Expected: completed/partial/pending reported independently.
- ☐ Inspect round-trip checkpoints, zero-trade warnings, paired metrics, router loads, dispatch counts and actual synchronized runtime/memory. Record actual CPU/GPU limitations. Recheck inputs on completion.
- ☐ Keep all real results private until publication review/rights permit a specific projection. Do not change acceptance flags, reserve a new holdout or acquire data.

## Task 6: Global research page and interactive charts

**Files:** Create `site/src/pages/research/lstm-moe.astro` (adapt to actual route conventions), an accessible chart component under `site/src/components/`, versioned synthetic fixture under `site/src/data/`, projection tests under existing site validation tooling; update locale catalogs, navigation, package lock and bilingual research docs.

**Interfaces:** Public schema `sequence_public_summary.v1` admits evidence metadata and explicitly synthetic or individually approved aggregates. Excludes raw OHLCV, private source paths and unapproved real series. Page URL is the final canonical migration destination, validated from built/deployed output.

- ☐ Write projection tests first: reject real private series without approved allowlist; synthetic flag and caveats required; zero-trade state rendered; both languages link valid documentation.
- ☐ Run tests and observe missing projection/page behavior.
- ☐ Implement lazy local ECharts line modules, zoom/hover/toggles, HTML confusion matrices and keyboard/no-JS summaries. Keep historical snapshots unchanged. Add links in global navigation and READMEs.
- ☐ Run actual site install/build/projection checks from workflows, check both languages/narrow layout/keyboard, measure compressed JS plus data versus prior PNG. Expected: valid route, accessible fallback and measured payload, without claiming it must be smaller.
- ☐ Commit, obtain independent branch review, run current-combined checks, merge global PR under standing authorization, verify main and Pages route. Preserve task worktree until all unique edits are merged.

## Task 7: Old repository migration notice and closeout

**Files (moe-lstm repository):** Modify `README.md`, `README.zh-CN.md`, `site/src/pages/index.astro`, its locale copy and only necessary route validation/tests. Add no neural dependencies or new training platform.

**Interfaces:** Consume Task 6 verified canonical global URL. Legacy entry points expose migration reason, historical scope, replacement CLI/docs and manual links, with optional delayed homepage navigation. Deep history URLs remain available.

- ☐ Create isolated migration worktree from current main after inspecting/fetching remotes. Verify configured GitHub CLI account and actual push URL; use known public contributor/noreply identity, not personal metadata.
- ☐ Add migration notice and visible links in both languages; preserve historical result/doc assets. Add canonical metadata and auxiliary homepage redirect with no-JS fallback. Do not archive/delete repository.
- ☐ Run old site's existing build/dist checks and migration-link test. Manually verify old homepage, language choice, no-JS manual link and historical deep link. Expected: all lead/read correctly and no redirect loop.
- ☐ Independently review, open PR against user repository, validate current combined main, merge after required checks, verify old Pages and destination. Query remote state before retrying uncertain writes.
- ☐ Verify both merged revisions/deployments; update private retention records required by global AGENTS. Remove only completed task branches/worktrees after merged commits and no unique unsaved work are confirmed. Fast-forward clean primary checkouts. Report PRs, revisions, tests, actual run states, payload measurements and remaining external evidence limits.

## Self-review and execution handoff

All approved design areas map to Tasks 1–7. Review-focus failures map to Tasks 1, 2–3, 4–5, 4–5 and 6–7 respectively. Exact dependency versions and route-validation command names will be read from current official/package metadata and existing repository workflows at implementation time; no guessed passing checks. An implementation ruling must be recorded if the current code invalidates an interface, without silently changing research semantics.

Recommended execution: native implementation in this session, with independent final reviews before each repository merges. This keeps shared sample/account/artifact contracts in one working context. User may instead select per-task subagent implementation/review.

</details>

<details>
<summary>2026-11-07 · Crypto Evidence</summary>

[2026-11-07-crypto-evidence.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-crypto-evidence.md)

# Crypto Evidence Implementation Plan


**Goal:** Deliver verified intraday crypto inputs, a bounded sentiment screen, prospective receipts, monitoring and richer measured Pages.
**Architecture:** Root stdlib acquisition/receipts and independent crypto offline research exchange immutable versioned files; Pages consumes explicit aggregate projection only.
**Tech Stack:** Python3.12, existing crypto package plus locked optional NumPy/scikit-learn, Astro/TypeScript/ECharts, pytest/Playwright.
**Spec:** docs/superpowers/specs/2026-11-07-crypto-evidence-design.md

## Global Constraints
- Preserve root/leaf isolation and existing snapshots; all runtime data/environments external.
- Exact acquisition112reads/32MiB transfer/64MiB expanded/8MiB ZIP/600sec; exact study24fits capped36/600sec/one thread.
- Only BTC/ETH spot USDT; no private API, broker, Java app, neural fits, shared publication pointer or scheduler activation.
- Historical availability is unknown; proxy results cannot become point-in-time accepted evidence.
- EN default plus zh-CN catalogs/docs; new TS modules strict checked; retain complete no-JS facts.

## Review Focus
- Interrupted request/model work must remain partial with charged/unknown spend; test before real runs.
- Malicious archive/path or extra source files must fail before output mutation; exercise checksum/member/containment.
- Proxy sentiment must never be mistaken for verified timely data; pin public labels and all prospective dates.
- Cash-start drawdown/cost accounting must include first entry, last exit and initialNAV; numerical tests.
- Changed/duplicated/racing observation input must preserve old receipt; exclusive-write and mutation tests.

### Task1: Verified hourly acquisition
**Files:** create datasets/binance_intraday.py, intraday_transport.py, crypto_evidence.py and tests/competition_tools/test_crypto_evidence.py (paths under src/competition_tools).
**Interfaces:** freeze_intraday_plan(output:Path,now:datetime)->dict; acquire_intraday(plan:Path,output:Path,transport)->dict; verify_intraday(path:Path)->dict. Manifest contains files, coverage, source/units, budget ledger and accepted_research=false.
- ☐ Test checksum/unit/close/grid/ZIP attacks and budget/containment/same-plan repeated-run claims with synthetic archives, run RED.
- ☐ Implement strict plan/worker/parser/receipt and4h aggregation; GREEN and commit.
- ☐ Freeze real plan at a clean revision, acquire bounded monthly inputs once, retain complete/partial receipt.

### Task2: Bounded independent sentiment screen
**Files:** create crypto_mm/intraday/{inputs,features,study,cli}.py and corresponding tests; optional predictive extra/lock.
**Interfaces:** run_screen(manifest:Path,sentiment:Path,sentiment_sha256:str,output:Path)->dict; verified summary/scores/models/account artifacts. Four-arm fixed24fit schedule and explicit blocked verified arm.
- ☐ Test causal execution/purging, proxy delays/common dates, one-bar versus24/168h windows, plan-bound fit claims, fit-only scales, budget interrupts and initial/terminal accounting RED.
- ☐ Implement fixed Ridge/prior/trend/holding/cash, metrics and paired block uncertainty; GREEN/commit.
- ☐ Run the complete screen on verified real inputs at clean source; reconstruct scores and seal output.

### Task3: Prospective receipts and local monitor
**Files:** create evaluation/crypto_observation.py, crypto_monitor.py, crypto_watch.py and focused root tests.
**Interfaces:** freeze_observation(output:Path,inputs:dict,now:datetime)->dict; capture_observation(protocol:Path,output:Path,transport,now:datetime)->dict; monitor(paths:list[Path],as_of:datetime)->dict. CLI clocks real UTC, APIs injectable for tests.
- ☐ Test freeze/cutoff/first-seen/warmup, frozen coefficient forecasts committed before entry, separate observed/forecast/scored counts, no premature scoring, stale factor source, revisions, exclusive receipt/containment, corrupt/unknown monitor statuses RED.
- ☐ Implement manual bounded public capture, task-owned48h/cumulative-budget observation loop, and read-only local report; GREEN/commit.
- ☐ Freeze real protocol and capture first receipt; report eligible future count truthfully, retain stable runtime instructions.

### Task4: Measured public evidence
**Files:** create scripts/crypto_public_projection.py, crypto-evidence.v1.json, CryptoEvidence.astro, EN/ZH catalogs, strict TS validator/controller/chart and browser tests; update Pages allowlist/sequence wrapper/current guides.
**Interfaces:** aggregate projection verifies input seals and closed schema, includes sample,24fit trials/fold/cost summaries, availability/observation/monitor status and source revision/hash.
- ☐ Test extra keys/private paths/raw arrays/invalid counts/source hashes and obsolete synthetic-only wording RED.
- ☐ Implement bilingual static tables and lazy chart with existing theme/mobile/noJS patterns; GREEN, publish actual verified aggregates and commit.

### Task5: Review, integration and retention
- ☐ Run root+crypto affected/full tests, locked lint/import boundaries, strict TS/build/Playwright and sealed-source verification.
- ☐ Independent final whole-branch review; fix Important issues with regression tests.
- ☐ Push user's task branch/open PR, validate latest combined main and all current-head checks, merge under standing authorization.
- ☐ Verify merged main and actual live EN/ZH Pages; retain source archives/locks/wheels/results/logs/receipts/private ledger.
- ☐ Remove only completed task branch/worktree, preserve unrelated locked Paper worktree, report facts and remaining evidence gaps.

</details>

<details>
<summary>2026-11-07 · Crypto follow-up</summary>

[2026-11-07-crypto-followup.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-crypto-followup.md)

# Crypto follow-up implementation plan


**Goal:** Audit forward evidence and run a bounded, comparable retrospective LSTM/MoE study with a public research journal.
**Architecture:** Root audits receipt files and exports closed aggregates; independent crypto leaf diagnoses scores and trains optional models. Existing observer and intraday producer remain unchanged.
**Tech Stack:** Python3.12, optional pinned CPU PyTorch2.10.0, NumPy/sklearn, Astro and strict TypeScript.
**Spec:** `docs/superpowers/specs/2026-11-07-crypto-followup-design.md`

## Global Constraints
Existing forward protocol/producer unchanged; outputs external and sealed.39expected fits/45started cap/900sec, fixed3seeds/5epochs, no private provider calls. All historical model comparisons exploratory. Same four-hour common sample scope and one-bar delay. Public aggregate-only snapshot alongside original snapshot.

## Review Focus
- Future or missing observations must never become mature scores.
- Historical definition evidence does not establish publication latency.
- Window histories cannot cross assets or omit the latest complete bar.
- Partial training cannot be exported as completed or retried under a reset plan.
- Fee-selected threshold must depend only on the validation interval, with test timing purged.

### Task 1: Audit and diagnose
Files: root `evaluation/crypto_audit.py`, root tests; leaf `exploration/diagnostics.py`, leaf tests; provider EN/zh-CN evidence docs.
Interfaces: `audit_protocol(protocol:Path,as_of:datetime)->dict` freezes verified receipt prefix and reconstructs scores; `diagnose_scores(study:Path)->dict` returns fixed distribution aggregates. Retain hashes, no new fit.
- ☐ Test invalid time/score/duplicate commitments and fixed-hurdle quantiles; observe failures.
- ☐ Implement audit and score diagnostics with immutable CLI outputs.
- ☐ Verify focused tests, acquire bounded public documentation and write aligned provenance note; commit.

### Task 2: Bounded comparable models
Files: leaf `exploration/models.py`, `study.py`, `cli.py`, tests; optional neural deps/lock and optionalCI.
Interfaces: `freeze_comparison(dataset,study,output,source_revision)` seals config and input hashes; `run_comparison(plan,output)` exclusively claims plan and writes checkpoints/scores/aggregate summaries. No root imports leaf.
- ☐ Test chronological windows, purging, matched parameter count, router learning and validation-only decisions; observe failures.
- ☐ Implement fixed models/config, budget checks and persisted predictions; verify focused tests and commit.
- ☐ Freeze clean source plan, execute once externally with outer timeout, retain completed/partial receipts; never refit original screen.

### Task 3: Publish journal and integrate
Files: root `scripts/crypto_followup_projection.py`, tests; `site/src/data/crypto-followup.v1.json`, bilingualcatalogs/component, crypto topic integration and browser tests; aligned research guide.
Interfaces: closed `crypto.followup_public.v1` aggregate projection with source seals, no individual forecasts or local paths.
- ☐ Test projection scope/private fields and bilingual/noJS rendering; observe failures.
- ☐ Implement closed export and journal; link documentation; run full applicable checks.
- ☐ Independent whole-branch review, fixes RED/GREEN, exact-headCI, merge, deployed live verification, private retention and task cleanup.

</details>

<details>
<summary>2026-11-07 · Sequence Target Study</summary>

[2026-11-07-sequence-target-study.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-sequence-target-study.md)

# Sequence Target Study Implementation Plan


**Goal:** Compare classification and return regression under frozen controls; inventory evidence and freeze blocked forward preparation; evaluate explicit MoE continuation conditions.

**Architecture:** Independent leaf fit/target-run/analysis modules consume existing SampleSet/Fold/account and model APIs. Root readiness consumes versioned audit/calendar files without leaf imports. Immutable private bundles bind all sources and status.

**Tech Stack:** Existing locked Python3.12, numpy/pandas/sklearn1.7.2/torch2.10/exchange-calendars4.13.2; stdlib root.

**Spec:** docs/superpowers/specs/2026-11-07-sequence-target-study-design.md

## Global Constraints

- Fixed snapshot/relative10/lookback20/sevenfolds; objectives classification and regression.
- Neural matched/equal/sparse, seeds11/23/37; linear once per fold/objective;140fits<=180,6hr,30epochs,batch128,patience5.
- Fit-only target/feature scaling; validation-only selection; source/inputs verified before seal; partial never complete.
- No broker/acquisition/acceptance, no new shared pointers; output/environment external.
- Existing public APIs and probability-only browser unchanged; preserve unrelated worktree.

## Review Focus

- Constant/single-class targets and constant cross-sectional ranks remain explicit, finite and reproducible.
- Modifying future test labels/prices cannot change fit normalization or chosen validation threshold.
- Linear seed duplication cannot invent market observations or overrun fit accounting.
- Interruptions, late budget expiration, missing files or resealed inputs cannot produce completed/pass status.
- Calendar preparation and candidate records never become registered/accepted holdouts by self-attestation.

### Task1: Objective fit and saved-score contract
- ☐ Write failing tests for fit-only normalization, raw/probability score reconstruction and constant-target cases.
- ☐ Create `models/sequence/objectives.py` for objective loss/target encoding and `study/sequence/target_fit.py` for neural/linear checkpoint artifacts using existing model definitions.
- ☐ Run tests and record deterministic classification/regression reconstruction.
- ☐ Commit.

### Task2: Bounded target runner and continuation evaluator
- ☐ Write failing synthetic integration tests for both targets, clock identity, finite budget, partial seals and explicit gate outcomes.
- ☐ Create `study/sequence/target_study.py`, `target_analysis.py`, `target_cli.py`; implement fixed/validation/exposure/control accounts and proper losses/IC, paired uncertainty,7-fold rule checks.
- ☐ Include modeled forward calendar export as separate CLI preparation action.
- ☐ Verify no reconstruction changes legacy account/model behavior; commit.

### Task3: Evidence/readiness packet and guides
- ☐ Write failing root tests for candidate evidence, malformed/late calendar, exact bindings and no self-promotion.
- ☐ Create `competition_tools/evaluation/sequence_readiness.py` using owner auditor/requirements and file-only input; bind frozen configuration and future calendar.
- ☐ Add EN/ZH `docs/research/sequence-target-study*.md` with commands and limitations; link existing sequence docs; CI neural test glob includes new sequence tests.
- ☐ Run root/leaf/full affected suites, boundaries, Ruff/build/public scan; commit exact source.

### Task4: Actual exploration and delivery
- ☐ Archive source, create external task environment and frozen plan before fitting.
- ☐ Run140fit screen with checkpointed status and budget; reverify snapshot; analyze actual results and preparation evidence.
- ☐ Independently review; fix substantive issues and rerun required affected evidence.
- ☐ Push/open PR with authorized aggregates and truthful status; all checks against current main; integrate and verify main/Pages.
- ☐ Retain inputs/results/runtimes and cleanup only this task's branch/worktree; report actual gate outcomes and blockers.

### Task5: User-directed research page and grain inventory
- ☐ Inspect provider-owned retained metadata only; record grain/coverage/availability gaps separately from service capabilities.
- ☐ Create strict aggregate-only `site/src/data/sequence-research.v1.json` from completed authorized summaries and code-derived architecture; reject raw/private series in `site/src/lib/sequence-research.mjs` tests before implementation.
- ☐ Add locale catalogs and a `SequenceEvidence.astro` component with architecture exploration, stage records, real aggregate plots/tables and visible caveats; retain separately labeled synthetic demo.
- ☐ Add bilingual mobile/theme/keyboard/no-JS/browser tests, update Pages allowlist, build and full site validation.
- ☐ Complete final review/integration/retention as Task4; no crypto fits or acquisition implied by grain discussion.

</details>

<details>
<summary>2026-11-09 · Multi-asset crypto research plan</summary>

[2026-11-09-multiasset-crypto.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-09-multiasset-crypto.md)

# Multi-asset crypto research plan

Goal: run a bounded offline diagnostic using existing accounting and retain reproducible private evidence.
Architecture: external task scripts validate public inputs and invoke the independently installed equity-lab static allocation CLI. No root-to-leaf source imports or broker calls.
Tech stack: Python, existing equity-lab wheel, exchange_calendars, public chart history.

- ☑ Inspect source, worktrees, dataset contracts and account/competition boundaries.
- ☑ Freeze universe, periods, allocation formulas, scenarios and acquisition budgets before new data.
- ☑ Acquire bounded public inputs, preserve raw bytes and validate exact common sessions.
- ☑ Run all available frozen cases and independently verify accounting and estimation clocks.
- ☑ Write private interpretation and retention records. Synchronize English and Chinese public reproduction docs.
- ☐ Validate relevant tests, review documentation against code, open PR, verify required checks and merge under standing authorization.

</details>

<details>
<summary>2026-11-16 · Nodit Statistics</summary>

[2026-11-16-nodit-statistics.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-16-nodit-statistics.md)

# Nodit Statistics Implementation Plan


**Goal:** Collect and verify two Nodit Ethereum daily statistics with conservative local budgets.

**Architecture:** A narrow transport handles credentials and fixed-host bounded requests. A collector freezes a plan, records attempted spend and creates private raw/normalized evidence; its CLI also verifies retained bundles offline.

**Tech Stack:** Python 3.12 stdlib, pytest, Ruff; no new dependencies.

**Spec:** `docs/superpowers/specs/2026-11-16-nodit-statistics-design.md`

## Global Constraints

- Ethereum mainnet daily active accounts and transaction counts only; inclusive window <=100 completed UTC days with 00:30 publication delay.
- Maximum/default four attempts, 600 estimated CU, 1 MiB per response and a cooperative 120-second time budget; no retries or automatic collection. Blocking DNS/TLS/header/chunk operations can overrun; stop when control returns. This is not a hard process deadline.
- Private external credentials and evidence, no key/error-body disclosure, no broker or research promotion.
- User delegates implementation choices and asks to proceed with the existing competition grant despite unknown quota; execute inline without further approval requests.

## Review Focus

- Redirects or JSON-escaped key echoes must never disclose the key.
- Partial writes, failed calls and unknown spend must remain explicit, without automatic resume.
- Incomplete/duplicate/out-of-window data must not publish normalized success.
- Paths inside source trees, symlink ancestors and permissive credentials must fail before requests.
- Re-running a command must not overwrite data; budget counters are local to each invocation.

### Task 1: Safe transport and private evidence collector

**Files:** Create `src/competition_tools/datasets/nodit_transport.py`, `src/competition_tools/datasets/nodit.py`, `tests/competition_tools/datasets/test_nodit.py`.

**Interfaces:** `NoditTransport(credential_file).fetch(metric, start, end, *, timeout, max_bytes) -> bytes`; `collect(start, end, output, *, transport, max_requests=4, max_cu=600, max_seconds=120, now=None) -> dict`; `verify(output) -> dict`.

- ☐ Write tests for valid two-series CSV and offline verification, charged failed calls, budget rejection before I/O, bad dates/counts, tamper detection, existing output, insecure credential/path, fixed-header requests and secret/error handling.
- ☐ Run `python -m pytest -q tests/competition_tools/datasets/test_nodit.py`; confirm missing implementation failures.
- ☐ Implement fixed HTTPS transport, bounded collector and strict verifier; avoid generic provider abstractions.
- ☐ Run focused tests and root suite with Ruff and workflow-boundary check; expect all checks pass.
- ☐ Commit implementation and tests using the user's public noreply identity.

### Task 2: CLI delivery, documentation and bounded live acceptance

**Files:** CLI in `nodit.py`; create `docs/operations/nodit.md` and `nodit.zh-CN.md`; update the provider guides and `.env.example`.

**Interfaces:** `python -m competition_tools.datasets.nodit collect --credential-file ... --start ... --end ... --output ...`; `... verify --output ...`. JSON summaries and stable errors only.

- ☐ Test CLI failure/success exit behavior, then implement CLI and bilingual docs covering limits, unknown grant quota and UTC availability.
- ☐ Run full root verification and independent whole-branch review; fix important findings.
- ☐ Acquire the latest 90 eligible UTC days with two requests, verify the bundle offline and retain task inventory outside Git.
- ☐ Commit, push to the verified user repository, create PR, wait for current-head required checks, merge under standing authorization, verify main and clean only this task's branch/worktree.

</details>

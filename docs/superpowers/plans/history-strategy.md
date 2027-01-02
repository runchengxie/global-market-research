# Strategy selection and robustness · Implementation history

Follow the candidate review through volatility tests and the baseline decision. Check the evidence behind any proposed transition.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-10-31 · Daily Research Evidence Gaps</summary>

[2026-10-31-daily-research-evidence-gaps.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-31-daily-research-evidence-gaps.md)

# Daily Research Evidence Gaps Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans to implement this plan task-by-task with TDD and a fresh whole-branch review.

**Goal:** Reproducibly verify existing IBKR daily snapshots and report six unverified research requirements.

**Architecture:** A stdlib API and CLI reuse daily manifest verification. A closed report schema and exclusive external output keep diagnostic completion separate from research acceptance.

**Tech Stack:** Python 3.12, pytest, JSON Schema (tests only).

**Spec:** [Approved design](../specs/2026-10-31-daily-research-evidence-gaps-design.md).

## Global Constraints

- Support existing IBKR daily v2 US/HK manifests only; do not read connection configuration.
- Always report blocked research status; no acquisition, broker, owner-trust or strategy changes.
- Preserve old contracts and APIs; no new production dependency.
- Require explicit expected manifest hash and new external output; never overwrite inputs or reports.

## Review Focus

- Unrecorded or mutated payload must fail before output publication.
- Duplicate/nonfinite JSON and unsupported producer metadata must fail without private-path disclosure.
- Concurrent output creation must preserve the winning file.
- Manifest or receipt mutation during verification must fail.
- Caller-supplied trust flags must not permit promotion.

## Task 1: API, CLI and closed contract

Files: create `src/competition_tools/datasets/research_evidence.py`, `schemas/research/daily-research-evidence-gap.v1.schema.json`, and `tests/competition_tools/datasets/test_research_evidence.py`.

- ☑ Write a synthetic complete daily snapshot fixture and tests for exact schema fields, six blockers, US/HK, hash bindings and CLI success.
- ☑ Run focused pytest; require failure because the module is absent.
- ☑ Implement `audit_daily_research_evidence(manifest_path: Path, expected_sha256: str) -> dict`, `main(argv=None) -> int`, strict loading, producer validation and exclusive publication.
- ☑ Add integrity, malformed JSON/spec, race/mutation, symlink/unsafe destination, no-overwrite and assertion-upgrade tests; observe failures before any required fixes.
- ☑ Run focused tests, existing dataset/acceptance/readiness regression tests, Ruff and import boundaries; commit implementation.

## Task 2: Reader guidance and retained verification

Files: update bilingual `docs/research/datasets*`, `docs/research/research-acceptance*`, and `docs/quant-series-inspiration-audit*`.

- ☑ Document command, exit semantics, six required evidence classes and limited producer scope in both languages.
- ☐ Generate private reports for the two retained real manifests, without replay or network acquisition; record source revision and checks in private retention inventory.
- ☐ Run full root pytest and required CI. Obtain independent whole-branch review and address findings.
- ☐ Verify current target result, merge reviewed PR under standing authorization, verify merged main and Pages, remove only task branch/worktree, retain evidence.

## Execution ledger

- Approved by user to implement on 2026-10-31. Implementation proceeds serially because all tasks share the report contract.
- Existing production research environment lacks pytest. Use a separate task test environment; never modify that runtime.
- Focused command suite: 38 passed. Dataset/acceptance/readiness regression: 212 passed before the final metadata strengthening; required CI will validate the final combined result.
- Review found malformed matching metadata could pass the reused verifier. A failing test reproduced this; the new command now validates metadata types, zoned timestamps and receipt agreement. Existing APIs remain unchanged. Independent re-review found no blocker.
- Ruling: test data uses the configured external data root because home-directory temporary paths are rejected by existing source-tree protections. Do not relax those protections.

</details>

<details>
<summary>2026-10-31 · Research next stage</summary>

[2026-10-31-research-next-stage.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-31-research-next-stage.md)

# Research next stage implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development for independent deliverables, or executing-plans within each assigned worktree. Steps use checkbox syntax.

**Goal:** Advance all requested research work while preserving evidence gates and at most24 new forest fit starts.

**Architecture:** Root stdlib governance/independent consumers; pure leaf evaluation; separately reserved forest runner; reviewed bilingual public status. External engine remains optional.

**Tech Stack:** Existing Python3.12/NumPy/pandas/scikit-learn1.7.2/Astro/Playwright. No default new dependencies.

**Spec:** `docs/superpowers/specs/2026-10-31-research-next-stage-design.md`

## Global constraints

- Canonical data root only; all raw inputs/results/private evidence remain outside Git.
- No accepted research, owner certification, truly unexposed claims, broker access or scheduling inferred from engineering checks.
- Preserve consumed protocols, original reports and all reviewed public snapshots.
- RF+ExtraTrees two settings each, total24 starts/max12 per horizon; no additional models/seeds/retries.
- Independent worktrees and nonoverlapping files. Root coordinates source freezes, integration and review.

## Review focus

- Empty/malformed/self-certified evidence remains blocked; ten-stock evidence never substitutes for broad universe.
- Future registration is an immutable blocked INTENT; data availability, model budget and owner governance remain explicit.
- Missing/tied predictions, gap calendars, overlapping labels, too-short statistics and unavailable hypotheses remain visible.
- Output/source/code changes or hidden workers cannot reset new or historical fit budgets.
- Synthetic engine tests are not real L1 fills, fractional-share parity or proof of market rules.

### A: governance, current-model inventory and public progress

- ☑ Failing tests for six-blocker worklist, intent immutability/future boundary, cost/Paper evidence gates and closed public statuses.
- ☑ Implement root stdlib templates/validation/intent registration using distinct modules; preserve existing acceptance gates.
- ☑ Generate private worklist/intake/blocked intent; bilingual accurate model/parameter/rebalance documentation.
- ☑ Implement reviewed public research progress entry with current/blocked/planned separation and mobile/no-JS checks.
- ☐ Review, test, commit and hand off PR integration.

### B: factor diagnostics and uncertainty on saved outputs

- ☐ Failing pure-evaluation tests for future-label-safe quintiles, score decay, HAC arithmetic, deterministic blocks and complete-family Holm.
- ☐ Implement leaf pure statistics/diagnostics and root independent saved-result consumer with closed versioned private outputs.
- ☐ Synthetic producer/consumer/tampering tests and numerical reference checks, with no fits.
- ☐ Review/freeze source, bind complete parent evidence and diagnostic family, run the NEW private post-hoc analysis once, independently verify results; preserve old uncertainty/report bytes.
- ☐ Record limitations/actual outputs and integrate reviewed code via PR.

### C: new reserved forest family

- ☐ Failing tests for causal transformations, RF/ET grids, once-only owner claims/hidden-worker and24-fit cap, reused-parent binding and saved-output tampering.
- ☐ Implement independent new profile/runner/consumer, preserving old guards and APIs; no real fit yet.
- ☐ Synthetic full workflow and independent review, merge/check combined source, freeze private protocol.
- ☐ Execute at most24 new starts once, retain blocked/partial outputs, independent verification and matched comparisons.
- ☐ Review a separate public aggregate/presentation if publishing; never edit older result snapshots.

### Engine checkpoint

- ☐ Keep clone clean and pin provider SHA; assess supported contracts against GMR semantics and actual toolchain availability.
- ☐ Record optional synthetic conformance route and explicit gaps; validate real binary only once a supported toolchain/binary is available.

## Authority

The user requested all preceding recommendations and selected the24-fit forest budget. Routine designs here are coordinator choices within that scope; no repeated generic implementation approval is required. Rust installation and any broker operations remain separate actions. Statistical outputs are retrospective diagnostics, not authorization to upgrade old research or reset its budget.

</details>

<details>
<summary>2026-11-07 · Research diagnostics</summary>

[2026-11-07-research-diagnostics.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-research-diagnostics.md)

# Research diagnostics implementation plan

> **For agentic workers:** Use superpowers:executing-plans for native continuous implementation and independent final review. User has opted out of repeated design/execution confirmations.

**Goal:** Explain flat predictions, add causal fair controls, deliver a private offline browser and evidence/protocol/maintenance reports.
**Architecture:** equity-lab reuses frozen runs; root tools own governance and informational code inventory; no broker or public real-data path.
**Tech stack:** existing Python3.12/pandas/NumPy/optional PyTorch, stdlib root tools, static HTML/JS, pinned cloc2.10.
**Spec:** ../specs/2026-11-07-research-diagnostics-design.md and Chinese companion.

## Global constraints and review focus

Keep sealed parents immutable; validate input/parent hashes before and after. No threshold/exposure/risk target reads test labels. Weights [0,1], same complete cohort/calendar/fees. Real results private; future protocol remains draft/blocked. Preserve binary accounting behavior and unrelated Paper work. Check out-of-range allocations, missing prices/cohort, zero validation variance, one-class labels, no-JS/script injection, mutated parents, explicit interruption and optional dependency profiles.

## Task 1: Fractional controls and score diagnostics

Files: sequence/account.py, new sequence/controls.py and tests/test_sequence_controls.py.
Interfaces: replay_allocations(rows,fee_bps) with allocation column; replay_sequence stays binary. score_diagnostics(y,p) and control_allocations(snapshot,validation,test) use only known rows.
- ☐ Write failing tests for binary parity, fractional fees/cash, invalid weights, validation-only controls and no future close influence.
- ☐ Run focused tests, implement minimal behavior, rerun green and existing account suite.
- ☐ Commit and record exact verification in ledger.

## Task 2: Frozen-run diagnostic CLI

Files: sequence/diagnostics.py, extend sequence/cli.py; tests/test_sequence_diagnostics.py.
Interfaces: diagnose_run(snapshot,parent,output,seconds=1800). Rebuild fit/validation/test probabilities for primitives/linear/ensembles/neural, verify saved test scores, then output score distributions, router summaries, five fixed threshold candidates and six controls at four costs for the four predeclared model families.
- ☐ Test synthetic installed bundle, original immutability, test-label mutation not affecting selected threshold/allocations, missing checkpoint and interrupted status.
- ☐ Implement exclusive diagnostic artifact with references and actual availability cutoffs; no retraining.
- ☐ Verify parent and snapshot at completion, full leaf tests; commit.

## Task 3: Offline result browser

Files: sequence/viewer.py and packaged templates/catalogs; leaf browser tests, site/tests/sequence-local.spec.mjs and narrow Pages allowlist addition.
Interface: write_viewer(summary,path) validates diagnostic projection and emits fully offline HTML with EN/ZH catalogs, filters, tables, equity/exposure chart and provenance.
- ☐ Test escaping, malformed records and installed wheel assets, then implement template/generator.
- ☐ Browser checks: both languages, filters, selected curve, mobile bounds, blocked network and no-JS tables. Real report stays outside source.
- ☐ Update bilingual diagnostic docs and existing research links; commit.

## Task 4: Evidence crosswalk and future protocol draft

Files: root evaluation/sequence_governance.py; tests/competition_tools/test_sequence_governance.py; bilingual docs.
Interfaces: build_protocol(evidence,start,end,now) and CLI consume existing evidence-gap report; outputs retain draft/blocked flags, future range, candidate/cost/feature/label/stopping definitions and required independent records.
- ☐ Test past/inverted dates, caller attempted promotion, unsupported evidence schema and exclusive output.
- ☐ Implement stdlib-only consumer; invoke existing owner evidence CLI on retained snapshot read-only, create private draft/crosswalk.
- ☐ Root boundary/tests; commit. No scheduling, reservation, acquisition or acceptance edits.

## Task 5: cloc and module maintenance

Files: root code_size.py, source_inventory.py, workflow-boundary rule/tests, .github/workflows/code-size.yml and pytest duration flags.
Interfaces: Git-tracked file inventory -> pinned cloc by-file JSON -> grouped report; AST import/entrypoint and duplicate-byte inventory -> informational JSON.
- ☐ Test tracked-only grouping, exclusions, tests/data separation, duplicate and CLI classifications, forbidden model edges.
- ☐ Implement scripts without vendoring cloc. CI verifies official2.10 SHA256, writes artifacts/job summary; existing pytest jobs print slowest15.
- ☐ Run actual counts and read-only inventory on task tree; maintain no line-count gate. Commit.

## Task 6: Real exploration and delivery

- ☐ Complete full root/leaf tests, Ruff, static boundary, installed smoke, browser suite and applicable Pages checks.
- ☐ Run diagnostic replay on sealed350-config parent within30minutes; record completed/partial/invalid and actual findings; generate private browser and governance draft.
- ☐ Independent whole-branch review, fix actionable issues with regressions.
- ☐ Verify destination/identity, push PR, validate latest target combined result, integrate under standing authorization after all checks; verify main/Pages.
- ☐ Retain results and source/validation records; remove only this task's remote/local branch and worktree. Report missing external evidence and pending future validation explicitly.

</details>

<details>
<summary>2026-11-08 · Concrete candidate cycle</summary>

[2026-11-08-candidate-cycle.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-candidate-cycle.md)

# Concrete candidate cycle Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline.

**Goal:** Replace empty-only planning with specific research candidates, a bounded material review and a dated first observation cycle.
**Architecture:** One small proposal module/CLI composes existing verified snapshot, calendar and immutable-output helpers. Bilingual docs explain candidate choices; actual material search stays private.
**Tech Stack:** Python stdlib, existing daily-data exchange_calendars.
**Spec:** docs/superpowers/specs/2026-11-08-candidate-cycle-design.md

## Global Constraints

Research hypotheses only, no approved account parameters/orders/schedules/provider changes. No external messages or private source copied to Git. Preserve future observations as missing. Source paths/identities/research outputs stay external. English and zh-CN align.

## Review Focus

- No historical session or expired review cutoff can become a prospective cycle.
- Missing trend history must remain blocked, never cash by default.
- Reference weights are normalized research controls, not literal multi-currency account performance.
- A local Ranker implementation is distinct from declaration/checkpoint/score binding.
- Calendar details do not establish contest or broker-session eligibility.

### Task 1: Concrete proposal and dated calendar

Files: create src/competition_tools/competition_review/research_cycle.py and tests/competition_tools/test_research_cycle.py.
Interface: propose(snapshot_root, output, core_conid, first_session, material_deadline, now=None) -> dict.
- ☐ Write failing tests for exact arm parameters, future calendar/holiday handling, expired dates/cutoff, invalid core, tamper and immutable output.
- ☐ Implement snapshot-bound research arms and schedule, no returns/targets; observe GREEN.
- ☐ Add bilingual docs/operations/research-candidates.md and .zh-CN.md, link prospective-strategy guides.

### Task 2: Bounded material/data review and delivery

- ☐ Preserve read-only tracked-source inventory of six related repos with revisions, byte hashes, scope/exclusions and classified Ranker/PIT hits; no claims of global absence or team acknowledgement.
- ☐ Generate real proposal with explicit core, first session2026-11-09 and proposed material cutoff2026-11-13T10:00Z; retain missing signal/history/binding evidence.
- ☐ Final full root/static validation and fresh whole-branch review; PR/exact checks, integrate under standing authorization, verify main/Pages, retain independent runtime/source/logs/ledgers and clean only task Git assets.

</details>

<details>
<summary>2026-11-08 · File-backed strategy case</summary>

[2026-11-08-strategy-case.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-strategy-case.md)

# File-backed strategy case Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline. Steps use checkbox syntax.

**Goal:** Verify actual declaration, model-lineage and marked-position inputs before comparing a supplied allocation offline.
**Architecture:** New strategy_case module composes existing declaration receipt, seal utilities and pure daily reviewer. New strategy_cli handles immutable private output only.
**Tech Stack:** Python stdlib and existing root test environment.
**Spec:** docs/superpowers/specs/2026-11-08-strategy-case-design.md

## Global Constraints

No network, credentials, orders, production changes or research imports. Missing policy/model/PIT evidence stays missing. English and zh-CN docs/reports align. Retain external artifacts.

## Review Focus

- Tampered or future files cannot become confirmed evidence.
- Current holdings must derive from verified conid Summary rows, never supplied arbitrary weights.
- Missing sources block comparisons without creating a pretend trained model.
- Scores, universe, target and parent records must agree.
- Cost and shock scenarios must not be described as forecasts or backtests.

### Task 1: Verified case and comparison

Files: create src/competition_tools/competition_review/strategy_case.py and tests/competition_tools/test_strategy_case.py.
Interfaces: build_case(case_file, decision_time) -> dict; compare_weights(current, target, cost_bps) -> dict.
- ☐ Add synthetic fixtures and failing tests for complete arithmetic, missing roles, tamper, policy timing, source parents, snapshot identity and invalid payloads.
- ☐ Run pytest test_strategy_case.py and observe failures.
- ☐ Implement file verification, role payload validation, current conid weights, daily-review composition and explicitly hypothetical comparisons.
- ☐ Run affected suites and lint, then commit.

### Task 2: CLI, operation guide and private investigation

Files: create strategy_cli.py; extend docs/operations/competition-review.md and .zh-CN.md; extend same tests.
Interfaces: run(case_file, output, decision_time) -> dict; CLI --case --output --as-of.
- ☐ Add failing sealed-output, immutable-output and no-output-on-invalid-input tests.
- ☐ Implement new private case report plus bilingual explanation and provenance, no target handoff.
- ☐ Inventory existing relevant declaration/model evidence; preserve scoped findings privately, create a case with only established references, run offline and retain blocked status if appropriate.
- ☐ Full root validation, independent whole-branch review, exact-head PR checks and standing authorized integration/Pages verification; retain source/lock/wheel/log/ledger, clean only this task's Git assets.

</details>

<details>
<summary>2026-11-08 · Simple-strategy evidence exploration</summary>

[2026-11-08-strategy-exploration.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-strategy-exploration.md)

# Simple-strategy evidence exploration implementation plan

> Execute inline using superpowers:executing-plans; one fresh whole-branch reviewer.

**Goal:** Complete inspectable daily baseline diagnostics and private account/strategy evidence without changing trading policy.
**Architecture:** Pure etf_paths helper; optional daily_paths on existing etf_rehearsal; immutable private reports use existing seals and data roots.
**Tech stack:** Existing locked root daily-data Python profile; no new dependencies.
**Spec:** ../specs/2026-11-08-strategy-exploration-design.md

## Global constraints

Preserve v1 default, real-ledger and actual-strategy gates. No orders, broker/network collection, scheduler, platform editing or implicit approval. Missing inputs fail rather than fill. All research remains retrospective/non-executable and private account outputs remain outside Git.

## Review focus

Initial fee drawdown must include wealth1; paths use constant units not daily fixed weights; cash accrues by elapsed calendar time; all missing intermediate marks fail; v2 zero-cash endpoints reconcile with existing interval formula.

### Task1: Daily-path arithmetic and integration

- ☐ Add failing tests for initial loss/cost, constant units, cash elapsed time, invalid marks/order, insufficient funding; add opt-in integration checks to existing nonflat fixture.
- ☐ Add etf_paths.path_metrics(reference,weights,marks,cost_bps,cash_rate) with exact asset identity, positive marks, aware increasing clocks, nonnegative unlevered weights/fees/cash; return every marked NAV, anchored drawdown, final return, max drawdown and initial turnover.
- ☐ Extend etf_rehearsal.run(...,daily_paths=False) and CLI --daily-paths. Opt-in exact21points, same endpoints, three cash cases; no default behavior change.
- ☐ Verify RED/GREEN; document bilingual meaning and reproduction.

### Task2: Evidence run and delivery

- ☐ Recompute sealed Flex diagnostics, write private daily table and official-input gap list; no eligibility certificate.
- ☐ Run all historical cases from retained source bytes, preserve costs/cash/drawdown and limitations; prepare initial future checkpoint instructions without invented record.
- ☐ Write bilingual private strategy brief with actual placeholder state, candidate rules, missing approvals and stop conditions.
- ☐ Full tests/static, fresh review, exact-head CI; standing-authorized merge and deployment verification; retention and task-only cleanup.

</details>

<details>
<summary>2026-11-08 · Placeholder decision brief and research observations</summary>

[2026-11-08-transition-brief.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-transition-brief.md)

# Placeholder decision brief and research observations Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans inline.

**Goal:** Record the true placeholder context and enable prospective model-free ETF diagnostics without weakening actual-strategy gates.
**Architecture:** One candidate_observation.py offline CLI reuses verified proposal calendar, strict chart parser and immutable output helpers. Context and one-page account brief stay private; public bilingual docs explain only the generic workflow/rule distinctions.
**Tech Stack:** Python stdlib and existing locked daily-data profile.
**Spec:** docs/superpowers/specs/2026-11-08-transition-brief-design.md

## Global Constraints

No strategy effectiveness claim, order, actual allocation approval, broker/login, provider query, message, platform edit or schedule. No Ranker fabrication or declared-model gate changes. Context attribution is received-now, not historical proof. Public rules distinguish cumulative days/candidacy; eligibility remains unverified. Preserve all original artifacts.

## Review Focus

- New user explanation cannot silently rewrite historical evidence or declaration.
- Research-only observation must not weaken actual-policy/model gating.
- Future, missed or stale price receipts cannot produce a prospective signal.
- Null/invalid evidence must not become zero exposure or a hold instruction.
- Frozen calendar/proposal and outputs remain hash-bound and immutable.

### Task 1: Research-only prospective recorder

Files: create competition_review/candidate_observation.py; tests/competition_tools/test_candidate_observation.py.
Interface: record(proposal_root,output,session_date,price_file=None,now=None)->dict; CLI --proposal --session-date --price-file(optional) --output, no --as-of.
- ☐ Write failing status/causal/source/proposal/immutability tests; observe RED.
- ☐ Implement strict schedule and receipt checks; reuse existing parser and SMA; observe GREEN and existing diary regression checks.
- ☐ Add bilingual docs/operations/candidate-observations.md and links to prospective-strategy.

### Task 2: Actual brief and rule/source evidence

- ☐ Capture user explanation privately with timestamp and attribution, retain original mistaken belief alongside verified official correction.
- ☐ Verify existing declaration/Flex/proposal/preflight seals; contextualize recovered code without asserting execution/actor origin; write one-page bilingual decision brief with concrete priorities and unknown actual risk budget.
- ☐ Generate current not-due research record, no fabricated future signal.
- ☐ Full root/static/fresh review, exact-head checks and standing authorized integration/Pages; retain private inputs/results/source/runtime/ledger and clean only this task Git assets.

</details>

<details>
<summary>2026-11-08 · Volatility-control diagnostic</summary>

[2026-11-08-volatility-control.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-volatility-control.md)

# Volatility-control diagnostic implementation plan

> Execute inline with superpowers:executing-plans and one fresh whole-branch review.

**Goal:** Test fixed versus volatility-based sizing with exposure-matched controls and explicit retrospective limits.
**Architecture:** volatility_math.py owns narrow pure sizing/fee/proxy-book/matching arithmetic; volatility_study.py owns sealed protocol/data validation and private reports, reusing existing chart inputs. No leaf imports or actual accounting gate changes.
**Tech:** Existing locked Python root daily-data profile, stdlib math/statistics, no new dependency.
**Spec:** ../specs/2026-11-08-volatility-control-design.md

## Global constraints

Protocol/settings/results external, no actual account policy or order. Same USD source and zero cash across arms; all costs including entry/exit. Causal previous closes only, exact calendar/no filling. Hindsight matched arm must be labeled nontradable. All cases retained, no parameter optimization.

## Review focus

Lookahead in return window; insufficient/zero vol; first-fee and first-loss drawdown; fee-funded target identity with no borrowing; drift/hold units and buffers; exposure-matching residual; altered/missing source and protocol/overlapping periods.

### Task1: Pure math and proxy path

- ☐ RED tests for trailing-only targets/future perturbation, zero/invalid vol, target cap, self-financing buy/sell, initial/exit fees, hold units/month cadence/buffer, matching residual and invalid clocks/prices/weights.
- ☐ Implement target_from_closes(prices,lookback,target,cap,annualization), rebalance(stock,cash,weight,bps), simulate(points,bps,*,fixed_weight=None,buffer=0), match_fixed(points,bps,mean_exposure). Inputs are typed validated numeric points with opening at and causal signal_at; no I/O.
- ☐ GREEN tests with independent hand-calculated funding/path cases.

### Task2: Sealed protocol/data runner and actual experiment

- ☐ Freeze private protocol before evaluating outcomes.
- ☐ RED adapter tests for invalid protocol dates/weights/hash/future freeze and exact coverage; synthesize source/calendar data to verify all arms and no missing marks.
- ☐ Implement offline CLI --manifest --protocol --output; calendar-adjusted source points, calibration-only control, three fee scenarios and separate buffer arm; preserve all paths/metrics and warnings in sealed bilingual report.
- ☐ Generate real retained-data experiment, interpret exposure-controlled results without adoption claims, keep failures and limitations. Add generic bilingual operations docs.
- ☐ Full/static tests, fresh review, exact-head CI, standing-authorized merge/deployment verification, retained installed wheel/runtime and task-only cleanup.

</details>

<details>
<summary>2026-11-08 · Volatility robustness</summary>

[2026-11-08-volatility-robustness.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-08-volatility-robustness.md)

# Volatility robustness implementation plan

> Execute inline using superpowers:executing-plans; fresh whole-branch review before integration.

**Goal:** Decide whether unchanged volatility sizing merits further research using complete fixed historical episodes and transparent independent-source limits.
**Architecture:** Reuse existing volatility_study engine; add a small offline sealed robustness aggregator with explicit stopping arithmetic. Public acquisition/read-only issuer extraction is retained as private provenance, without a credentialed provider integration.
**Tech:** Existing locked root daily-data Python, stdlib; no new runtime dependency unless a demonstrated source-format capability requires it.
**Spec:** ../specs/2026-11-08-volatility-robustness-design.md

## Global constraints

Unchanged original strategy math/parameters; private intent before acquiring outcomes; no threshold tuning, hidden year exclusion, NAV/price substitution or independence overclaim. No broker, scheduler, credentials, account/policy/future-cycle changes. Raw/source results external and immutable.

## Review focus

Missing/duplicate planned year-fee results; source/core-parameter mismatch; hindsight-control label/exposure residual; tolerance direction for negative drawdown; integer ceiling for majority; partial/previously seen years; unavailable source semantics versus actual empirical failure.

### Task1: Freeze and acquire

- ☐ Seal private pre-acquisition intent with original protocol hash, episode list and stop conditions.
- ☐ Bounded credential-free public chart/issuer downloads; preserve receipts/errors and distinguish source kinds. Read issuer workbook without modifying it. Check overlap/calendar/price/distributions only where semantics match.

### Task2: Reusable stopping report

- ☐ RED tests for missing/duplicate year/fees, tolerance direction, partial/seen exclusions, ceil majority, parameter/source/tamper mismatch, missing independent-source evidence and immutable output.
- ☐ Implement offline robustness report over sealed per-episode study directories; verify intended date/core/source bindings and every fee/arm; produce per-episode comparisons and stopping decision, separate independent-source stage.
- ☐ GREEN tests and original study regression checks; bilingual generic operations docs.

### Task3: Execute and deliver

- ☐ Source-bind derived per-year protocols after acquisition while preserving frozen intent; run all fixed episodes without picking winners; aggregate and interpret complete results/gaps.
- ☐ Full/static tests, fresh review, exact-head CI, standing-authorized integration/deployment checks, retained runtime/reproduction/source receipts and task-only Git cleanup.

</details>

<details>
<summary>2026-11-09 · Baseline decision implementation</summary>

[2026-11-09-baseline-decision.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-09-baseline-decision.md)

# Baseline decision implementation

Spec: [common-ledger design](../specs/2026-11-09-baseline-decision-design.md).

1. Add synthetic regression tests for lagged signals, buy-and-hold drift, entry/exit fees, initial-wealth drawdown, unavailable model rows and denominator completeness. Run them before implementation.
2. Implement a sealed offline study adapter under competition_review using existing source parsing, external paths and cash accounting. Preserve source/freeze chronology and annual/partial episode identities. No optimization or provider calls.
3. Seal a private protocol bound to retained source bytes before outcomes. Run once into a fresh task namespace. Recompute every buy-and-hold trajectory with an independent closed-form reference. Preserve all cases and failures.
4. Produce bilingual private results and a decision brief separating baseline arithmetic, Ranker/model evidence, prior retired volatility configuration, financing and participation unknowns. Keep public docs methodological and exclude private metrics/paths.
5. Validate root tests/lint/boundaries, obtain independent review, merge with required CI and verify deployment if triggered. Retain inputs/results/validation under the task inventory, then clean this task only.

</details>

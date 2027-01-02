# Repository and storage · Implementation history

Trace the site layout and storage migrations here. Review current retention rules before applying any historical cleanup steps.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-09-02 · 2026 Competition Document Architecture</summary>

[2026-09-02-document-architecture.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-02-document-architecture.md)

# 2026 Competition Document Architecture Implementation Plan

> Historical plan. The PDF-preservation steps below were superseded on 2026-09-30: English Markdown guides replaced the public release attachments, which were removed at the user's direction.


**Goal:** Reorganize the competition documentation, convert the two operational PDFs to Markdown, and remove duplicated analysis content.

**Architecture:** Preserve source PDFs in `docs/sources`, place operational conversions in `docs/operations`, and separate competition interpretation from strategy design under `docs/competition` and `docs/strategy`.

**Tech Stack:** Markdown, PowerShell file operations, available PDF text extraction tooling.

**Spec:** `docs/superpowers/specs/2026-09-02-document-architecture-design.md`

## Global Constraints

- Preserve all original PDFs.
- Do not change rules or substantive strategy conclusions.
- Use stable English filenames for moved and converted files.
- Verify file existence, Markdown readability, and README links after edits.

---

### Task 1: Create the documentation layout

**Files:**
- Create: `docs/competition/`, `docs/strategy/`, `docs/operations/`, `docs/sources/`
- Move: existing rules and analysis files into their target locations

- ☐ Move `rules.md` and `rules.pdf` to `docs/competition/rules.md` and `docs/sources/rules.pdf`.
- ☐ Move `competition-analysis.md` to `docs/competition/competition-analysis.md`.
- ☐ Move `2026-competition-strategy-analysis.md` to `docs/strategy/strategy-analysis.md`.
- ☐ Move the two Chinese PDFs to their stable English names under `docs/sources/`.

### Task 2: Convert operational PDFs

**Files:**
- Create: `docs/operations/ibkr-simulated-account-guide.md`
- Create: `docs/operations/team-token-guide.md`

- ☐ Extract text from each source PDF with page boundaries retained.
- ☐ Convert recognizable title, heading, list, table, URL, and code-like content to Markdown.
- ☐ Add source filename and conversion note at the top of each Markdown file.
- ☐ Mark any image-only or layout-dependent content explicitly instead of inventing text.

### Task 3: Remove analysis duplication

**Files:**
- Modify: `docs/competition/competition-analysis.md`
- Modify: `docs/strategy/strategy-analysis.md`

- ☐ Keep competition rules, account, schedule, scoring, awards, and confirmation checklist in the competition document.
- ☐ Keep strategy positioning, alpha, portfolio construction, validation, metrics, and deck guidance in the strategy document.
- ☐ Replace repeated strategy descriptions with a short cross-reference.
- ☐ Replace repeated competition background with a short cross-reference.

### Task 4: Update the project entry point

**Files:**
- Modify: `README.md`
- Create: `docs/competition/schedule-and-checklist.md`
- Create: `docs/strategy/strategy-deck-outline.md`

- ☐ Update the tree, file descriptions, and reading order.
- ☐ Extract the actionable confirmation checklist into its own document while retaining a link from the competition analysis.
- ☐ Extract the deck page outline into its own document while retaining a link from the strategy analysis.

### Task 5: Verify the reorganization

- ☐ List all files recursively and confirm the target tree.
- ☐ Search for old filenames and broken relative links.
- ☐ Confirm all Markdown files begin with readable Markdown and contain no replacement-character corruption.
- ☐ Confirm source PDFs still exist and have non-zero size.

</details>

<details>
<summary>2026-09-30 · Public Repository, CI, and Pages</summary>

[2026-09-30-public-repository-ci-pages.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-30-public-repository-ci-pages.md)

# Public Repository, CI, and Pages Implementation Plan


**Goal:** Prepare the current competition repository for public access with reliable GitHub CI and a sanitized GitHub Pages project site.

**Architecture:** Keep Python validation in GitHub Actions, build Pages from a dedicated static `site/` directory, and publish from `main` only. Perform a full history and release asset audit before switching repository visibility; use current official competition dates as the maintained source of truth. Translate all reader-facing documentation into English, and remove all original PDF release assets. Strategy research and provider API probes are a separate follow-up plan after this public-repository workstream.

**Tech Stack:** Python 3.12, uv, pytest, Ruff, GitHub Actions, GitHub Pages artifact deployment, static HTML/CSS.

**Spec:** `docs/superpowers/specs/2026-09-30-competition-publication-and-strategy-validation-design.md`

## Global Constraints

- Preserve the Python requirement `>=3.12,<3.13`.
- Do not place Provider C, Index One, IBKR, or account credentials in Git, workflow logs, Pages, or artifacts.
- GitHub Actions uses mocks and local fixtures only; it must not connect to IB Gateway or external provider APIs.
- Repository code and Pages are public only after the history, release asset, and site content audit passes.
- Pages contains project context and sanitized results only; no positions, live performance, exact model parameters, raw provider data, credentials, or account details.
- Keep research code outside this execution repository; it crosses the boundary through versioned `targets.json` and `lineage.json` artifacts.
- Keep Paper defaults `environment=paper` and `dry_run=true`.
- Follow the repository's worktree-first, PR-first workflow and leave publication as the final release action.

## Review Focus

- Historical Git blobs and release assets may retain removed PDFs or credentials; the audit must inspect Git history and releases, not just the current tree.
- Pull requests from forks must not receive privileged secrets or write permissions; CI has no external credential dependency.
- Existing date references may disagree with the current official 2026-09-23 rule set; update maintained guidance and label old analysis as historical.
- Pages may accidentally include tracked artifacts that contain model details or account identifiers; build only from an explicit `site/` allowlist.
- GitHub Pages availability depends on repository visibility and account plan; verify the Pages deployment after the public switch.

---

### Task 1: Reconcile competition dates and public-facing references

**Files:**
- Modify: `README.md`
- Modify: `docs/competition/rules.md`
- Modify: `docs/competition/competition-analysis.md`
- Modify: `docs/competition/schedule-and-checklist.md`
- Modify: `docs/competition/competition-analysis.md`
- Modify: `docs/strategy/strategy-analysis.md`
- Modify: `docs/operations/competition-mvp-status.md`
- Modify: `config/competition-2026-hk.json`

**Interfaces:**
- Consumes: official rules version dated 2026-09-23 at `https://fundconnecthk.com/quant-league/legal/competition-rules/`.
- Produces: a public-source-only competition rules summary; consistent local dates (registration deadline 2026-10-23 23:59 HKT; competition 2026-10-26 00:00 through 2027-01-27 06:00 HKT); historical labels for older analysis; and current strategy-candidate status.

- ☑ **Step 1: Create a rule reconciliation table** listing every stale date, claim, and local file against the official public rule page. Preserve dated historical conclusions with an explicit historical label.
- ☑ **Step 2: Update the maintained rule summary and dependent schedule/configuration documents**; do not change strategy or execution behavior in this task.
- ☑ **Step 3: Search for remaining stale dates and unsupported current-date claims.**

Run: `rg -n '2026-09-28|2026-12-29|2026\.09\.28|2026\.12\.29|September 28|December 29|September 18|September 14|September 25|September 27' README.md docs config`

Expected: remaining matches are either source-history notes explicitly marked historical or none.

- ☑ **Step 4: Review the Markdown diff.** The translated documents will be committed together after the remaining publication checks.

### Task 2: Audit the public repository history, release assets, and pages inputs

**Files:**
- Create: `docs/operations/publication-audit-2026-09-30.md`
- Inspect: all reachable Git blobs, GitHub release assets, current tracked files, `.env.example`, and proposed `site/` files.

**Interfaces:**
- Consumes: repository history and release `reference-pdfs-2026-09`.
- Produces: a reviewable inventory of inspected sources, findings by path and commit/release, and an explicit disposition for each finding. Never copy credential values into the audit log.

- ☑ **Step 1: Inventory reachable commits, tracked files, release tags, and release asset names.** Record coverage counts and locations without printing secrets.
- ☑ **Step 2: Run a full-history secret-pattern scan** and classify PDF release assets for removal. `.env.local` remains private local input even though it is ignored.
- ☑ **Step 3: Classify findings** and record the authorization and removal disposition.
- ☑ **Step 4: Record findings and dispositions** in `docs/operations/publication-audit-2026-09-30.md`; exclude account IDs, private personal details, token values, and raw market data.
- ☑ **Step 5: Obtain a clean audit disposition before making repository visibility public.** No history rewrite is currently indicated by the scan; final CI/review remains a release gate.

### Task 3: Add deterministic CI code checks

**Files:**
- Modify: `pyproject.toml`
- Modify: `uv.lock`
- Create: `.github/workflows/ci.yml`

**Interfaces:**
- Consumes: existing unit suite under `tests/`, project Python bounds, and uv lockfile.
- Produces: pull-request and `main`-push checks for dependency integrity, lint, tests, compile validation, and full-history secret scanning; no external API credentials are required.

- ☑ **Step 1: Add Ruff to the project's test/development dependency group** and configure only rules that pass on the current codebase without broad unrelated cleanup.
- ☑ **Step 2: Lock the dependency change** with `uv lock` and commit the lockfile with `pyproject.toml`.
- ☑ **Step 3: Create a pull-request and main-push workflow** pinned to Python 3.12 and using `uv sync --locked --extra test --extra ibkr`; the IBKR adapter suite imports the optional broker package.
- ☑ **Step 4: Add workflow steps** for `ruff check`, targeted `ruff format --check`, `pytest`, `python -m compileall -q adapters apps packages strategies`, and a full-history secret scan. Use read-only workflow permissions and no repository secrets.
- ☑ **Step 5: Validate locally** with the same lint, targeted format, test, and compile commands. Ruff, pytest, compileall, and the Pages content check pass locally.
- ☑ **Step 6: Commit** with `ci: add locked Python quality checks` (`4ea34d0`).

### Task 4: Create an explicit-allowlist static project site

**Files:**
- Create: `site/index.html`
- Create: `site/styles.css`
- Create: `scripts/check_pages_content.py`
- Create: `docs/operations/pages-content-policy.md`

**Interfaces:**
- Consumes: manually reviewed public facts and approved sanitized results only.
- Produces: static Pages content built exclusively from `site/`, with no automatic copying of `docs/`, `artifacts/`, `runs/`, or release PDFs.

- ☑ **Step 1: Write a Pages content policy** enumerating allowed sections and prohibited content from the spec.
- ☑ **Step 2: Create a responsive static project page** with project purpose, high-level strategy/execution architecture, current official competition dates, source links, and repository link.
- ☑ **Step 3: Add only verified, sanitized historical/Paper results**; since no run passed review, the site states that results are not yet available for publication.
- ☑ **Step 4: Add a recursive content check** that fails on secret-like patterns, account/order identifiers, symlinks, nested paths, and files outside the allowlist.
- ☑ **Step 5: Review and commit** with `docs: add sanitized competition project site` (`151fbd4`); the recursive checker was tightened after review.

### Task 5: Configure Pages build and deployment

**Files:**
- Create: `.github/workflows/pages.yml`

**Interfaces:**
- Consumes: `site/` and the Task 4 content check.
- Produces: Pages artifact on main and deployment with least-privilege `pages: write` and `id-token: write` permissions; pull requests build/check but do not deploy.

- ☑ **Step 1: Add a Pages build job** that runs the content check and uploads only `site/` as the artifact.
- ☑ **Step 2: Add a main-only deployment job** using the official Pages actions, least-privilege job permissions, and a named environment. Deployment waits until the repository is public.
- ☑ **Step 3: Run the content check locally; confirm the artifact source is only `site/`.**
- ☑ **Step 4: Commit** with `ci: deploy sanitized site to GitHub Pages` (`4fd0447`); the deployment ref gate was tightened after review.

### Task 6: Review release gates and publish

**Files:**
- Modify: `.github/workflows/ci.yml`
- Modify: `.github/workflows/pages.yml`
- Modify: `docs/operations/publication-audit-2026-09-30.md`

**Interfaces:**
- Consumes: clean publication audit, passing CI, and reviewed Pages artifact.
- Produces: public repository and deployed Pages site, then verified links and settings in the audit record.

- ☐ **Step 1: Confirm** audit disposition is clean, remote CI is green, the Pages artifact contains only `site/`, and no secrets appear in Actions logs or artifacts.
- ☐ **Step 2: Push the feature branch and open a PR**; request review and wait for all required Actions checks.
- ☐ **Step 3: Merge the reviewed PR** following repository policy.
- ☐ **Step 4: Change repository visibility to public and enable Pages** only after the previous gates pass.
- ☐ **Step 5: Verify** public repository access, Pages URL/HTTPS, latest Pages deployment, workflow permissions, branch protection or ruleset, and visible release assets.
- ☐ **Step 6: Record the resulting public URLs and settings** without adding private operational values; commit the final publication record.

### Follow-up workstream: External indicators + Index One + IB Gateway strategy validation

Create a separate implementation plan after mapping the research workspace and validating account entitlements. The execution repository's current supported target schema is limited to `JP` and `US`; the candidate must first confirm that US ETF targets map correctly through market normalization and IBKR contract qualification. The follow-up plan must specify provider response models, point-in-time cutoff semantics, frozen target manifest, Index One weight reconciliation, three-way baseline comparison, and supervised Paper order lifecycle. Do not place provider API keys in the GitHub CI workflows or Pages site.

</details>

<details>
<summary>2026-09-30 · Python src Layout and Astro Pages</summary>

[2026-09-30-src-layout-astro-site.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-09-30-src-layout-astro-site.md)

# Python src Layout and Astro Pages Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` to implement this plan task-by-task in the current session. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Move maintained Python sources into a root `src/` tree and publish a bilingual static Astro website through GitHub Pages.

**Architecture:** Preserve existing Python import namespaces under `src/`, package CLI utilities as `competition_tools`, and keep tests/docs/configuration at the repository root. Build the website from `site/src/` using Astro static output with English at `/` and Simplified Chinese at `/zh-CN/`; deploy only `site/dist/` after source and generated-output checks.

**Tech Stack:** Python 3.12, setuptools, pytest, Ruff, uv, Node.js (Astro-supported LTS), Astro static output, GitHub Actions Pages artifact/deploy actions.

**Spec:** `docs/superpowers/specs/2026-09-30-source-layout-and-astro-site-design.md`

## Global Constraints

- Python requires `>=3.12,<3.13`.
- Preserve import names such as `packages.contracts` and `adapters.ibkr`.
- Paper remains the default; this work does not add provider access or order behavior.
- English is primary and complete; Simplified Chinese is secondary at `/zh-CN/`.
- Static site source stays in `site/`; only generated `site/dist/` is deployable.
- No external credentials are available to CI; do not add secrets or provider calls.
- Keep test code under `tests/`, documentation under `docs/`, and deployment configuration under `.github/`.
- Do not copy `quant-platform` code or add a local-path dependency.

## Review Focus

- **Python import shadowing:** Verify imports resolve after changing the working directory outside the checkout; own this in Task 1.
- **CLI path assumptions:** Verify moved tools still find repository-relative schemas/configuration and preserve CLI help; own this in Task 1.
- **Pages base path:** Verify locale links and asset URLs include `/2026-quant-competition/`; own this in Task 2.
- **Generated disclosure scan:** Verify both locales and all generated files are scanned and forbidden content fails the build; own this in Task 3.
- **Static route behavior:** Verify `/` and `/zh-CN/` each resolve to the intended locale and locale switching preserves page identity; own this in Task 2.

---

### Task 1: Move Python sources into the root src layout

**Files:**
- Move: all tracked Python packages from `adapters/`, `apps/`, `packages/`, and `strategies/` to the matching `src/` paths.
- Move: `scripts/*.py` to `src/competition_tools/` and add `src/competition_tools/__init__.py`.
- Modify: `pyproject.toml`, `.github/workflows/ci.yml`, `.github/workflows/pages.yml`.
- Modify: `README.md`, `AGENTS.md`, `docs/operations/paper-preflight.md`, and any current operational docs containing executable old paths.
- Test: add `tests/test_source_layout.py` for installed importability and repository-relative resources.

**Interfaces:**
- Consumes: existing packages and CLI flags without changing their public import names or behavior.
- Produces: installable Python packages under `src/`; CLI modules `competition_tools.check_pages_content`, `competition_tools.run_global_etf_rotation`, `competition_tools.run_hk_baseline_backtest`, and `competition_tools.run_paper_preflight`.

- ☑ **Step 1: Add source-layout regression tests**

Add tests asserting that `packages.contracts`, `adapters.ibkr`, `apps.execution_runner`, `strategies.global_etf_rotation`, and `competition_tools` are importable from an editable install. Add a subprocess check that changes its working directory to a temporary directory before importing. Add a resource-path assertion for the Pages checker so it locates the repository's `site/` directory independent of current working directory.

- ☑ **Step 2: Run the new tests and confirm the expected failure**

Run: `uv run --extra test pytest tests/test_source_layout.py -q`
Expected: fail because the packages still live outside `src/` and `competition_tools` does not exist.

- ☑ **Step 3: Move packages and CLI tools**

Use `git mv` to preserve relative package contents under `src/{adapters,apps,packages,strategies}`. Move each Python file in `scripts/` into `src/competition_tools/`, create its `__init__.py`, and leave no maintained `.py` module in the old top-level paths.

- ☑ **Step 4: Configure packaging, tests, and workflows**

Set pytest `pythonpath = ["src"]`; set setuptools discovery `where = ["src"]` and include the four existing namespaces plus `competition_tools*`. Update Ruff format paths and compile paths. Update Pages workflow invocation to `uv run python -m competition_tools.check_pages_content`. Keep Python CI dependency installation locked and package-aware.

- ☑ **Step 5: Update active documentation and developer commands**

Change the repository tree in `README.md`, package locations in `AGENTS.md`, and current Paper preflight commands to `uv run python -m competition_tools.run_paper_preflight`. Search active docs for `python scripts/` and remove all obsolete executable references. Historical implementation plans may retain their original paths as records.

- ☑ **Step 6: Run source-layout tests and full Python checks**

Run: `uv run --extra test pytest tests/test_source_layout.py -q`
Expected: PASS, including the outside-checkout subprocess import.

Run formatting only on files covered by the existing repository gate, plus the new source-layout test; the repository's other Python files were not previously format-checked:

```powershell
uv run --extra test ruff format --check src/adapters/ibkr/events.py src/competition_tools/check_pages_content.py tests/test_source_layout.py tests/competition_tools/test_check_pages_content.py
```

Run the test suite with the `ibkr` optional dependency enabled and a workspace-local pytest temp root:

```powershell
uv run --extra test --extra ibkr pytest -q --basetemp=.pytest-tmp-task1-final
```

Run: `uv run --extra test ruff check .` and `uv run python -m compileall -q src`.
Expected: all checks pass. Also run `uv run python -m competition_tools.run_paper_preflight --help` and each moved research CLI with `--help` to verify module invocation without loading input datasets.

- ☑ **Step 7: Commit the Python layout migration**

```bash
git add -A
git commit -m "refactor: move Python packages into src layout"
```

### Task 2: Build the English and Simplified Chinese Astro site

**Files:**
- Create: `site/package.json`, `site/package-lock.json`, `site/astro.config.mjs`, `site/tsconfig.json` if required by the selected Astro release.
- Create: `site/src/layouts/SiteLayout.astro`, `site/src/pages/index.astro`, `site/src/pages/zh-CN/index.astro`, and `site/src/styles/global.css`.
- Move or replace: current `site/index.html` and `site/styles.css` with equivalent Astro components and styles.
- Ignore: `site/node_modules/`, `site/.astro/`, and `site/dist/` in `.gitignore`.
- Test: validate built routes, locale links, and base-prefixed assets in `tests/competition_tools/test_check_pages_content.py` after Astro builds.

**Interfaces:**
- Consumes: no runtime API; static copy and approved public links from the existing page.
- Produces: `site/dist/index.html` (English), `site/dist/zh-CN/index.html` (Simplified Chinese), static CSS/assets, and locale links between equivalent routes.

- ☑ **Step 1: Add Astro output checks to the Pages checker**

The Pages checker tests assert English `lang="en"`, Simplified Chinese `lang="zh-CN"`, matching language-switch destinations, and asset URLs prefixed by `/2026-quant-competition/`. The Pages workflow applies the same checks to actual Astro output after building.

- ☑ **Step 2: Run output-check tests to confirm they fail before implementation**

Run: `uv run --extra test pytest tests/competition_tools/test_check_pages_content.py -q`
Expected: fail because the route metadata, locale-switch, and repository-base checks were not implemented yet.

- ☑ **Step 3: Add pinned Astro project and localized pages**

Create the site-local npm project and lockfile. Configure Astro with `site: "https://runchengxie.github.io"`, `base: "/2026-quant-competition"`, static output, locales `en` and `zh-CN`, default locale `en`, and no prefix for the default locale. Implement a shared layout and equivalent English/Simplified Chinese page content with a visible locale switcher. Keep the current rule link, strategy-candidate status, and no-results-yet notice. Do not include live performance or private strategy details.

- ☑ **Step 4: Build and pass route/output tests**

Run: `npm --prefix site ci; npm --prefix site run build`
Expected: Astro emits both locale routes into `site/dist/`.

Run: `uv run --extra test pytest tests/competition_tools/test_check_pages_content.py -q`
Expected: PASS for locale metadata, route links, and repository base-prefixed assets.

- ☑ **Step 5: Review generated content and responsive page**

Inspect `site/dist/index.html` and `site/dist/zh-CN/index.html`; run a local static server from `site/dist/` and verify desktop/mobile layout, direct locale navigation, and language switching. Confirm no API credentials, account details, positions, or performance figures are present.

### Task 3: Harden the Pages content check and deploy Astro output

**Files:**
- Modify: `src/competition_tools/check_pages_content.py`.
- Test: create `tests/competition_tools/test_check_pages_content.py`.
- Modify: `.github/workflows/pages.yml`, `.github/workflows/ci.yml`, `README.md`, `.gitignore`.

**Interfaces:**
- Consumes: explicit source and built-site paths.
- Produces: a zero exit status for an allowlisted, safe site and nonzero for unknown files, symlinks, or sensitive patterns; Pages artifact contains only `site/dist/`.

- ☑ **Step 1: Add checker behavior tests**

Test that source and generated paths are both scanned; allowed Astro source files and public static assets pass; unknown files and symlinks fail; credential/account/order patterns fail in both locales; and missing required English or Simplified Chinese route files fail.

- ☑ **Step 2: Run the checker tests to confirm failure**

Run: `uv run --extra test pytest tests/competition_tools/test_check_pages_content.py -q`
Expected: fail because the existing checker uses a fixed `site/` root and only allows the legacy HTML/CSS files.

- ☑ **Step 3: Implement explicit source/output checking**

Add required `--source-dir` and `--built-dir` CLI arguments to `competition_tools.check_pages_content`. Source allowlist: `astro.config.mjs`, `package.json`, `package-lock.json`, optional `tsconfig.json`, `src/**/*.astro`, `src/**/*.css`, and `public/**/*` with static image/font formats. Ignore generated/cache directories (`node_modules`, `.astro`, `dist`) during source traversal. Generated output must contain the English and Simplified Chinese route files plus HTML/CSS/JS and static image/font files. Scan file contents in both trees for the existing sensitive patterns. Reject symlinks and unrecognized source/output paths.

- ☑ **Step 4: Update Pages build and deploy workflow**

In `pages.yml`, install Python 3.12 and locked tool dependencies, install a Node LTS supported by the locked Astro version, run `npm ci --prefix site`, run the Astro production build, invoke the checker with source and built directories, and upload only `site/dist/`. Retain the current deploy guard: deploy only successful main pushes or explicit manual runs on a public repository; pull requests only build and check.

- ☑ **Step 5: Update ignore rules and local instructions**

Ignore `site/node_modules/`, `site/.astro/`, and `site/dist/`. Document Python local checks and the `npm --prefix site ci`, `npm --prefix site run build`, and checker commands in `README.md`.

- ☑ **Step 6: Run the complete local verification suite**

Run each command in order, stopping at the first failure:

```bash
uv run --extra test --extra ibkr pytest -q --basetemp=.pytest-tmp-task3-final
uv run --extra test ruff check .
uv run --extra test ruff format --check src/adapters/ibkr/events.py src/competition_tools/check_pages_content.py tests/test_source_layout.py tests/competition_tools/test_check_pages_content.py
uv run python -m compileall -q src
npm --prefix site ci
npm --prefix site run build
uv run python -m competition_tools.check_pages_content --source-dir site --built-dir site/dist
```

Expected: all Python tests/checks pass; both site routes build; content checker passes.

- ☑ **Step 7: Inspect artifact and workflow diff, then commit**

Verify the uploaded artifact path is exactly `site/dist/`, no generated files are tracked, no secrets or results were added, and Pages does not deploy from pull requests. Commit the focused website/workflow change:

```bash
git add -A
git commit -m "feat: publish bilingual Astro Pages site"
```

### Task 4: Final branch verification and review preparation

**Files:**
- Review: all changed Python, Astro, workflow, documentation, ignore, and lock files.

**Interfaces:**
- Consumes: completed Tasks 1–3.
- Produces: review-ready branch with locally verified Python and static-site builds.

- ☑ **Step 1: Run full verification from a clean build state**

Run the Task 3 verification commands after deleting only ignored generated `site/dist/`, `site/.astro/`, and local `site/node_modules/`, then reinstall with `npm ci`. Confirm clean reproducibility and that `git status --short` contains only intentional source changes.

- ☑ **Step 2: Review path references and public output**

Run `rg -n "python scripts/|scripts/check_pages_content|Traditional Chinese|zh-Hant" README.md AGENTS.md docs/operations .github site src tests` and resolve stale active references. Inspect both generated HTML pages and verify the disclosure checker.

- ☑ **Step 3: Prepare PR and defer merge/publication to the repository workflow**

Push the feature branch and open a PR against `main`; wait for CI and review. Do not merge or change repository visibility as part of this source/site migration.

</details>

<details>
<summary>2026-10-01 · Remove Historical PDF Blobs</summary>

[2026-10-01-remove-historical-pdf-blobs.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-01-remove-historical-pdf-blobs.md)

# Remove Historical PDF Blobs Implementation Plan


**Goal:** Remove the three original team reference PDFs from writable GitHub history and prepare GitHub Support cleanup for protected pull-request refs and cached copies, while preserving all non-PDF repository content and the asset-free release.

**Architecture:** Rewrite the public repository in a fresh mirror clone with `git-filter-repo`, filtering only the verified PDF paths. Preserve a private local bundle as a rollback point, validate the rewritten tree and refs, then atomically force-update only `main` and the existing release tag with explicit expected old object IDs. GitHub's protected `refs/pull/*` cannot be pushed; after the rewrite, prepare a Support request for their removal and for cached views, then verify the result before claiming full removal.

**Tech Stack:** Git, GitHub CLI, `git-filter-repo`, PowerShell.

**Spec:** User authorized historical PDF removal and was informed that this requires rewriting public history and force-pushing, which changes commit IDs.

## Global Constraints

- The public repository is `runchengxie/2026-quant-competition`.
- Preserve every non-PDF file and the public release `reference-pdfs-2026-09`; its asset list is currently empty.
- Filter only `docs/sources/ibkr-simulated-account-guide.pdf`, `docs/sources/rules.pdf`, `docs/sources/team-token-guide.pdf`, and the earlier path `rules.pdf` for the rules PDF.
- Never print or copy credentials, account details, or PDF contents into the procedure or logs.
- Rewrite only remote `main` and `refs/tags/reference-pdfs-2026-09`; abort if additional public branches/tags appear or if the expected old ref IDs change at any pre-push check.
- The mirror currently advertises 16 protected `refs/pull/*`; 10 PR heads have one or more PDFs in their current tree. Do not try to force-update these refs. Record affected PR numbers and wait for GitHub Support cleanup before declaring repository-wide removal complete.
- Keep a private local rollback bundle outside the public repository until verification is complete. Never push backup refs or the bundle.
- State clearly that forks, old clones, GitHub cached pages, or cached raw-file URLs may retain copies after the rewrite.

## Review Focus

- An unlisted branch or tag could still make an old PDF reachable; enumerate direct branch/tag refs immediately before migration and abort on unexpected refs.
- GitHub pull-request refs are provider-controlled and currently retain the PDFs; include the affected PRs in the post-rewrite Support request and verify cleanup afterward.
- The release tag could continue pointing at old history; rewrite and verify the tag along with `main`.
- A path typo could leave one historic PDF blob; search every rewritten reachable object for all four path spellings.
- A rewrite could alter unrelated file content; compare the old and new main trees after excluding only the four filtered paths.
- A concurrent push could be overwritten; use explicit `--force-with-lease` expectations captured immediately before the push.

## Execution status — 2026-10-01

- Rewrote and atomically pushed `main` (`7ab35b4d00b702e2d0d07247a94649e4f9d01c3a`) and `reference-pdfs-2026-09` (`0a4f145c839455698868a6111fb5386001090f65`). Follow-up audit commits are on `main`.
- Compared all 63 old commits to their rewritten trees; only the four PDF paths were removed, and one root commit containing only `rules.pdf` became empty.
- Default-branch raw PDF URLs return 404 and the release has zero assets.
- GitHub retains 16 protected pull-request refs; 10 PR head trees contain PDFs. Sample raw URLs through PR refs still return HTTP 200. Full removal is pending GitHub Support; the request is drafted locally and has not been sent.
- A complete pre-rewrite bundle of all 19 fetched refs (main, release tag, and 16 pull refs) is stored outside the public repository.

---

### Task 1: Freeze and back up public refs

**Files:**
- No repository source files.
- Create a local Git bundle outside the checkout in a private backup directory outside the repository.

**Interfaces:**
- Consumes: advertised refs from `origin` and the current local checkout.
- Produces: recorded pre-rewrite `main` and release-tag object IDs; a private bundle containing all current remote refs.

- ☑ Run `git ls-remote --refs --heads --tags origin` and confirm the public remote advertises only the direct refs `refs/heads/main` and `refs/tags/reference-pdfs-2026-09`; the mirror also contains 16 protected `refs/pull/*/head` refs.
- ☑ Record both old object IDs and the current release URL; confirm the release has zero assets.
- ☑ Create and verify private bundles outside the repository, including a complete bundle of all 19 fetched refs. Do not upload them or add backup refs to GitHub.

### Task 2: Rewrite in a fresh mirror clone

**Files:**
- Modify after verification: `docs/operations/publication-audit-2026-09-30.md`.
- Create: disposable mirror clone outside the user checkout.
- Do not modify the main working checkout during filtering.

**Interfaces:**
- Consumes: the verified remote refs and the four historical path spellings.
- Produces: rewritten `main` and release tag, with all other file history preserved.

- ☑ Clone `origin` with `--mirror` into a new migration directory and confirm refs match Task 1.
- ☑ Run `git-filter-repo --sensitive-data-removal --invert-paths` for `docs/sources/ibkr-simulated-account-guide.pdf`, `docs/sources/rules.pdf`, `docs/sources/team-token-guide.pdf`, and `rules.pdf`.
- ☑ Confirm the migration clone's `origin` URL before pushing.
- ☑ Record the rewritten `main` and tag object IDs.

### Task 3: Validate the rewritten history

**Files:**
- No repository source files.

**Interfaces:**
- Consumes: original bundle and rewritten mirror clone.
- Produces: a validation record proving that only requested PDF paths were removed and that both refs are clean.

- ☑ Confirm `git rev-list --objects --all` in the rewritten clone contains none of the four PDF paths, including rewritten pull-request refs; record 16 changed protected `refs/pull/*` refs.
- ☑ Use `filter-repo/commit-map` to compare every original commit tree with its mapped rewritten commit tree, excluding only the four filtered paths; no other tree differences were found. The one omitted root commit contained only `rules.pdf`.
- ☑ Confirm the existing release tag resolves to rewritten history without PDF blobs and that its release has zero assets.
- ☑ Verify rewritten `main` and tag differ from their original IDs.
- ☑ Review the exact refs and old/new IDs before the remote write.

### Task 4: Update the public refs and verify

**Files:**
- Modify remote ref: `refs/heads/main`.
- Modify remote ref: `refs/tags/reference-pdfs-2026-09`.

**Interfaces:**
- Consumes: validated mirror clone and the old ref IDs from Task 1.
- Produces: public `main` and release tag that no longer reference the PDFs.

- ☑ Immediately before pushing, confirm the complete direct branch/tag ref set and both IDs still matched Task 1.
- ☑ Push only rewritten `main` and tag, with explicit leases in one atomic push.
- ☑ Fetch public refs into the user checkout and verify the new `main` and tag IDs.
- ☑ Confirm the release still exists with zero assets; the four default-branch raw URLs return 404. Representative PR raw URLs still return 200 because protected PR refs remain.
- ☑ Leave protected PR refs and any cached copies as-is. The historical cleanup scope excluded protected PR refs and caches. No Support request was sent.
- ☑ Update the publication audit with rewritten IDs, tree validation, release assets, and raw URL observations.
- ☑ Confirm the user checkout is clean on rewritten `main`; stale public branches/worktrees were not recreated.

## Final disposition — 2026-10-02

The requested cleanup of the writable main and release tag is complete. Protected PR refs still contain the PDFs and were outside that historical cleanup scope. The private backup and unsent Support draft are retained outside this repository; no external contact is pending.

</details>

<details>
<summary>2026-10-31 · Storage Namespace Migration</summary>

[2026-10-31-storage-migration.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-31-storage-migration.md)

# Storage Namespace Migration Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans, TDD and independent final review. The user approved implementation and location-only local cutover on 2026-10-31.

**Goal:** Select and migrate the canonical project data directory without changing historical evidence or resetting budgets.

**Architecture:** A stdlib project-location resolver selects one canonical root, handles explicitly recorded historical locations and coordinates cross-root write guards. Independently packaged leaf clients share the same file/env contract without sibling imports.

**Tech Stack:** Python 3.12, pytest, native PowerShell for the actual move and task/config location updates.

**Spec:** [Approved migration design](../specs/2026-10-31-storage-namespace-migration-design.md).

## Global constraints and interfaces

- Keep workspace `DATA_ROOT`, private configuration namespace, schema IDs and historical provider identities unchanged.
- `GLOBAL_MARKET_RESEARCH_DATA_ROOT` and optional workspace `project_data_root` select an explicit direct-child project root. No root junction or symlink compatibility workaround.
- Existing legacy-only installation selects legacy; fresh/new-only selects `global-market-research`; ambiguous dual roots fail unless explicitly selected.
- Team v1 retains its three fields and workspace-root meaning. Team v2 adds explicit `project_data_root`. `TeamConfig.storage_root` exposes selected storage, and child environments receive it explicitly.
- Migration receipt `.storage-migration.json` binds exact sibling old/new roots, completed filesystem move and inventory digest; location mapping applies only to known absolute location fields.
- Cross-root guard checks and one shared workspace-level lock prevent old/new aliases from reserving the same protocol/input or paid authorization concurrently. Locks never erase durable attempt records.
- Historical source/input/receipt bytes and consumed reservations remain unchanged. Runtime path changes never confer research acceptance.

## Review focus

- Existing marker under an alternate root must prevent new attempts, including explicit-root changes.
- Both roots, malformed migration receipt, links and traversal must fail closed.
- Moved historical owner/output paths must map consistently without modifying records.
- Config defaults and independent package roots must agree on Windows and Linux.
- Cutover must preserve every retained regular file and distinguish runtime configuration from historical artifacts.

## Task 1: Root selection and guard compatibility

Files: new `src/competition_tools/project_storage.py`; new root tests; changes to team config/process/data/run, Gateway log-root validation, Databento authorization, reservation known-path readers, and independent leaf storage/path/guard clients.

- ☐ Write failing root-selection, location-mapping and cross-root marker/lock tests; observe missing module failure.
- ☐ Implement `project_root(data_root, explicit=None)`, `relocated_path(path)` and coordinated guard helper with strict path validation and stable errors.
- ☐ Add team v2 and `storage_root`, preserve v1 parsing; update all active data decisions and child environment propagation. Preserve provider/config identity strings.
- ☐ Add independent leaf resolver clients and known reservation location mapping, preserving frozen source snapshots and old protocol defaults.
- ☐ Exercise legacy/new/ambiguous configurations, mapped historical records and consumed guard races; run affected root/leaf suites, Ruff and boundaries.
- ☐ Update bilingual reader/retention guidance; independent review, required CI and merge compatibility work before local cutover.

## Task 2: Retained local cutover

Files: private inventories/scripts under the configured owner retention area; inventoried local path settings/task actions only.

- ☐ Export task definitions and mutable path settings privately. Record next triggers and active consumers; do not run tasks or change trading behavior.
- ☐ Seal no-follow regular-file hashes and link metadata with an explicit exclusion for inventory outputs. Preserve unknown/external links and archived fixture semantics.
- ☐ Rehearse rollback and location/guard checks on synthetic fixtures; confirm destination absent and safe writer-free interval.
- ☐ Move exact configured sibling directory once using native PowerShell. Update only inventoried mutable paths and task action location fields; retain old bytes and recovery records.
- ☐ Verify full file hashes, selected roots, markers, saved reports, task construction and moved runtime environments before enabling new writes.
- ☐ Record actual cutover status, remaining blocked evidence and rollback limits. Clean task-owned branch/worktree only after integration and verification.

## Execution ledger

- Baseline `2cef103`; design commit `7988eff`. Inventory found 666,759 regular files, 12,908,366,984 bytes and 33,210 reparse links. Inventory does not authenticate providers or hash all payloads yet.
- Ruling: storage migration is delivered before the separately approved tree study. Scientific source digests change with leaf path code; do not rebind any consumed parent protocol.

</details>

# Research site · Implementation history

Use the topic and study pages to trace how readers were shown research evidence.

These are historical proposals. Task marks record the plan at the time. Check the current code and test results before relying on a step. Each filename links to the original revision.

<details>
<summary>2026-10-29 · Clear research home</summary>

[2026-10-29-clear-home.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-clear-home.md)

# Clear research home

Replace the dense home overview with a short introduction, three market entries and a small set of research links; preserve historical detail at its existing destinations and retain stable home anchors. Remove the redundant overview navigation entry while retaining the wordmark home link. Route the project demo's CNN entry to the interactive topic and provide a visible topic link from the older research note. Test bilingual links, mobile layout, no-JavaScript access and compatibility, then publish after review and CI.

</details>

<details>
<summary>2026-10-29 · CNN research topic page</summary>

[2026-10-29-cnn-topic-page.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-cnn-topic-page.md)

# CNN research topic page

Goal: present the retained CNN images, methods and historical comparison as a bilingual research topic in the existing site design, preserving the original note and its evidence boundaries.

1. Export the checksum-verified, normalized daily portfolio values as a reviewed public projection; test dates and values against the existing archive loader.
2. Add an accessible interactive chart with selectable series and daily tooltips, retaining the static figure and data table without JavaScript. Keep fees, period and unverified training boundaries visible.
3. Add an editorial topic page using existing site navigation and visual style, original images and plain-language explanations. Link the Hong Kong topic to it; keep documentation routes available.
4. Reduce primary navigation to overview, markets and documentation, retaining existing strategy and factor routes and old links.
5. Test both languages, chart interaction, fallback, mobile layout, provenance and Pages content; obtain independent review and integrate after CI.

</details>

<details>
<summary>2026-10-29 · Market research topic navigation</summary>

[2026-10-29-market-topics.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-market-topics.md)

# Market research topic navigation

Goal: make US, Hong Kong and crypto research discoverable by market while keeping factor evidence and strategy simulations distinct and preserving existing URLs.

1. Add a bilingual static market-topic directory with concise findings, evidence boundaries and direct links to the existing research. Use the reference site's grouped topic cards as inspiration; keep each detailed result in its existing authoritative page.
2. Link the home market headings and the site navigation to the directory. Preserve the strategy and factor indexes, legacy anchors and language switching.
3. Review the affected Chinese reader-facing copy against the human-writing skill, retaining numerical scope and uncertainty. Do not imply that diagnostics or historical simulations are validated trading results.
4. Test both locales, market links, mobile width and JavaScript-free navigation; build the website and run its content check. Independently review changes, merge only after PR checks, then verify production and clean up the task worktree.

</details>

<details>
<summary>2026-10-29 · Refine research website visuals</summary>

[2026-10-29-refine-research-visuals.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-refine-research-visuals.md)

# Refine research website visuals

Keep the existing market-first architecture and factual content. Give the home, market directory and CNN topic a coherent editorial hierarchy through typography, spacing, restrained accent treatments and consistent cards. Preserve existing routes, accessible contrast, light/dark themes, chart behavior and JavaScript-free content. Review desktop and mobile screenshots and run website and Pages checks before publication.

</details>

<details>
<summary>2026-10-29 · Research editorial refresh</summary>

[2026-10-29-research-editorial-refresh.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-29-research-editorial-refresh.md)

# Research editorial refresh implementation plan

**Goal:** Make the research directory easier to browse and unify the home, market and CNN reading experience.

**Architecture:** Keep Astro and existing ECharts assets and evidence. Add progressive-enhancement category filters to the market directory and refine shared editorial presentation in both locales.

**Tech Stack:** Astro, CSS, browser JavaScript, Playwright.

## Steps

- ☐ Add browser tests for category filters, reset, keyboard operation, and the no-JavaScript directory.
- ☐ Implement localized, progressively enhanced filtering without changing research URLs.
- ☐ Refine home, directory and CNN styles for readable hierarchy, responsive layouts and both themes.
- ☐ Run site build, browser tests and review; publish through the repository workflow.

</details>

<details>
<summary>2026-10-31 · Tree study website</summary>

[2026-10-31-tree-study-web.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-10-31-tree-study-web.md)

# Tree study website implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement the coupled contract and presentation task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Publish a reviewed, bounded aggregate of the completed retrospective tree study on current US strategy/factor pages.

**Architecture:** Root stdlib validates saved research before a closed projection. An independent publication validator pins the reviewed aggregate. Astro consumes it using bilingual catalogs and a small isolated filter controller; existing historical snapshots stay unchanged.

**Tech Stack:** Existing Python 3.12, Astro, JavaScript and Playwright; no new dependencies.

**Spec:** `docs/superpowers/specs/2026-10-31-tree-study-web-design.md`

## Global constraints

- Read-only saved research; zero new fits, acquisitions, broker or ACL/data-directory changes.
- Public data allowlist only; reject paths, identifiers, predictions, duplicate fields, nonfinite numbers and extra keys.
- Bind all 432 matched identities, eight new model rows and exact source/protocol/parent hashes. Preserve null comparisons and blocked counts.
- Default English plus Chinese catalogs; readable mobile/no-JS tables, existing theme, historical snapshots unchanged.

## Review focus

- Forged aggregate hash/counts or swapped horizon/window/fee/buffer rows must fail validation.
- One missing account makes its comparison unavailable; never plot or label it as zero return.
- Equal-weight reference always uses buffer zero; other references match buffer.
- Filters must not mix rows from different windows/horizons or imply independent trials.
- Built HTML must embed exactly reviewed facts and keep six gaps and exposed-window limits visible.

### Task 1: coupled publication and reader presentation

Files: new `tree_study_projection.py`, `tree_study_publication.py` under root evaluation, closed schema under `schemas/research`, public aggregate under `site/src/data`, new Astro component/catalogs/controller/tests and minimal existing view integration, Pages checker and bilingual research docs.

- ☑ Write failing contract tests for extra/private fields, altered identities/counts/returns, duplicates/nonfinite JSON and reviewed hash.
- ☑ Implement explicit saved-result verification/projection and closed aggregate parsing; generate private candidate without rerunning models.
- ☑ Write failing UI tests for matched selectors, unavailable comparisons and both locales/mobile/no-JS.
- ☑ Implement the latest-study section on US strategies/factors and preserve historical files.
- ☑ Run targeted Python/JS/browser/build/Pages checks, retain actual logs/screenshots and review the public candidate.
- ☑ Commit reviewed implementation; root coordinator handles PR, combined checks, integration, deployment and cleanup.

## Execution authority

The user said “然后也帮我推进一下网页的呈现” after the concrete proposed existing-column presentation. This approves that scope; routine implementation choices above are coordinator decisions. Data migration and temporary ACL access are outside this task.

</details>

<details>
<summary>2026-11-07 · MoE architecture story</summary>

[2026-11-07-moe-story.md](https://github.com/runchengxie/global-market-research/blob/0dc6db79813f8e89e0bff12b78dc726ccdf90c3d/docs/superpowers/plans/2026-11-07-moe-story.md)

# MoE architecture story implementation plan


**Goal:** Publish an independent approachable animated MoE/LSTM topic and contextual research links.
**Architecture:** Pure strict-TS toy/state model plus DOM animation controller, bilingual Astro/SVG topic, small reusable related-topic link. Existing research remains data-identical.
**Tech Stack:** Existing Astro, TypeScript, inline SVG and CSS; no dependency changes.
**Spec:** `docs/superpowers/specs/2026-11-07-moe-story-design.md`

## Global Constraints
Independent EN/zh-CN topic, ten frames and three modes/scenarios. All numbers illustrative; actual last-row router/full expert windows/shared scalar head semantics. Respect reduced motion, manual/noJS fallback,390px/mobile/themes. No models trained or running research changed.

## Review Focus
- Sparse routing must actually show skipping an expert, including a scenario where expert C is selected.
- Equal mode must not imply a learned router; hidden representations must not be presented as independent probabilities.
- Autoplay must stop when hidden/offscreen/reduced-motion changes and must not silently restart after a manual pause.
- Observer-unavailable and no-JS browsers retain coherent useful content.
- Related CNN links must not imply CNN uses MoE or change existing results.

### Task 1: Story state and arithmetic
Files: `site/src/lib/moe-story.ts`, `site/tests/moe-story.test.mjs`, tsconfig/Pages allowlist.
Interfaces: `frame(index)` gives phase/day; `example(mode,scenario)` gives selected experts, normalized weights, two-dimensional weighted representation and shared raw score. `advance(index)` clamps at final frame. Pure functions validate inputs.
- ☐ Test all phases/bounds, softmax, equal and C-selected top2, weighted sum/raw head; observe failure.
- ☐ Implement deterministic educational model and run Node/strictTS tests; commit.

### Task 2: Animated topic and contextual links
Files: `MoeArchitecture.astro`, `ArchitectureLink.astro`, two routes, `moe-story-en/zh-CN.json`, `scripts/moe-story.ts`, focused browser tests; research components link only.
Interfaces: controller `mountMoeStory(root)` consumes validated catalog/model, sets phase/day/motion attributes and scoped semantic controls. Static Astro uses the same pure example.
- ☐ Browser tests fail for newtopic and researchlinks. Cover play/pause/step/mode/scenario, reducedmotion/runtime change, observer fallback/noJS, theme/mobile, old results preserved.
- ☐ Implement animated responsive SVG, expert memory lens, plain-language captions/static text and links.
- ☐ Verify focused and fullsite regression, build/Pages guard/boundaries, screenshots; independent finalreview and integration/liveverification/retention/cleanup.

</details>

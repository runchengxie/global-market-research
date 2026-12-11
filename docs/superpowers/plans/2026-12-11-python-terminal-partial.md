# Python terminal partial-fill recovery

Preserve broker terminal status independently of nonzero fill quantity. Existing
business run results remain partial and stop further stages. Working/unknown
orders retain their uncertainty; do not widen reconciliation's terminal allowlist.

- [x] Reproduce terminal-status loss with adapter and real adapter/runner fixture tests.
- [x] Preserve cancelled/rejected outcomes; validate fresh terminal recovery, historical partial journals, execution/position guards, no duplicate fills or sends.
- [ ] Review, current combined CI, merge and main/deployment verification, private retention and task-only cleanup.

This change does not authorize broker requests, order submission, journal deletion,
manual block clearing, scheduler changes or operational restart.

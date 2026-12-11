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

- [x] Add failing fixtures for warning+complete contract, warning-only timeout,
  warning+request error and request-specific2157.
- [x] Add bounded sanitized service-warning diagnostics, preserving old diagnostic
  constructors for existing callers; implement scoped classification.
- [x] Run offline tests and independent review. Repeat the reviewed production
  probe once with a fresh request to establish contract-only acceptance.
- [x] Publish bilingual exploration report covering actual IOC/facts/stage/cash
  recovery gaps and a three-PR implementation sequence. Do not present planning
  or generic stock recovery as a completed allocation executor.
- [ ] PR/checks/current-combined merge, main/Pages verification, private retention
  and task-only branch/worktree cleanup.

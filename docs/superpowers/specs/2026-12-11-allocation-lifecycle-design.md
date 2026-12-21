# SGD-funded IOC allocation lifecycle: production design proposal

The user selected preserving the Python SGD→USD funding and IOC policy. This
proposal is grounded in the 34-case offline protocol experiment and the existing
Python/Java source audit. It specifies the next implementation, not completed
production functionality. Paper submission and executor cutover remain disabled.

## Ownership and compatibility

Keep the pure AllocationPolicy calculation and existing stock-only Order.Intent,
Ledger projections and DAY adapter unchanged. Add allocation-specific command,
facts, what-if and lifecycle owners under the existing Java service. Do not put
CASH fills into the security-position projection. No Kafka, separate service,
unauthenticated order endpoint, scheduler activation or automatic resume.

## Typed interfaces

- QualifiedAllocationInstrument records STK/CASH kind, positive conId, symbol,
  exchange, optional stock primary venue, base/quote currency, tick/lot and the
  qualification receipt. CASH USD/SGD identity is USD/CASH/SGD/IDEALPRO; its primary
  venue may be absent. A stock primary-venue rule must not be applied to CASH.
- AllocationCommand binds account, runId, immutable spec/plan hash, stage, qualified
  instrument, BUY, quantity unit, limit and IOC. Use a deterministic 32-character
  client intent hash for existing broker-reference constraints; preserve the human
  run/stage identity separately. A changed command under the same identity blocks.
- AllocationFacts binds account/query/start/end/as-of, explicit base currency,
  account NAV/gross, raw values keyed by account/tag/currency/model/scope, per-
  currency cash and dated cumulative settlement evidence, positions/open orders,
  stock/FX qualified live quotes and timestamps. Required missing data never
  becomes zero. BASE aliases cannot be double-counted. The settlement calendar
  and per-currency prefix mode must be explicit and verified, not silently changed
  in Gateway. Preserve the current -1..15-second receipt/quote checks, but separately record
  broker as-of age and accountReady. A new download is not proof of broker source
  freshness. Actual supported source-age evidence and acceptable per-field bounds
  must be verified before operational acceptance; unknown readiness blocks.
- WhatIfEvidence binds a separately reserved client/order/query identity, exact
  command hash, explicit what-if purpose/flag, bounded request start/end, warnings,
  rejection codes, signed margin changes and finite nonnegative commission.
  Missing/sentinel fields block. What-if uses the order callback channel but must
  never be ingested as a real admission or fill. Unexpected executions block.
- ExecutionEvidence retains account, conId, client/order/ref/perm/exec identities,
  terminal broker state separately from filled/remaining quantity, actual prices,
  timestamps and fees by currency. Validate deduplicated execution totals and
  price limits; a Filled status alone cannot release the FX gate.

## Durable run and stage model

Use additive allocation run/command/event tables in the same PostgreSQL database
and account-lock domain. Transactionally persist run/spec identity, frozen facts,
qualified command, broker binding and SUBMISSION_UNKNOWN plus the account block
before every send. Database connection loss or uncertain commit prevents sending.
Never use an independent run-level lock that permits another account executor.

Business outcomes are separate from transport state. Model CREATED/PREFLIGHT,
FX_UNKNOWN, FX_FULL_CONFIRMED, FX_TERMINAL_PARTIAL, STOCK_UNKNOWN and terminal
order results. Record FX_ONLY_RECONCILED, PARTIAL_ALLOCATION and FULL_ALLOCATION
as business outcomes, with independent orderVerified, positionsVerified and
cashVerified evidence. No label implies all three verifications automatically.

One normal attempt follows the existing policy: fresh initial account/quotes,
stock what-if, optional FX what-if and unchanged replan, durable FX admission,
confirmed full FX executions, fresh funds/positions/quotes, stock quantity bounded
by the original plan and latest safe size, repeated stock what-if and final
controls, durable stock admission, execution/position verification. Check account,
open orders, submission window, STOP and kill switch before and after every async
operation. Keep explicit cash buffer, slippage, ticks and reference bands.

Terminal partial FX stops stock. Full FX does not prove USD has settled. A fresh
stock check uses min(actual USD cash, verified USD settled cash). Preserve actual
FX base/quote amounts and fee currencies separately from stock shares. Deriving
cash effects from executions is not independent balance reconciliation; unexplained
cash changes, missing fees or settlement evidence keep cashVerified false.

## Recovery

Recovery exposes query-only capabilities, with no admission/send method. Complete
orders/executions/positions/currency downloads must be correlated to this recovery.
Missing historical orders never prove rejection. Unknown commits or commands
remain blocked; do not send again merely because the broker cannot find them.

Full FX with no stock admission resolves FX-only and never resumes stock after
restart. Terminal partial cancellation preserves nonzero fills. Stock admission
with acknowledgment lost requires its exact broker identity. Conflicting duplicate
executions, price breaches, missing query ends, cash/position changes or external
orders preserve the block. Historical Python claims/journals remain retained and
must be reviewed during a separately supervised single-executor cutover.

## Block release and operator resolution

Only the account-owning reconciliation transaction may clear a transient
submission/reconciliation block after complete, matching evidence for every
admitted stage and no unexplained position/funding change. Conflicting identities,
execution corrections or unverifiable history never auto-clear. A manual resolution
must name the authorized operator, immutable evidence hashes, affected commands,
old/new state, reason and source revision in an append-only resolution record.
It cannot erase claims/events, replay unknown orders or assert missing evidence.
Separate business resolution from permission for any new run; review historical
Python uncertainty and the single-executor assignment first.

## Implementation and acceptance

1. Implement typed instrument/command/facts/what-if capture and pure parsing tests.
   Include BASE/currency scope, cumulative future settlement dates, required end
   markers, stale/cached values, valid negative margin and missing commission.
2. Implement transactional stage admission and a deterministic fake broker against
   isolated PostgreSQL. Add concurrent claims, identity mutation, uncertain commits,
   STOP checks around every await and actual process death at every durable/send/
   execution boundary. The exploratory model does not establish these guarantees.
3. Implement official IOC/what-if/account-update transport with terminal timeout and
   cancellation confirmation, then read-only recovery. Keep default CLI disabled.
   Prepare a concrete Paper-only run with reviewed account, contract, funds, window,
   quantity, price caps, fees, rollback and cancellation procedure for separate
   order authorization. Preserve all receipts before any owner switch.

The existing Paper allocation merge/operational gate remains applicable. This
proposal and the synthetic prototype do not waive it.

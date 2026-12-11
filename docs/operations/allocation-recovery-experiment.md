# Offline allocation and recovery experiment

[简体中文](allocation-recovery-experiment.zh-CN.md) · [Earlier investigation](java-execution-exploration.md)

The synthetic Java/JDBC prototype passed 34 scenarios, including four abrupt
child-JVM terminations followed by two fresh recovery JVMs each. It demonstrates
an implementable conservative stage protocol. It is not an IBKR adapter, a cash
reconciliation engine, or a deployed replacement for Python.

## What was executed

The throwaway source, compiler output, complete matrix and logs are retained in
private project task storage. It imports JDBC, not the IBKR SDK. Every scenario
creates its own `allocation_spike_<UUID>` schema in an isolated PostgreSQL test
instance. Fake-broker records are separate from local run/stage records. Every
simulated send is counted before writing a fake-broker result; a uniqueness
constraint cannot hide duplicate send calls. The parent independently compiled
and reran the matrix after review.

| Scenario group | Observed model behavior |
| --- | --- |
| Missing currency, stale/future snapshot, missing end marker, negative balances or invalid NAV/gross | No stage admitted |
| Warning, missing/sentinel margin, missing/negative commission, rejection or incomplete what-if | No stage admitted; valid signed margin changes are permitted |
| Existing settled USD | No FX command or FX what-if; stock stage uses that funding |
| Full FX and adequate fresh USD cash/settled balances | Synthetic stock stage proceeds |
| USD unsettled, cash below settled amount, changed positions or STOP before stock | No stock admission; preserve the completed FX-only result |
| Terminal partial FX | Preserve the actual FX quantity and currency effects; no stock stage |
| Terminal partial stock cancellation | Preserve cancelled terminal state and nonzero stock fill |
| Crash after FX admission, before send | Recovery keeps unknown; zero sends |
| Crash after FX send or after FX completion, before stock | Recovery resolves FX-only; one send total, no automatic stock continuation |
| Crash with stock admitted but no broker evidence | Recovery remains unknown; no duplicate send |

Per-stage quantities stay separate: USD bought by FX is not added to shares
bought by the stock order. Each crash is `Runtime.halt(73)` in a real child JVM,
not object recreation. PostgreSQL itself stays running. Recovery has no admission
or send path; exact expected total sends and identical second recovery are checked.

## Limits of this evidence

All balances, fills and currency changes are supplied synthetic fixtures. They
are not independently reconciled accounting. Fees are zero, settlement is an
undated scalar, and the prototype does not call the existing AllocationPolicy.
IOC is a command-identity string and expected terminal fixture behavior; no real
broker acceptance, execution price, commission, duplicate/conflicting callback,
order-ID allocation, market session or what-if transport has been validated.

STOP/position flags are fixture-controlled and checked before stock admission,
not a general live guard around every asynchronous operation. Account locking,
concurrent admission, immutable-identity violation attempts, database/server
failure, uncertain commit and network partition are not tested. What-if timeout
is an incomplete fixture rather than a timed network operation. Synthetic
`FULL_ALLOCATION_RECONCILED` only means all admitted fixture order results are known; it
must not be read as verified cash or production readiness.

The prototype remains a private, explicitly throwaway experiment. Promote its
ideas only through the reviewed production design, not by copying its fixture
adapter into an operational command.

## Account facts and preflight findings

The official API returns account-level and per-currency values. Prefix mode can
label per-currency keys with `$LEDGER-`; preserve account, tag, currency, model and
scope rather than letting equal tag names overwrite each other. Keep `BASE`
aliases separate from actual currency evidence and do not count them twice.
See [IBKR account prefixes](https://www.interactivebrokers.com/docs/tws-api/doc/tws-settings/per-currency-account-value-prefix)
(checked 2026-12-11).

Future `SettledCashByDate` entries are cumulative, not immediately available
increments. A synthetic `20261211:500;20261214:800` schedule cannot fund 1,300 today.
Verify date/calendar interpretation against actual per-currency evidence.

A new download end proves receipt completion, not 15-second source freshness.
IBKR documents three-minute update intervals and potentially stale/incorrect
values while `accountReady=false`. Distinguish receipt and broker as-of times;
unresolved readiness/freshness blocks the production gate.
See [IBKR account updates](https://www.interactivebrokers.com/docs/tws-api/doc/accounts/updates)
(checked 2026-12-11).

What-if uses `placeOrder` with `whatIf=true`; its margin/commission result arrives
through `openOrder`/OrderState. Its callbacks must be correlated separately from
real order admission and executions. Approval is not a reservation of funds.
No real what-if was sent in this experiment.
See [IBKR WhatIf](https://www.interactivebrokers.com/docs/tws-api/doc/orders/whatif)
(checked 2026-12-11).

## Production implementation sequence

1. Add allocation-specific qualified STK/CASH commands, complete per-currency
   downloads and independently correlated what-if evidence. Keep the existing
   stock command/ledger contract unchanged. Reject missing or ambiguous data.
2. Add transactional run/stage admission under the same account lock, immutable
   commands and explicit order-result versus cash-verification outcomes. Test
   concurrency, uncertain commits, every send boundary and historical recovery.
3. Attach official IOC transport and bounded terminal observation. Require
   execution identities, totals, prices and fees before advancing FX to stock.
   Recover read-only, never resubmit an unknown command automatically. Then use a
   separately authorized concrete Paper plan for supervised lifecycle acceptance.

The current stock execution path and Python ownership remain unchanged by this
experiment. See the [production design](../superpowers/specs/2026-12-11-allocation-lifecycle-design.md)
for the concrete interfaces and acceptance boundaries.

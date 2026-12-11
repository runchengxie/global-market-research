# Java execution investigation (2026-12-11)

[简体中文](java-execution-exploration.zh-CN.md) · [Java operations](java-paper-execution.md)

SPY and USD/SGD CASH contract lookup both work on the observed Paper connection
despite a global `2157` notice. The existing read-only probe exited too early. The remaining SGD/IOC
execution work is also substantive: policy calculations are implemented, but the
current stock transport and ledger cannot safely execute a funded allocation.
Python remains the operational executor. This investigation submits no orders.

## What the broker observation established

One separately reviewed, bounded diagnostic connected to the already logged-in
Paper Gateway, matched the selected managed Paper account, and sent one SPY
`STK/USD/SMART` contract-details request. It requested no market data, funds,
positions, what-if or orders. The private receipt records:

| Elapsed time | Observed callback |
| --- | --- |
| 81 ms | Global error callback, request ID `-1`, code `2157`, farm `secdefhk` |
| 4,417 ms | SPY contract `756733`, STK, USD, SMART, primary ARCA, min tick 0.01 |
| 4,419 ms | Matching `contractDetailsEnd` for the requested query |

A second read-only query also returned `USD/CASH/SGD/IDEALPRO`, conId `37928772`,
min tick `0.00005`, with its matching query-end marker at 534 ms, despite the same
farm warning. CASH's optional primary exchange was empty. The throwaway observer
initially failed on that null optional field; a synthetic callback reproduced it,
and null-safe serialization was tested before the corrected query. Neither
query requested quotes, what-if or any order action.

The warning did not prevent that specific contract query from completing. This
does not establish farm-wide health or trading readiness. The earlier claim that
SPY itself could not be looked up was too broad: the old probe aborted on the
first global warning and never waited for the actual query result.

IBKR documents that its error callback carries informational/system messages as
well as request errors. Codes 2157/2158/2159/2160 describe sec-def farm state.
See [IBKR error codes](https://www.interactivebrokers.com/docs/tws-api/doc/error/codes)
(checked 2026-12-11). Do not infer which farm a symbol requires from a farm name.
Use the actual request identity, returned contract and query-end marker.

## Narrow probe correction

Only global `2157` with request ID `-1` becomes a retained service warning. The
probe still requires exactly one matching contract, the correct request ID and
an end marker before the original deadline. A warning alone never passes. A
request-specific 2157, any other error, unexpected order activity, wrong identity,
ambiguous result or missing end marker still fails. No query retry is introduced.
Diagnostics retain numeric warning codes and a tightly sanitized optional farm
name, not raw broker messages or account identifiers. Order and cutover flags
remain false. The operational broker adapter's error handling is unchanged.

The corrected production probe was then built from reviewed candidate `43e6784`
and run once with a fresh runtime-bound request. It returned
`paper_connection_and_contracts_verified` for SPY while retaining
`serviceWarnings=[{brokerErrorCode:2157,farm:secdefhk}]`. Its failure code was null,
and `ordersEnabled`/`cutoverReady` remained false. The request, runtime and receipt
are retained privately. This closes the selected SPY connection/contract gate;
it does not verify cash, market data, what-if, IOC execution or recovery.

## Remaining implementation gaps

| Area | Actual gap | Required behavior |
| --- | --- | --- |
| Command identity | `Order.Intent` supports JP/US equities and USD/JPY; the socket hardcodes STK and DAY | A separate reviewed allocation command binds run/stage, qualified STK or USD/SGD CASH identity, IOC, currency pair, limits and broker identities |
| What-if | Java broker protocol has no what-if; callbacks omit its margin/warning identity | Keep what-if query correlation and evidence separate from actual order admission and fills; reject warnings, sentinels, missing results and timeout |
| Cash facts | Generic Java facts only represent single-currency NAV/settled cash | Obtain fresh, complete SGD NAV/gross and SGD/USD cash/settled balances with per-currency raw evidence and dated settlement interpretation |
| FX completion | Generic submit can return on acceptance, not terminal execution | Stock stage requires confirmed full FX execution, matching execution totals/prices and refreshed settled funds |
| Durable stages | Current ledger persists stock orders but not allocation runs or stage progress | Atomically persist run/spec identity, facts, stage commands, broker bindings and submission uncertainty before every send |
| Reconciliation | Current expectedPositions adds each fill to a security conId position | Never project CASH conversion into a stock position; preserve both currency effects and fees separately |

These findings follow the current sources: `Order`, `Broker`, `Executor`,
`Ledger.expectedPositions`, `IbkrSocket`, `IbkrCallbacks`, `IbkrFacts` and
`IbkrBroker`, plus Python `paper_allocation` policy, runner, state and adapter.

An unblocked generic account or a returned ACCEPTED order is insufficient to
advance a funding stage. Generic reconciliation can clear its block with a
consistent nonterminal order; allocation needs a separate terminal/execution
predicate. Generic ingest may derive full quantity from a Filled order callback
without execution detail. That evidence must not, by itself, release the FX gate.

Python is a behavioral reference, not proof of complete recovery. Its adapter
collapses a cancelled order with nonzero fills into `partial`; reconciliation
then rejects that status as nonterminal. Java should retain terminal state and
filled quantity separately. Python reconciles securities positions but has no
complete double-currency FX cash ledger; do not describe it as cash reconciliation.

## Recommended implementation sequence

1. Add allocation-specific command/facts/what-if evidence behind offline fixtures.
   Preserve current stock defaults. Test CASH identity, IOC, stale/cached/missing
   currency data, settlement dates and what-if callbacks without transmitting.
2. Add durable allocation-run/stage state in the same account-lock domain, then a
   deterministic fake broker. Test zero/full/partial FX, fresh funding checks,
   stock downsizing, STOP checks after asynchronous calls and crash boundaries.
3. Attach the official adapter with bounded IOC terminal observation, execution
   validation and read-only recovery. Only after concrete separate authorization
   run supervised Paper orders. Expose no operational activation during exploration.

| Failure boundary | Required recovery result |
| --- | --- |
| Durable FX admission before send, or send before acknowledgment | Unknown until broker reconciliation; never resend automatically |
| Terminal partial FX | Preserve acquired USD and spent SGD evidence, prohibit stock stage, reconcile partial business result |
| Full FX, stock never admitted | Reconcile FX-only result; do not label allocation completed or automatically resume stock |
| Stock admitted, acknowledgment lost | Find its exact broker identity/executions; no second stock send |
| Cancelled stock with partial fill | Terminal cancellation plus nonzero position/cash effect; neither zero fill nor full allocation |
| Missing query end, conflicting execution or unexplained cash/position change | Keep blocked with retained evidence |

Completion records must distinguish order reconciliation, cash verification,
FX-only resolution, partial allocation and full allocation. No such outcome is
inferred from a successful offline plan or a matching securities position alone.


## Python recovery correction

The Python terminal partial-fill correction preserves cancelled/rejected evidence and supports recovery of old partial journals. See [Paper allocation](paper-allocation.md). This source fix does not perform an operational restart or Paper-order acceptance.

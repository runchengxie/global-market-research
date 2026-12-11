# Preserve the SGD-funded IOC allocation policy

The user explicitly selected preserving existing SGD-to-USD funding and IOC
semantics on 2026-12-11. Extend the previously approved execution migration,
without changing the active Python executor or broker configuration.

First migrate the actual pure `compute_allocation` policy to Java and expose an
offline `allocation-plan POLICY SNAPSHOT UTC_TIME` command. Inputs use the Python
policy/snapshot field names, explicit decimal strings, dated live quote snapshots
and explicit currencies. Preserve policy validation, reference bands, default
policy values, tick/slippage rounding, share caps, settled funding, and whole-dollar
FX ceiling. Match Python's 28-digit half-even operation rounding for ordinary financial inputs; exponent bounds/flags are not emulated. Compare
all seven plan fields against the actual Python implementation and verify the
existing LimitCommand IOC default. Include fresh/stale, unsafe input, existing USD,
partial existing exposure and insufficient settled funds cases in actual-JAR CI.

The output carries IOC funding/stock leg descriptions and input hashes, while
remaining execution-disabled, disconnected and cutover-not-ready. A described
FX leg does not authorize sending it. The stock stage requires completed FX and
fresh rechecks, exactly as the existing Python orchestration requires.

Alternatives: switching to DAY and same-currency funds was explicitly declined.
Copying generic quantity rebalance semantics would omit the operational policy.
The chosen approach first establishes policy equivalence behind a separate
command, retaining the conservative generic planner unchanged.

The actual transport and durable funding-stage orchestration remain separate
acceptance work: qualified USD/SGD CASH contract, IOC what-if, confirmed FX fill,
refreshed settlement/positions, quantity/limit caps, submission uncertainty and
restart reconciliation must precede operational use. Do not retrofit FX into the
stock-only ledger or allow planned legs to bypass its identity/risk constraints.
Live execution remains blocked by IBKR 2157 and separate concrete order approval.

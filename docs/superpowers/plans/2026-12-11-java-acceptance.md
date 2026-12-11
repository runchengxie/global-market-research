# Java acceptance continuation

Implements the already approved 2026-12-09 Java Paper migration design.

- [x] Inspect Paper shutdown/service evidence. Use a new single-attempt launcher profile referencing existing credential source, preserve old profiles/settings/lease. Retest connection and contract-only gate with a fresh reviewed request. No submission or cutover.
- [x] Add offline Python/Java parity harness invoking actual planners on identical inputs. Explicit quantity deltas are comparable; weight derivation/risk and SGD funding are reported as separate/unverified semantics. Include matching BUY/SELL/no-op/JP lots and rejected/different inputs. Never report full cutover parity from partial comparison.
- [x] Extend hard JVM process-death recovery coverage to partial fills/cancel/positions, retaining no-resend assertion.
- [x] Document observed gates and concrete supervised lifecycle/cutover prerequisites; preserve private evidence.
- [ ] Run tests, independent review, PR CI, merge current combined result, verify main and Pages, cleanup only this task.

Broker order submission and production activation remain gated by separately reviewed concrete account/order/baseline proposal.

Observed limitation: fresh 2026-12-11 read-only request again failed qualification with IBKR 2157 after account match. The broker gate remains not_verified. No order gate or cutover was performed. Quantity-only comparison is intentionally insufficient for operational parity.

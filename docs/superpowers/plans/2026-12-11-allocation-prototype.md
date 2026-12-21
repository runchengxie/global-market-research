# Offline allocation exploration delivery

- [x] Inspect current policy, IOC translation, what-if, funds and recovery gaps.
- [x] Build a private throwaway Java/JDBC model, keep broker effects separate from local stages and count every simulated send.
- [x] Independently review/compile/rerun 34 synthetic scenarios, including four abrupt child JVM deaths and repeated read-only recovery.
- [x] Document explicit model limitations, current official account/what-if contracts and a production lifecycle proposal.
- [ ] Review report, CI against current main, merge docs-only delivery, verify Pages and retain prototype/evidence. Preserve the independent Python fix until its merge gate is satisfied.

# SGD IOC allocation migration plan

Implements `../specs/2026-12-11-java-sgd-ioc-design.md` and the user's explicit policy decision.

- [x] Port pure policy with red/green Java tests; retain validation/error ordering and Decimal arithmetic.
- [x] Add disconnected allocation-plan JSON bridge and explicit IOC stage descriptions. No send path.
- [x] Add actual Python/Java policy comparison and required real-JAR fixture matrix in Java CI.
- [x] Document policy parity versus still-unverified transport/stage recovery and retain evidence.
- [ ] Independent review, tests, PR checks, integrate current combined revision, verify main/Pages, task-only cleanup.

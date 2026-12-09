# Java Paper execution implementation plan

> Execute serially with `superpowers:executing-plans`; the user approved the design.

**Goal:** Build an experimental Java execution service through offline IBKR adapter validation.

**Architecture:** Independent Maven/Spring Boot application, PostgreSQL ledger,
local control and simulated/official brokers. Preserve Python research and execution.

**Tech Stack:** Java 21, Spring Boot 4.2.0, PostgreSQL JDBC, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-09-java-paper-execution-design.md`

## Global constraints

No broker connection or submission during development. Operational execution stays
disabled. JP/US v1 only; private state and generated builds remain outside source.

## Review focus

Concurrent duplicate intents, conflicting callback identity, empty recovery
snapshots, late fills after cancellation, and database connection loss must block
unsafe sends rather than produce optimistic success.

### Task 1: Durable lifecycle

Files: `services/paper-execution-java/pom.xml`, `src/main/java/org/globalmarket/paper/{Order,Ledger,Executor,Broker}.java`, corresponding JUnit tests.

Interfaces: immutable intent, order and event records; `Ledger.admit`,
`Ledger.apply`, account session and `Executor.submit/reconcile`.

- [x] Write tests for duplicate admission, conflicts, partial fill/cancel,
  timeout, incomplete recovery and real process kill/restart.
- [x] Run tests and observe missing lifecycle behavior.
- [x] Implement transactional ledger and fail-closed simulator execution.
- [x] Run unit and isolated PostgreSQL suites; commit.

### Task 2: Input planning and IBKR boundary

Files: `Handoff.java`, `Planner.java`, `IbkrBroker.java`, official SDK Maven profile,
matching tests and shared v1 fixtures.

Interfaces: validated handoff becomes decimal order intents using explicit market
facts; broker callback identities become ledger events and complete snapshots.

- [x] Write rejection/planning tests and broker callback/recovery tests.
- [x] Observe failures, implement v1 planning and the official SDK adapter.
- [x] Compile pinned SDK profile and run callback tests with no Gateway.
- [x] Commit adapter and contract work.

### Task 3: Independent delivery

Files: Spring entry point, local CLI, Java CI workflow, bilingual service and
operations docs, architecture and release-check links.

- [x] Add default-disabled CLI acceptance test and execute it before wiring.
- [x] Implement local control and independent CI, document exact commands.
- [x] Run Java verification and existing root checks; independent branch review.
- [x] Fix substantive findings with regression tests; commit and deliver PR.
- [ ] Merge after applicable checks, verify and clean only this task's resources.

## Progress

Design approved in conversation on 2026-12-09. Native serial implementation is used
because lifecycle, database and broker contracts share state. Builder review added
coverage requirements, mandatory official SDK compilation and strict recovery.

Independent review found five substantive lifecycle/timing issues. Each was reproduced by a regression test and fixed before delivery: raw evidence without committed projection, STOP created during queries, crossing the close, pending submission states, and serial snapshot latency. Streaming quote receipt times and explicit session closing times now bound final checks. No deferred review findings.

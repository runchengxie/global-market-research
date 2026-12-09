# Java Paper execution migration

The migration adds an independently built Java service under
`services/paper-execution-java`. Python continues to own research and the existing
execution path until a supervised cutover. Reliability must be demonstrated by
failure tests, not inferred from the language choice.

## Approach

A separate Spring Boot service with PostgreSQL provides a durable order ledger,
transactional admission and explicit recovery. Translating the entire monorepo
would discard useful Python research tooling. Replacing only the broker wrapper
would leave lifecycle persistence and recovery unchanged. The proposed approach
migrates the execution lifecycle behind existing versioned file contracts.

## Boundaries and delivery

- Maven builds and tests run independently of Python environments. Runtime state,
  dependencies and test outputs stay outside source.
- Validate targets and lineage against the published contract. Preserve JP/US
  schema scope; do not silently enable HK or crypto execution.
- Use decimal quantities and prices. Reject unsupported order semantics.
- Persist client intent, immutable request fingerprint and submission uncertainty
  before calling the broker. Conflicting reuse of an intent ID is an error.
- Persist IBKR account, clientId, orderId, permId, orderRef and execution IDs.
  Attempts are not broker acceptance. Duplicate executions must not double count.
- Define legal lifecycle transitions, partial fills and cancellation races.
  A timeout or disconnect keeps the outcome unknown and blocks resubmission.
- Reconcile complete broker order/execution snapshots on restart. An incomplete
  query, conflicting identity or position discrepancy blocks new submissions.
- Admission checks include Paper account identity, qualified contract, fresh
  price, quantity, session, risk limits and kill switch.
- The initial broker is a deterministic simulator. An optional official IBKR
  Java API adapter must preserve asynchronous callback identities and query-end
  markers. Installing its SDK does not authorize connecting to Gateway.
- The service remains disabled for operational submission. Do not enable a Java
  executor alongside Python. Cutover requires stopping Python, confirming no
  unresolved orders, reconciling Java state and explicitly assigning the account
  to exactly one executor. Separate database and Python file locks do not establish
  cross-language exclusion.
- No Kafka, microservice cluster, live trading or production configuration change.

## Acceptance

JUnit and isolated PostgreSQL integration tests cover concurrent duplicate intent
admission, conflicting payloads, broker acceptance followed by timeout, partial
fill then cancellation, duplicate callbacks, process death after submission,
restart reconciliation and position mismatch. Testcontainers may provide the
database when Docker is available. A separate JVM process test must kill and
restart the executor rather than merely recreate an object.

IBKR Paper connection, qualification, supervised submission/cancellation/fill,
hard restart and reconciliation are a separate operational gate. Record each as
unverified until observed. Offline CI cannot establish broker readiness.

Deliver bilingual setup/operations documentation, independent Java CI, migration
status and a rollback checklist. Merge only after applicable checks on the current
combined revision. Retain private validation/recovery evidence and inventory.

## Implementation decisions after builder review

The first input is v1 JP/US equity targets; v2 interchange inputs are rejected.
Target weights are converted using verified account NAV, current positions, fresh
quotes, explicit FX and instrument lot sizes. Missing conversion inputs block
planning. Preserve the existing Python planner's documented risk semantics and
compare plans on shared fixtures before accepting Java plans.

Use a unique `(account, intent_id)` constraint and immutable request fingerprint.
Persist `SUBMISSION_UNKNOWN` before any network send. Duplicate admission returns
the existing outcome without resending. Callback event insertion and projection
updates are one transaction; conflicting duplicate evidence blocks the account.
Hold an account-level PostgreSQL lock while executing and stop sends on connection
loss. This does not replace the supervised Python-to-Java cutover procedure.

Recovery records query IDs, completion markers, account and coverage. Empty
open-order results never prove non-submission. Missing coverage, missing orders,
execution corrections/busts and conflicting late evidence remain blocked for
operator reconciliation. Ordinary late fills and cancellation races preserve
cumulative executed quantity and may not erase fills.

The official IBKR adapter is a required deliverable in a separate Maven profile.
That profile must compile against an explicitly pinned official SDK, with callback
mapping and query completion tests. SDK unavailability is an incomplete delivery,
not a passing simulator result. First control entry is a local CLI; no unauthenticated
REST order submission endpoint is introduced. PostgreSQL and actual JVM process
kill/restart tests are required CI, not optional permanent skips.

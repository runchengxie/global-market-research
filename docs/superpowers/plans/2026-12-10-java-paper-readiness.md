# Java Paper readiness continuation

Continue the approved Java migration design with a directly runnable, read-only
Paper connection and contract-qualification workflow. Python remains the execution
owner. This task does not authorize login, orders or scheduler/account cutover.

1. Add failing tests for a prepared, hash-bound request, private external files,
   changed config/runtime rejection, explicit approval and single-use attempts.
2. Implement the SDK-independent workflow and durable result receipts. Every
   receipt identifies the actual runtime and separates preparation, observed
   connection/qualification and still-required trading lifecycle gates.
3. Add an official-SDK main class and restricted read-only adapter; test real
   callback mapping, duplicate/ambiguous contracts, timeout and disconnect cleanup.
4. Document exact prepare/connect commands in both languages and run the full
   Java profiles plus relevant Python gates. Review the complete change, deliver
   by PR and integrate under standing authorization after applicable checks.
5. Inspect local prerequisites without changing Gateway or production settings.
   If Paper Gateway/login is unavailable, report that operational gate explicitly
   with the prepared command; do not claim the execution owner has switched.

Actual local inspection on 2026-12-10 found no listener on 4002 or 7497. The existing
Nodit research timer and locked Paper allocation worktree are outside this task.

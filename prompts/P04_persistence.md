# P04 — Persistence
Read: docs/LOGIC.md (data shapes / saved state section).
Scope: `core/data`. Storage: DataStore Progress + Settings (exactly the L10 data classes).

Do:
1. Entities/DAOs/DataStore keys exactly as LOGIC — no extra fields unless the screens need them (list any you add).
2. Ledger: insert-only; balance = SUM(amount). Spending = one transaction that checks balance ≥ cost, writes the entry and the unlock. Never negative.
3. Repositories exposing Flows; daily-open bonus once per local calendar day (injected Clock + ZoneId).
4. Session counter: cold start or foreground after ≥ 30 min in background (ProcessLifecycleOwner).
5. Reset progress (Settings) wipes Room + DataStore except consent and sound settings.

Tests: in-memory Room + temp DataStore: ledger sums, cannot overspend, daily bonus once per day across a midnight, session counting, reset.
Verify: ./gradlew :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?   (paste test count)
Commit `phase/P04`. STOP.

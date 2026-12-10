# P04 — Persistence
Read: docs/LOGIC.md (data shapes / saved state section).
Scope: `core/data`. Storage: Room holds only the crickets ledger (amount, reason, timeMs). Earns and spends are ledger rows (earn: install +6, hunt_levels, hide, rewarded; spend: squint, unlock_speed, unlock_wallpaper), so a purchase is one atomic insert. Balance = SUM(amount), never below 0. Unlocked modes = HUNT + every unlock_* reason in the ledger. DataStore keeps L10 Progress without crickets and unlockedModes, plus Settings.

Do:
1. Entities/DAOs/DataStore keys exactly as LOGIC — no extra fields unless the screens need them (list any you add).
2. Ledger: insert-only; balance = SUM(amount). Spending = one transaction that checks balance ≥ cost, writes the entry and the unlock. Never negative.
3. Repositories exposing Flows; local dates from an injected Clock + ZoneId.
4. Session counter: cold start or foreground after ≥ 30 min in background (ProcessLifecycleOwner).
5. Reset progress (Settings) wipes Room + the game progress in DataStore; keeps onboarded = true, consent, Settings and ad pacing (sessions, runsSinceInterstitial, rewardedToday, rewardedDate, lastFullScreenAdAt).

Tests: in-memory Room + temp DataStore: ledger sums, cannot overspend, session counting, reset.
Verify: ./gradlew :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?   (paste test count)
Commit `phase/P04`. STOP.

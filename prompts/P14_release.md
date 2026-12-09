# P14 — Release hardening
Scope: no new features.
1. R8 + resource shrinking on; keep rules for kotlinx.serialization models. Baseline profile for start-up + the play screen.
2. Strict mode clean in debug; no main-thread disk reads on start.
3. Font scale 1.3× and 320 dp width: Roborazzi variants for every screen; fix clipping. Then try 2.0× and report.
4. TalkBack pass on the play screen + Home; content descriptions everywhere.
5. Store assets: copy design/store/play_store_icon_512.png; export 8 phone screenshots from the store frames on the canvas (design/boards / source HTML).
6. Data safety answers draft in docs/STORE.md: AdMob collects device identifiers / app interactions for ads; nothing else; no account.
7. Release build: `./gradlew :app:bundleRelease` (Simo supplies signing in local.properties). Report AAB size in bytes.
Verify: ./gradlew :app:assembleRelease :app:testDebugUnitTest :app:lintRelease ; echo EXIT=$?
Commit `phase/P14`. STOP — Simo uploads to the closed test track.

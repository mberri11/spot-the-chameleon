# Build plan — Spot the Chameleon

15 phases. Each phase = one prompt file in `prompts/`, ends with a STOP, and is approved by Simo on a device before the next.
Order rule: foundation → the pure domain with golden tests → the core play screen → what it produces → the edges (onboarding, ads, widget) → release.

| Phase | Builds | Screens | Days |
|---|---|---|---|
| P00 | (Simo) clone the repo (kit already in it), phone with USB debugging (`adb devices`), python3 + numpy (`sudo apt install -y python3-numpy`) | — | 0.5 |
| P01 | Gradle, libraries, package skeleton, Hilt, Roborazzi + design_compare + JDK 21 tests working | — | 1 |
| P02 | Design system: fonts, tokens → Kotlin, icons, launcher icon, every component + a components sheet test | components board | 2.5 |
| P03 | Pure domain: SplitMix64, generator/engine, golden test, content loading + validation test | — | 2 |
| P04 | Persistence: Room + DataStore + repositories, ledger, reset progress | — | 1.5 |
| P05 | App shell: splash, edge-to-edge, nav, all routes (placeholders), predictive back, audio + haptics services | 00 | 1 |
| P06 | Play: board, tiles, timer, lives, reveal, wrong tap, timer low, Squint | 06,07,08,09,10,11,12 | 3 |
| P07 | Run over, new best, new species sheet | 13,14,15 | 1.5 |
| P08 | Today's Hide | 16,17,18 | 1.5 |
| P09 | Field Guide, species detail, crickets sheet, locked-mode sheet | 19,20,21,22 | 2 |
| P10 | Home + Settings | 05,23 | 1.5 |
| P11 | Splash, onboarding, tutorial | 00,01,02 | 1 |
| P12 | AdMob + UMP + every ad state | 03,04,13b,25 | 2 |
| P13 | Home-screen widget (Glance) 2×2 and 4×2 | 24 | 1 |
| P14 | Release hardening: R8, baseline profile, store listing assets, data safety, closed test | — | 2 |

About **24 working days** of build. Real calendar time depends on how fast each gate is verified on a device.

**Bottleneck:** Device tuning of the difficulty curve (colour looks different on every screen) + species content (17 more species, facts checked).

## Parallel track (studio chat, not Claude Code)
- 17 more species for the Field Guide with IUCN-checked facts + body/accent/belly/pattern colours. Ship blocker for the Field Guide, not for Hunt.
- Difficulty tuning after P06 on a real phone: adjust `content/levels.json` (blend table + channelScale), regenerate golden.
- Store listing text + feature graphic + 8 phone screenshots (design has store frames in boards/source).

## Every phase ends the same way
1. `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` → report exit codes.
2. `./gradlew :app:recordRoborazziDebug` + `python3 tools/design_compare.py <IDs>` → paste the REPORT.md table (numbers, no verdicts).
3. The phase's grep checks → paste output.
4. Commit on branch `phase/Pxx`, list the files changed, then STOP and wait for Simo.

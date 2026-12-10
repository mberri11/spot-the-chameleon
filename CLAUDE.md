# Spot the Chameleon — rules for Claude Code

A colour-vision game. One tile on the board is a chameleon a tiny shade off. Find it before the timer ends. Every level the shade gets closer — measured in real OKLab ΔE, so "your eye" is a true number.
Android only. Owner: Simo (Simobr Studio).

## Hard walls (never break)
- Kotlin + Jetpack Compose + Material 3. Single `:app` module. No Java, no XML layouts, no Fragments.
- Android only. Fully offline: all content ships in the APK. AdMob (+ Google UMP) is the only network use. No backend, no account, no analytics SDK, no Firebase.
- Money: AdMob banner, interstitial, rewarded, app-open only. No purchases, subscriptions, "premium" or "remove ads" anywhere.
- Package `com.simobr.spotthechameleon`. minSdk 26, targetSdk 36, compileSdk 37 (latest stable AndroidX needs compileSdk 37+; targetSdk stays 36). Portrait only on phones.
- Never read, print, cat or grep ~/.gradle/gradle.properties, any *.jks / *.keystore file, or the signing / ad-unit values in local.properties. If a build needs them, ask Simo.
- Unit tests need JDK 21 (Robolectric SDK 36). The app compiles to Java 17. Do not hard-code an absolute JDK path in any committed file.
- AGP 9: do not apply org.jetbrains.kotlin.android.
- Randomness that must match on every device (daily seeds, boards, AI replays) uses the pinned `SplitMix64` in `core/domain` — never kotlin.random, java.util.Random or SplittableRandom.

## The design is the spec
Source of truth lives in `design/`. Read it before touching any screen.
- `design/screens/<ID>_<name>.png` — every frame at 1080×2400 (360×800 dp at 3×).
- `design/specs/<same name>.spec.txt` — exact layout: `[x,y wxh]` in dp relative to the frame, colours, radius, border, font family/size/weight, the exact text, svg viewBox. Use these numbers. Do not eyeball the PNG for sizes.
- `design/screens-index.json` — frame file → label + designer caption (motion, haptic, sound, back behaviour).
- `design/DESIGN_HANDOFF.txt` — the full canvas text: every screen note, the LOGIC board, tokens, components.
- `docs/LOGIC.md` — the LOGIC board alone, verbatim, plus the kit decisions at the top. **LOGIC wins over any screen.**
- `design/TOKENS.md` + `design/tokens.json` — colours, type scale, spacing, radii, elevation, motion. Generate Kotlin from tokens.json; never retype hex by hand.
- `design/android/drawable/` — every icon and illustration as a VectorDrawable, plus the adaptive launcher layers (`ic_launcher_background/foreground/monochrome`). Copy them in; never redraw.
- `design/android/font/` — DynaPuff 600 (display, numbers) + Albert Sans 400/500/600/700 (everything else). Static TTFs, ready for `res/font/`.
- `design/android/raw/` — every sound + the music loop (OGG). See `docs/SOUND.md`.
- `design/boards/` — full-canvas tiles (LOGIC, tokens, components, icon sheets) for anything not in a frame.
- `design/source/` — the original Claude Design HTML (open in Chrome to inspect anything the spec misses).
- `design/store/play_store_icon_512.png` — Play listing icon.

## The logic is a spec too
- Domain: OKLab/OKLCh colour math, board generator, level table, Today's Hide seeding, run state machine, crickets rules, ad pacing predicates.
- `tools/ref/*.py` is the reference implementation. `tools/ref/chameleon_golden.json` is its output. The Kotlin domain must reproduce the golden file exactly (JVM unit test that reads the JSON from test resources).
- Never invent a number, threshold or rule that is not in `docs/LOGIC.md` or `content/`. If something is missing, STOP and ask.
- Content lives in `content/` at the repo root (copied into assets at build time by a Gradle task). It is generated in the studio chat and pasted in. Never hand-edit it; if it is wrong, report it.

## How a screen gets built (every time)
1. Read the PNG(s), the `.spec.txt` file(s) and the caption for that screen ID. List every element you will build.
2. Build it from design-system components only (`core/designsystem`). If a component is missing, add it there first.
3. UI text goes to `res/values/strings.xml` (exact copy from the spec). Data text comes from `content/`.
4. Add a Roborazzi screenshot test per frame; file name = the design frame name (e.g. `NN_frame-name`), 360×800 dp, 3× density, that frame's state.
5. Run `./gradlew :app:recordRoborazziDebug` then `python3 tools/design_compare.py <ID>` and read `build/design-compare/<frame>.png`.
6. Report the differences you can see, as a list. Fix what you can, then report the rest.
7. NEVER say a screen "matches", "looks identical", "pixel-perfect" or "verified". Only Simo approves, on a device.

## Code rules (clean from the first commit)
- Package by feature: `feature/<name>/{ui,state}` + shared `core/*` (`core/designsystem`, `core/domain`, `core/data`, `core/ads`, `core/audio`). A feature never imports another feature.
- UI: stateless composables take `UiState` + lambdas. One `ViewModel` per screen, `StateFlow<UiState>`. No business logic in composables.
- Domain logic is pure Kotlin in `core/domain`, unit-tested, no Android imports. Time comes from an injected `Clock`; randomness from an injected seed.
- DI: Hilt. Persistence: Room holds only the crickets ledger (amount, reason, timeMs). Earns and spends are ledger rows (earn: install +6, hunt_levels, hide, rewarded; spend: squint, unlock_speed, unlock_wallpaper), so a purchase is one atomic insert. Balance = SUM(amount), never below 0. Unlocked modes = HUNT + every unlock_* reason in the ledger. DataStore keeps L10 Progress without crickets and unlockedModes, plus Settings. Reset progress wipes the ledger and game progress, re-inserts install +6, and keeps onboarded = true, consent, Settings and ad pacing (sessions, runsSinceInterstitial, rewardedToday, rewardedDate, lastFullScreenAdAt). Navigation: Navigation Compose with type-safe `@Serializable` routes. Predictive back enabled.
- No magic numbers in UI: every dp, sp, colour, radius, duration comes from `ChameleonTheme` tokens.
- Currency (crickets) is a ledger (amount, reason, timeMs). Balance = sum of the ledger, never stored separately. Write ledger + the thing bought in one transaction.
- Every touch target ≥ 48 dp. The only exception: play-board tiles follow LOGIC L3 (tile + 3 dp each side, edge-to-edge grid, 41.75 dp at 8×8); every other touch target stays ≥ 48 dp. Every icon-only button has a contentDescription. Layouts survive font scale 1.3× and a 320 dp-wide phone.
- Strings: never hard-code UI text in Kotlin. Plurals via `plurals.xml`.
- Small commits, one screen or one concern each. Message starts with the screen ID or area, e.g. `06: memorize state`.

## Ads (exact rules — LOGIC wins if this summary is ever wrong)
- UMP consent runs before any ad request; `MobileAds.initialize()` only after `canRequestAds()`.
- Rewarded only after an explicit tap. Interstitial only at the natural end listed on LOGIC. One adaptive banner on one secondary screen only. App-open: cold start, session >= 3, only if the ad loaded less than 4 h ago; never when resuming mid-game.
- Never an ad over gameplay. Session = cold start or return after ≥ 30 min in background.
- Test ads are controlled by the gradle property `chameleon.useTestAds` (default true). Real IDs come from `local.properties` into BuildConfig, never from code or prompts. Simo never taps his own real ads.

## Sound and haptics
- `core/audio`: one SoundPool for SFX, one MediaPlayer/ExoPlayer-free looping player for music. Names in `docs/SOUND.md` = file names in `res/raw`. Respect the Sound/Music settings and ringer silent mode.
- Haptics through one `Haptics` service using `HapticFeedbackConstants` / `VibrationEffect` predefined effects only. All gated by the Haptics setting.

## Verification discipline
- Report real command output: exit codes, test counts, APK size in bytes. Never describe a result you did not run.
- Each phase ends with a STOP. Do not start the next phase until Simo says so.
- Before saying a phase is done: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` all exit 0, and the greps in the phase prompt pass.

## Commands
- Build: `./gradlew :app:assembleDebug`
- Unit tests (domain, golden, content validation): `./gradlew :app:testDebugUnitTest`
- Screenshots: `./gradlew :app:recordRoborazziDebug` → `app/build/outputs/roborazzi/`
- Compare to design: `python3 tools/design_compare.py [ID-prefix]` → `build/design-compare/`
- Reference model: `python3 tools/ref/chameleon_ref.py` (prints golden JSON)
- Release: `./gradlew :app:bundleRelease` (needs signing values in local.properties — ask Simo)
- `ksp.incremental=false` (gradle.properties) stays: with KSP 2.3.15, `kspDebugUnitTestKotlin` fails after code changes ("Number of loaded files in snapshots differs"); inter-module off alone did not stop it (Banana Brain P02). Revisit at the next DEPS pass.
- Colours: `python3 tools/gen_tokens.py` regenerates `Color.kt` + `colors.xml` from `design/tokens.json` and `tools/tokens/component_colors.json`; `--check` fails if they are stale.

## Build plan
Phases live in `prompts/`. Order and days: `docs/BUILD_PLAN.md`.

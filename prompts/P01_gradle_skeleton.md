# P01 — Gradle + skeleton + test tooling
Read CLAUDE.md fully first. Scope: build setup only, no screens.

Do:
1. Version catalog: Compose BOM (latest stable), Material 3, Navigation Compose (type-safe routes), Hilt + KSP, Room, DataStore, kotlinx.serialization, Glance, Google Mobile Ads + UMP (dependency only, not used yet), Roborazzi + Robolectric, JUnit 4, Turbine.
2. SDKs: minSdk 26, targetSdk 36, compileSdk 37. App on Java 17; unit tests on JDK 21 via toolchain (no absolute paths).
3. Gradle property `chameleon.useTestAds` (default true) → BuildConfig field. AdMob ids read from local.properties into BuildConfig with Google TEST ids as defaults.
4. Gradle task `copyContent`: repo-root `content/` → `app/src/main/assets/content/`, runs before `mergeDebugAssets`/`mergeReleaseAssets`.
5. Packages: `core/designsystem`, `core/domain`, `core/data`, `core/ads`, `core/audio`, `feature/` (empty). `@HiltAndroidApp` Application + one `MainActivity` (edge-to-edge, portrait).
6. One Roborazzi test of an empty screen at 360×800 dp 3× named `_smoke`; confirm `python3 tools/design_compare.py 00` runs (it may report "no screenshot").

Verify (paste real output):
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
./gradlew :app:recordRoborazziDebug ; ls app/build/outputs/roborazzi
grep -rn "ca-app-pub-" app/src | grep -v 3940256099942544   # expect: nothing
Commit on `phase/P01`. STOP.

# P02 — Design system
Read: design/TOKENS.md, design/tokens.json, design/DESIGN_HANDOFF.txt (Tokens + Components sections), design/boards/ (components + icons tiles).
Scope: `core/designsystem` only. No feature screens.

Do:
1. Copy `design/android/font/*.ttf` → `res/font/`. FontFamily objects in Type.kt. Type scale exactly from TOKENS.md (sp, weight, line height, tracking).
2. Generate `Color.kt` from design/tokens.json (a tiny Gradle/JVM script or a checked-in generator; no hand-typed hex). Spacing, radii, elevation (solid offsets, no blur where the board says so), motion (durations + easing curves) as token objects.
3. `ChameleonTheme` + CompositionLocals; M3 colorScheme mapped from tokens.
4. Copy `design/android/drawable/*.xml` → `res/drawable/`. Launcher: adaptive icon XML using ic_launcher_background/foreground/monochrome (mipmap-anydpi-v26). Splash via SplashScreen API with the design's splash colour.
5. Build every component on the Components board with all its states (default, pressed, disabled, loading, locked…). Each takes tokens only.
6. `ComponentsSheetTest` (Roborazzi): one tall image with every component state. Plus a resolution test: every drawable referenced in code exists, every font weight resolves to the right TTF (font weight regressions are silent — this test catches them).

Verify (paste real output):
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
grep -rnE "Color\(0x" app/src/main/java --include=*.kt | grep -v core/designsystem   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom" app/src/main   # expect: nothing
grep -rnE 'Text\("[A-Za-z]' app/src/main/java --include=*.kt   # expect: nothing (strings.xml only)
ls app/src/main/res/drawable | wc -l ; ls app/src/main/res/font
Report the components you built as a list + anything on the board you could not build. Commit `phase/P02`. STOP.

# P05 — App shell, audio, haptics
Read: CLAUDE.md, docs/SOUND.md, design screen 00 + its spec, the Back table on LOGIC.
Scope: shell only; every route shows a placeholder with its screen ID.

Do:
1. Splash (SplashScreen API) exactly as frame 00. Edge-to-edge, insets everywhere; top 32 dp / bottom 24 dp safe zones have no taps.
2. NavHost with every route from the design (type-safe). Bottom nav / top bars as the design shows. Predictive back on (`android:enableOnBackInvokedCallback="true"`) with the Back table behaviour stubbed per route.
3. `core/audio`: copy `design/android/raw/*.ogg` → `res/raw/`. SoundPool preload; `Sfx.play(name, rate)`; music player with loop, duck, pause on ON_STOP. Gated by settings + ringer mode.
4. `core/haptics`: tick / doubleTick / heavy using predefined effects; gated by setting.
5. Debug-only screen listing every sound with a play button (so Simo can hear them on the phone).

Verify:
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
./gradlew :app:recordRoborazziDebug && python3 tools/design_compare.py 00
ls app/src/main/res/raw | wc -l   # expect: 12 files
Simo checks on the phone: splash, back from every placeholder, every sound in the debug screen.
Commit `phase/P05`. STOP.

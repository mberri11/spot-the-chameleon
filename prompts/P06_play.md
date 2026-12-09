# P06 — Play: board, tiles, timer, lives, reveal, wrong tap, timer low, Squint
Read: CLAUDE.md "How a screen gets built", docs/LOGIC.md, and for each screen ID below its PNG in design/screens/, its .spec.txt in design/specs/, and its caption in design/screens-index.json.
Screens: 06,07,08,09,10,11,12
Scope: these screens + the components/domain they need. Nothing else.

Board: square, min(width, available height) − 32 dp, gap 6 dp, tile = (board − 6(n−1))/n, touch = tile + 3 dp each side. Only fill colour differs between tiles (texture identical). Colours come from makeBoard() — never computed in UI.
Add a debug route: play any level with a fixed seed, and a toggle that outlines the odd tile (debug builds only).

Do, per screen: list the elements → build from core/designsystem → strings to strings.xml → Roborazzi test per frame (file name = frame name) → design_compare → fix → report remaining differences.
Sounds + haptics exactly as each caption and docs/SOUND.md.

Verify (paste real output):
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
./gradlew :app:recordRoborazziDebug && python3 tools/design_compare.py 06 07 08 09 10 11 12
grep -rnE "Color\(0x" app/src/main/java --include=*.kt | grep -v core/designsystem   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom" app/src/main   # expect: nothing
grep -rnE 'Text\("[A-Za-z]' app/src/main/java --include=*.kt   # expect: nothing (strings.xml only)
Paste the REPORT.md table. Do not say anything "matches". Simo verifies on the phone.
Commit `phase/P06`. STOP.

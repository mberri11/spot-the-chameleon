# P12 — AdMob + UMP + every ad state
Read: CLAUDE.md "How a screen gets built", docs/LOGIC.md, and for each screen ID below its PNG in design/screens/, its .spec.txt in design/specs/, and its caption in design/screens-index.json.
Screens: 03,04,13b,25
Scope: these screens + the components/domain they need. Nothing else.

Do, per screen: list the elements → build from core/designsystem → strings to strings.xml → Roborazzi test per frame (file name = frame name) → design_compare → fix → report remaining differences.
Ads: `core/ads` with one `AdGate` that evaluates the P03 predicates (inject Clock). UMP: request consent info on every start; show the form when required; `MobileAds.initialize()` only after `canRequestAds()`. Privacy options entry point in Settings when required.
Formats + placements exactly as LOGIC. Rewarded: grant only in `onUserEarnedReward`; closed early or failed = nothing consumed. Preload after each show. Banner: adaptive anchored, one screen only.
Test ads only (`chameleon.useTestAds=true`). Unit-test AdGate against every LOGIC rule (first session, gaps, caps, mid-game resume).
Extra grep: grep -rn "ca-app-pub-" app/src | grep -v 3940256099942544   # expect: nothing
Sounds + haptics exactly as each caption and docs/SOUND.md.

Verify (paste real output):
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
./gradlew :app:recordRoborazziDebug && python3 tools/design_compare.py 03 04 13b 25
grep -rnE "Color\(0x" app/src/main/java --include=*.kt | grep -v core/designsystem   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom" app/src/main   # expect: nothing
grep -rnE 'Text\("[A-Za-z]' app/src/main/java --include=*.kt   # expect: nothing (strings.xml only)
Paste the REPORT.md table. Do not say anything "matches". Simo verifies on the phone.
Commit `phase/P12`. STOP.

# P03 — Pure domain + golden tests
Read: docs/LOGIC.md, content/*, tools/ref/*.py, tools/ref/chameleon_golden.json.
Scope: `core/domain` (pure Kotlin, no Android imports) + content loading in `core/data`. No UI.

Build: OKLab/OKLCh conversions, ΔE×100 on 8-bit-rounded hex, level table from content/levels.json (incl. channelScale + beyond-35 rule), makeBoard(rng, level), Today's Hide (SplitMix64(fnv1a64("hide-"+yyyymmdd)), board b uses level b+2), run state machine (L8) as a pure reducer, crickets rules (start 6, floor(cleared/2), +10 hide, +10 rewarded, Squint 3, Speed 40, Wallpaper 60), ad predicates (L6).

Tests:
1. `GoldenTest`: copy tools/ref/chameleon_golden.json to `app/src/test/resources/`; reproduce every value in it (same ids, same order, same numbers).
2. `ContentValidationTest`: load every file in `content/` with strict kotlinx.serialization (ignoreUnknownKeys = false) + semantic checks (every referenced id resolves, no orphans, counts as in content).
3. Reducer tests for every row of the state-machine table on LOGIC.

Verify (paste real output):
./gradlew :app:testDebugUnitTest ; echo EXIT=$?   # paste the test count
python3 tools/ref/chameleon_ref.py > /tmp/g.json && diff <(python3 -m json.tool /tmp/g.json) <(python3 -m json.tool tools/ref/chameleon_golden.json) && echo GOLDEN_UNCHANGED
grep -rn "import android" app/src/main/java/com/simobr/spotthechameleon/core/domain   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom|Math\.random" app/src/main   # expect: nothing
Commit `phase/P03`. STOP.

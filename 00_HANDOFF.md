# Spot the Chameleon — kit handoff

**What it is:** A colour-vision game. One tile on the board is a chameleon a tiny shade off. Find it before the timer ends. Every level the shade gets closer — measured in real OKLab ΔE, so "your eye" is a true number.
**Signature moment:** "Your eye: 1.6" — the smallest colour difference you have ever found, shown as a number and as a species card in the Field Guide.
**Package:** `com.simobr.spotthechameleon` · Kotlin + Compose + M3 · Android only · offline · AdMob only · rated 13+.
**Build:** ~24 working days in Claude Code. **Bottleneck:** Device tuning of the difficulty curve (colour looks different on every screen) + species content (17 more species, facts checked).

## What is in this kit
| Path | What |
|---|---|
| `CLAUDE.md` | Rules for Claude Code — goes to the repo root |
| `docs/BUILD_PLAN.md` | Phases, screens, days |
| `docs/LOGIC.md` | LOGIC board verbatim + kit decisions (source of truth) |
| `docs/SOUND.md` | Every sound → event, playback rules |
| `docs/CONTENT.md` | Content files, schema, what is still missing |
| `prompts/P00…` | One Claude Code prompt per phase, each ends with STOP |
| `content/` | Data JSON (repo root `content/`, copied into assets) |
| `design/screens/` + `design/specs/` | Every frame 1080×2400 + exact spec text |
| `design/DESIGN_HANDOFF.txt` | Full canvas text |
| `design/TOKENS.md`, `design/tokens.json` | Tokens |
| `design/android/drawable/` | Icons, illustrations, launcher layers (VectorDrawable) |
| `design/android/font/` | Static TTFs (DynaPuff 600 (display, numbers) + Albert Sans 400/500/600/700 (everything else)) + licences in `design/fonts_licences/` (OFL / Apache 2.0) |
| `design/android/raw/` | Sounds + music loop (OGG) |
| `design/svg/` | The cleaned SVG sources of every drawable |
| `design/boards/` | Full-canvas tiles (LOGIC, tokens, components, icons, store frames) |
| `design/source/` | Original Claude Design HTML |
| `design/store/play_store_icon_512.png` | Play icon |
| `tools/ref/` | Python reference model + golden JSON |
| `tools/design_compare.py` | Screenshot vs design report |
| `tools/sound/` | Synth + recipes for every sound |

## How to start (Simo)
1. Clone the `spot-the-chameleon` repo next to the other studio repos. The kit (`CLAUDE.md`, `docs/`, `prompts/`, `content/`, `design/`, `tools/`) is already in it.
2. Phone with USB debugging on: `adb devices` must list it. It is the device for every gate.
3. python3 + numpy: `sudo apt install -y python3-numpy` (for `tools/design_compare.py`, which also needs Pillow: `python3-pil`). Every tool is called with `python3`.
4. Open Claude Code in the repo and paste `prompts/P01_*.md`: Claude Code builds the Gradle project (wrapper + `app/` module) there. Roborazzi renders every screen at 360×800 dp, 3× in the JVM, so design compare needs no device.
5. Add to `local.properties` yourself (never in a prompt): signing values (`chameleon.storeFile/storePassword/keyAlias/keyPassword`) before release; AdMob app id + unit ids (`chameleon.admobAppId/bannerId/interstitialId/rewardedId/appOpenId/testDeviceIds`) before P12/P13.
6. One phase at a time; verify on the phone; then the next.

## Kit notes
- RNG: the board says SplittableRandom; the kit pins SplitMix64 (tools/ref/rng.py) because platform RNGs are not pinned across Android versions. Today's Hide seed = fnv1a64("hide-" + yyyymmdd).
- Level 12 (Chroma, 5.5) is still easy to see on the canvas. The curve is data: content/levels.json has channelScale (L/C/H). Tune on a real phone in the studio chat, regenerate golden, paste. Never tune inside Kotlin.
- Field Guide needs 17 more species (content/species.json has TODO slots). Each fact must be checked against the IUCN Red List — that is studio-chat work, not Claude Code.
- Every board ΔE is measured after 8-bit rounding; the golden file includes the 10 canvas fixtures from L4 and the reference reproduces all of them to 0.01.

# Spot the Chameleon — LOGIC (source of truth)

## Kit decisions (made while building this kit — they override the board where they touch it)
- Storage (overrides L5 "stored as Int in DataStore" and the crickets / unlockedModes fields of L10): Room holds only the crickets ledger (amount, reason, timeMs). Earns and spends are ledger rows (earn: install +6, hunt_levels, hide, rewarded, speed (L11); spend: squint, unlock_speed, unlock_wallpaper), so a purchase is one atomic insert. Balance = SUM(amount), never below 0. Unlocked modes = HUNT + every unlock_* reason in the ledger. DataStore keeps L10 Progress without crickets and unlockedModes, plus Settings.
- RNG: the board says SplittableRandom; the kit pins SplitMix64 (tools/ref/rng.py) because platform RNGs are not pinned across Android versions. Today's Hide seed = fnv1a64("hide-" + yyyymmdd).
- Level 12 (Chroma, 5.5) is still easy to see on the canvas. The curve is data: content/levels.json has channelScale (L/C/H). Tune on a real phone in the studio chat, regenerate golden, paste. Never tune inside Kotlin.
- Field Guide species (batch 2, P11): content/species.json version 3 (now 4) fills all 24 slots (no TODO_ slot left); 14 have factsChecked = true. Each fact must be checked against the IUCN Red List before P14 — that is studio-chat work, not Claude Code.
- Every board ΔE is measured after 8-bit rounding; the golden file includes the 10 canvas fixtures from L4 and the reference reproduces all of them to 0.01.
- Tongue overlay: the reveal draws art_tongue (226×90) BEHIND the species drawable; both 90 units tall, the species takes 182/226 of the width, left-aligned (art_tongue + art_pattern_bands reproduces art_mascot_tongue exactly). Built in P06.
- Pressed state: only the primary button darkens when pressed; every other pressable only scales.
- Pattern "none" uses the art_species_teal template.
- Bark tile texture: corner radius 20 % and stroke 11 % of the tile come from the source HTML (it rendered the design PNGs).
- Fonts are static TTFs in res/font; the TOKENS.md "downloadable" line is wrong.
- Hunt starts with 3 lives (screen 07 caption: "Lives: 2 of 3").
- App open's "never after an interstitial in the last 90 s" uses lastFullScreenAdAt (any full-screen ad): stricter, no new field.
- "Never during a board, Today's Hide, onboarding or any sheet" applies to interstitial and app open; a rewarded ad is always started by a tap.
- App open: cold start, session >= 3, only if the ad loaded less than 4 h ago.
- Session = cold start, or a return after >= 30 min in the background.
- Today's Hide uses the local date (the screen 16 caption "UTC date" is wrong).
- Colour maths uses StrictMath, so a board is the same colour on every phone.
- Later phases: Squint once per board P06, crickets payout around a second chance P07 (done); Today's Hide P08 (below).
- Best level (P07, Simo): bestLevel = the highest level reached ("Your best: level 19"). 14 shows when the run reached a higher level than bestLevel and cleared at least one level, or its eye is below bestEye (any eye beats none). The 14 caption's "levels cleared > stored best" read literally would miss a run that reaches exactly one level past the best.
- Run end (P07): at every Over, every drawn species whose L9 condition is met (best or this run's level; dailyTotal for hides) and not yet found is added to foundSpecies (a set, so never twice), queued for 15 lowest unlock first. Best level, best eye and the hunt_levels row are written once per run, when it is final: at once if Second chance is not offered, else when 13/14 is left without it; a Second chance taken writes nothing and the next Over decides.
- Branch (P07 review, design/svg/art_branch.svg): art_branch is drawn behind the species wherever the design has branch=true (05 Home, 15 sheet, 20 species detail): box left = species left − 26 u, width 264 u, top = species top, height 92 u, u = species width / 182. On 15 only the chameleon drops (250 ms overshoot); the branch does not move.
- Veiled is the starter (P07 review): in foundSpecies from install and after reset (and added at app start to a file from an earlier build), so sheet 15 never shows for it.
- 13/14 sit over the board they ended (Second chance returns to it); 15 is a sheet hosted by the screen under it (13/14, later 18), not a route.
- Species art panel tints (15, 19, 20, Home): content/species.json `tint` (version 3) is the source; the 7 per-species tint tokens in tools/tokens/component_colors.json are retired. A missing tint (art not from content) falls back to the unfound tint #ECEFDF.
- Today's Hide Day number (P08, Simo): Day 1 = the local date of the player's first hide (Progress.dailyFirstDate), Day N = days since then + 1, never below 1. Reset progress clears it.
- Today's Hide once a day (P08): the hide (date, board results, start time) is saved in Progress when 17 starts and after every board. A hide that was started is never started again: an unfinished one (app killed, or Leave) opens 18 with the boards played so far, and only then is a new date's hide offered. The hide keeps the date it started on, even across midnight. No check against a changed phone date.
- Today's Hide reward (P08): +10 on 18 (finish or leave), once per hide: the `hide` ledger row is inserted only if none exists since that hide's start time (one transaction). Streak, dailyTotal, dailyLastScore and the species check are written in the same Progress update that marks the hide finished.
- Today's Hide results (P08): boards not played after Leave count as missed (18's "Missed boards" lists them; the share squares are ⬜). Board 1 shows the 06 hint "Tap the chameleon"; boards 2–20 show "N found so far" (frame 17).
- Squint in Today's Hide (P08): allowed, same cost (caption 17). Its tile pick uses SplitMix64(fnv1a64("hide-" + yyyymmdd) + board), so it never changes the shared boards.
- 18 "Next hide in": minutes to the next local midnight, rounded up; "Today's Hide is ready" when 18 shows an earlier date's hide. The fanfare + success haptic play only on the open that finished the hide.
- Speed screens (P09, no frame): played on the 06 play screen with the header "Speed" and "Level k · n×n", whole seconds where the lives are and the timer bar for the run clock, no Squint button. The clock starts when the first board has dealt; later boards replace the found one at once (no deal-in). A wrong tap shows "Not that one. −2 s". Leave uses the Hunt leave dialog. 13/14 after Speed: "Found N in 60 s", stat label "found", no eye card or share, "Your best: N found" / "Previous best: N found" once speedBest > 0, Hunt again starts a new Speed run.
- Field Guide (P09): 24 cells from content/species.json, 12 per tab (Hunt / Today's Hide), lowest unlock first. A cell is found only when its id is in foundSpecies: only a found cell opens 20 and can be equipped; any other cell shows a snackbar with its condition. Hunt cells say "Level N" (found) or "Reach level N"; Today's Hide cells say "N hides", except the first not-found one before its count, which says "K more hide(s)" (source dailySlots). The counter is found / 24.
- Species detail (P09): the facts are content's range and size as written; "Found" says "Reached level N" (Hunt) or "Finished N Today's Hide(s)" (Hide, no frame). Equip writes Progress.equipped (tick); "Equipped" is the tonal button, not tappable.
- Crickets sheet (P09): 21 when a rewarded video can be shown (consent, loaded, under the daily cap), otherwise the 25 state: "No videos right now" + "Watch · unavailable", or at the cap "You’ve watched 5 today. More tomorrow." + "Watch · 0 of 5 left today". The 25 frame's "CAP REACHED VARIANT" card is a design note, not UI. Until P12 no ad ever loads, so the app always shows the 25 state.
- Locked sheet 22 (P09): Speed only. Unlock goes through the P04 spend (one unlock_speed row in one transaction, refused when owned or short), then a success haptic, the sheet slides down and the app goes to 05. "Watch a video · +10" stays disabled until P12. Sheets 21/22 are dialog destinations hosting the kit's bottom sheet (one scrim).
- Debug crickets (P09, Simo): debug builds have "+10 crickets (debug)" at the top of the route list (.debug.RouteListActivity). It inserts a ledger row with reason "debug", defined only in the debug source set: main code skips unknown reasons everywhere except the SUM, so the row adds to the balance and nothing else. Release builds contain no code that writes it.
- Nav bar (P09 fixes, Simo): 88 dp as drawn on the design (the system navigation inset is added below it on phones), one custom bar shared by every tab screen. The 26 caption's "M3 NavigationBar, 80 dp" is superseded.
- Home 05 (P10): Hunt and Speed chips only. Speed locked → sheet 22, owned → selectable; START HUNTING starts the selected mode. The best line reads "Best: level N · your eye X" and is hidden before the first run. The crickets chip is the ledger SUM. The chameleon on the branch is Progress.equipped (veiled if none). The Today's Hide card shows Day N; "done" = a hide was started today (an abandoned hide counts, L8 one try a day). When done, the subtitle is the day's score "N / 20" (the 24 widget copy) and the Play pill is hidden. The Field Guide card shows found / 24 and the 4 most recently found species, newest first (the design sample: Parson's, flap-necked, micra, carpet); fewer found → empty slots on the not-found tint. At 320 dp and font 1.3× the Today's Hide card wraps its Play pill under the text (26). The chameleon's idle motion (eye turret, tail curl) is not built: the art has no separate parts.
- Settings 23 (P10): Sound, Haptics, Colour-vision friendly and Brightness boost write the DataStore Settings. Brightness boost sets the window brightness to full on the play screens (06–12, 17) while on and restores it on leave. Reset progress = the P04 reset behind its confirm (keeps ad pacing, consent, settings, veiled found). The Privacy & consent row is shown only when UMP says privacy options are required (always hidden until P12). The privacy policy opens https://simobr-studio.github.io/spotthechameleon/privacy/ in a Custom Tab. About is a dialog with no design: app name, version (BuildConfig), the font credit, a support-email row and "Font licences" (both OFL texts shipped in assets). The support email is the string resource support_email; it holds TODO_EMAIL until Simo provides the address, and ReleaseGateTest (enabled in P14) fails while any TODO_ is in res/values.
- Colour-vision friendly (Simo, P10 fixes; caption 23 "boards use lightness only; blend values unchanged"): with Settings.cvdFriendly on, every board (Hunt, Speed, Today's Hide, the tutorial) shifts L only, with the blend the drawn channel gives. The channel and sign draws consume the RNG as without cvd; the RNG ends where the non-cvd board leaves it and oddIndex is the non-cvd board's (made on a copy), so the chameleon's tile and every later board never move. Only the colours come from the L-only attempt loop. A board whose drawn channel is already L is identical. Golden: huntSeed42_cvd, todaysHide_cvd.
- Species names (P10 fixes): Hyphens.Auto wherever a species name is drawn (15, 19, 20; Home 05 draws no names).
- Splash 00 (P11): the splash stays until the first DataStore reads (Settings, then Progress for onboarded); no fixed delay. Frame 00 is a Compose drawing of the splash (the JVM cannot render the system window).
- Onboarding 01 / 02 (P11, Simo): first launch (Progress.onboarded = false) → 01 → 02 → 05; onboarded → 05. onboarded = true on 02 Next and on Skip (01 or 02); reset progress keeps it. Until P12 builds 03, Next and Skip go straight to 05 (03 will sit between them). Back: 02 → 01, 01 leaves the app. Onboarding.active (= not onboarded) is the flow P12's ad gate reads (no app open or interstitial during onboarding).
- Tutorial board (P11): Hunt level 3 (caption 01) from SplitMix64(fnv1a64("tutorial")), following cvdFriendly; tools/ref tutorial_board, golden tutorial / tutorial_cvd. "Same board, new layout" (02 Back): the same colours, the chameleon moved to another tile drawn from the same rng (k = nextInt(n² − 1), skipping the old tile). The design's hand-picked board (#83B755 / #51811A at tile 8) is a canvas sample. It never writes Room (no runs, crickets, species or Today's Hide) and shows no ads.
- Tutorial timing (P11): "It hid for X s" = from the moment 01's tiles are in to the tap, one decimal. "Show me" also opens 02 with the time so far (the caption gives no other copy for it). The reveal, its pop + tongue flick and the double tick play once, on 02 (01's "correct" feedback is the same event). The 02 swatches are the L4 pairs for levels 1, 12 and 22 (tokens); their labels read the blends from content/levels.json.
- Settings has no "How to play" row (spec 23), so 02 has no replay entry.

## Open
- Wallpaper Hunt is cut from v1 (Simo, P09): there is no design for choosing a colour family or saving a wallpaper. Home shows the Hunt and Speed chips only; the unlock_wallpaper ledger reason stays unused; sheet 22 only ever shows Speed. Speed's rules are L11 below.

## The LOGIC board, verbatim from the design
```
LOGIC
Rules, tables, state machines, data
L1 · DIFFICULTY CURVE (HUNT)
Blend = ΔE in OKLab × 100 between base and chameleon tile. Levels 1–20 are a fixed table; 21–25 drop 0.2 per level; 26+ drop 0.05 per level, floor 1.0. Tile = (328 − 6·(n−1)) ÷ n dp at 360 dp width.
LVL
GRID
BLEND
TIME
CHANNEL
HABITAT
TILE dp
1
2×2
24
15 s
L
Leaf
161.0
2
2×2
20
15 s
L
Leaf
161.0
3
3×3
17
15 s
L
Leaf
105.3
4
3×3
15
15 s
L
Leaf
105.3
5
3×3
13
15 s
L
Leaf
105.3
6
4×4
11.5
15 s
L
Leaf
77.5
7
4×4
10
15 s
L
Leaf
77.5
8
4×4
9
15 s
L
Leaf
77.5
9
5×5
8
12 s
L or C
Bark
60.8
10
5×5
7
12 s
L or C
Bark
60.8
11
5×5
6.2
12 s
L or C
Bark
60.8
12
5×5
5.5
12 s
L or C
Bark
60.8
13
6×6
5
12 s
L or C
Bark
49.7
14
6×6
4.5
12 s
L or C
Bark
49.7
15
6×6
4.1
12 s
L or C
Bark
49.7
16
6×6
3.7
12 s
L or C
Bark
49.7
17
7×7
3.4
10 s
L, C or H
Blossom
41.7
18
7×7
3.1
10 s
L, C or H
Blossom
41.7
19
7×7
2.8
10 s
L, C or H
Blossom
41.7
20
7×7
2.6
10 s
L, C or H
Blossom
41.7
21
8×8
2.4
10 s
L, C or H
Blossom
35.8
22
8×8
2.2
10 s
L, C or H
Blossom
35.8
23
8×8
2
10 s
L, C or H
Blossom
35.8
24
8×8
1.8
10 s
L, C or H
Blossom
35.8
25
8×8
1.6
10 s
L, C or H
Blossom
35.8
26
8×8
1.4
10 s
L, C or H
Blossom
35.8
27
8×8
1.35
10 s
L, C or H
Blossom
35.8
28
8×8
1.3
10 s
L, C or H
Blossom
35.8
29
8×8
1.25
10 s
L, C or H
Blossom
35.8
30
8×8
1.2
10 s
L, C or H
Blossom
35.8
31
8×8
1.15
10 s
L, C or H
Blossom
35.8
32
8×8
1.1
10 s
L, C or H
Blossom
35.8
33
8×8
1.05
10 s
L, C or H
Blossom
35.8
34
8×8
1
10 s
L, C or H
Blossom
35.8
35
8×8
1
10 s
L, C or H
Blossom
35.8
Beyond 35: 8×8, 10 s, blend stays 1.0, all channels, Blossom. Level 26 onward is the endgame; the board never grows past 8×8.
L2 · BOARD GENERATION
base = OKLCh(L, C, h) per habitat:
  Leaf    L 0.58–0.76  C 0.11–0.15  h 115–145
  Bark    L 0.58–0.70  C 0.05–0.10  h 45–85
  Blossom L 0.66–0.78  C 0.09–0.13  h 290–360, 0–30
d = blend / 100
channel L: odd = (L ± d, C, h)
channel C: odd = (L, C ± d, h)
channel H: odd = (L, C, h ± 2·asin(d / 2C))
if odd out of sRGB gamut → flip the sign
sc-camel-odd-index = rng.nextInt(n·n)
verify: ΔE_OKLab(hex(base), hex(odd)) within ±0.15 of blend after 8-bit rounding, else re-roll base
Texture and tile shape are identical on every tile, including the chameleon. Only fill colour differs.
L3 · GRID GEOMETRY
GRID
TILE @ 360 dp
TILE @ 320 dp
2×2
161.00
141.00
3×3
105.33
92.00
4×4
77.50
67.50
5×5
60.80
52.80
6×6
49.67
43.00
7×7
41.71
36.00
8×8
35.75
30.75
Gap 6 dp. Touch target = tile + 3 dp each side. Board = min(width, height-available) − 32 dp, always square.
L4 · EXAMPLE BOARDS (EXACT VALUES USED ON THIS CANVAS)
SCREEN
LVL
GRID
BLEND
CHANNEL
DIRECTION
HABITAT
BASE
CHAMELEON
ΔE
OKLAB (BASE / CHAMELEON)
02 (swatch)
1
2×2
24
Lightness
lighter
Leaf
#4D8C3E
#96D987
24.14
L 0.579 · a -0.099 · b 0.083
L 0.821 · a -0.100 · b 0.084
01, 02
3
3×3
17
Lightness
darker
Leaf
#83B755
#51811A
17.26
L 0.721 · a -0.094 · b 0.104
L 0.549 · a -0.093 · b 0.104
06
4
3×3
15
Lightness
lighter
Leaf
#759322
#A2C358
15.13
L 0.619 · a -0.078 · b 0.116
L 0.770 · a -0.078 · b 0.116
10
9
5×5
8
Lightness
darker
Bark
#AE8B63
#95734B
8.05
L 0.660 · a 0.024 · b 0.065
L 0.580 · a 0.024 · b 0.066
07, 09, 02 (swatch)
12
5×5
5.5
Chroma
less chroma
Bark
#AF784E
#978172
5.49
L 0.620 · a 0.048 · b 0.076
L 0.619 · a 0.019 · b 0.029
12
14
6×6
4.5
Lightness
lighter
Bark
#937D57
#A18A64
4.42
L 0.601 · a 0.010 · b 0.059
L 0.645 · a 0.010 · b 0.059
17 (board 14 = level 16)
16
6×6
3.7
Chroma
more chroma
Bark
#BD8C73
#CE835C
3.74
L 0.681 · a 0.047 · b 0.052
L 0.680 · a 0.072 · b 0.079
11
17
7×7
3.4
Hue
hue +
Blossom
#D67EA9
#DD7D92
3.49
L 0.700 · a 0.118 · b -0.021
L 0.700 · a 0.120 · b 0.014
Store 1
20
7×7
2.6
Lightness
darker
Blossom
#E39191
#DA8989
2.62
L 0.740 · a 0.094 · b 0.034
L 0.714 · a 0.094 · b 0.034
08, Store 2, 02 (swatch)
22
8×8
2.2
Hue
hue +
Blossom
#B593DC
#C08FD3
2.13
L 0.721 · a 0.063 · b -0.090
L 0.721 · a 0.079 · b -0.076
ΔE is measured from the rounded hex values, so it is what a phone actually displays. Use these rows as unit-test fixtures for the generator.
L5 · ECONOMY (CRICKETS)
EARN
Every 2 levels cleared in a Hunt run, floor(cleared ÷ 2)
+1 each
Finish Today’s Hide (any score)
+10
Rewarded video from the crickets sheet
+10
SPEND
Squint (once per board)
3
Unlock Speed mode
40
Unlock Wallpaper Hunt
60
New install starts with 6 crickets (two Squints). Balance never goes below 0; it is stored as Int in DataStore.
Resolved contradiction 1. The brief listed the crickets-sheet video payout as both +5 and +10. This handoff uses +10 everywhere (21, 22, store copy).
L6 · ADS
Consent first. No ad request until UMP canRequestAds() is true (03 → 04).
Rewarded. Crickets +10, or Second chance. Shared cap 5 per local day. Preload after each show.
Interstitial. Only after 13 / 14 on Hunt again or Home. Needs: session ≥ 2, ≥ 3 runs since last, ≥ 90 s since any full-screen ad, no second chance this run.
App open. Cold start from session 3, only if loaded within 4 h and splash is still showing; never after an interstitial in the last 90 s.
Never during a board, Today’s Hide, onboarding, or any sheet.
L7 · TODAY’S HIDE
seed  = yyyymmdd of the local date (Int)
rng   = SplittableRandom(seed)    // same on every device
board b (1…20) uses Hunt level (b + 2)
time  = 12 s every board, no lives
score = boards found (0–20)
reward = +10 crickets on finish or leave
streak += 1 if yesterday played, else = 1
species unlock at hides 3, 6, 9 … 36
Resolved contradiction 2. The brief said Today’s Hide both updates and does not update “your eye”. Here it does not: “your eye” and best level come only from Hunt, so the daily stays a fair same-for-everyone score.
L8 · RUN STATE MACHINE
Dealing ──tiles in──▶ Playing
Playing ──tap odd──▶ Revealing (1.1 s) ──▶ Dealing(level+1)
Playing ──tap wrong──▶ lives−1 ─┬─ lives>0 ▶ Playing
                                 └─ lives=0 ▶ Over
Playing ──timeout──▶ lives−1, reveal ─┬─ ▶ Dealing(same level)
                                       └─ ▶ Over
Playing ──back/✕──▶ Paused ─┬─ Keep ▶ Playing
                             └─ Leave ▶ Over
Playing ──ON_PAUSE──▶ Paused (timer frozen)
Over ──second chance reward──▶ Dealing(same, lives=1)
Over ──Hunt again/Home──▶ [Interstitial?] ▶ target
L9 · FIELD GUIDE DATA (DRAWN SPECIES)
Panther chameleon · Furcifer pardalis
Northern & eastern Madagascar · Up to 50 cm · Hunt · level 6
body #2F9ED0 · accent #FF7A3D · belly #9FE0F0 · bands
Veiled chameleon · Chamaeleo calyptratus
Yemen & south-west Saudi Arabia · Up to 60 cm · Hunt · level 3
body #47B04B · accent #F2C53D · belly #BFE58A · bands
Jackson’s chameleon · Trioceros jacksonii
Kenya & Tanzania · Up to 38 cm · Hunt · level 9
body #2FB36E · accent #B8E05A · belly #CFF0A0 · none
Carpet chameleon · Furcifer lateralis
Madagascar · Up to 25 cm · Hunt · level 12
body #7FAE4A · accent #F3E2A0 · belly #E9D27A · spots
Flap-necked chameleon · Chamaeleo dilepis
Sub-Saharan Africa · Up to 35 cm · Hunt · level 15
body #6FB341 · accent #F5E07A · belly #CDE89A · none
Parson’s chameleon · Calumma parsonii
Eastern Madagascar · Up to 68 cm · Hunt · level 18
body #3FA392 · accent #F0B43C · belly #A8DCCB · none
Leaf chameleon · Brookesia micra
Nosy Hara, Madagascar · Up to 3 cm · Today’s Hide · 3 hides
body #9A7448 · accent #F08A3C · belly #C9A57A · speckle
24 slots: 12 Hunt (every 3 levels), 12 Today’s Hide (every 3 hides). Remaining 17 species are drawn with the same template (body / accent / belly / pattern); facts must be checked against IUCN Red List before ship.
L10 · SAVED STATE (DATASTORE / PROTO)
data class Progress(
  val bestLevel: Int = 0,
  val bestEye: Float? = null,        // smallest blend found
  val crickets: Int = 6,
  val foundSpecies: Set<String> = emptySet(),
  val equipped: String = "veiled",
  val unlockedModes: Set<Mode> = setOf(Mode.HUNT),
  val dailyLastDate: LocalDate? = null,
  val dailyLastScore: Int? = null,
  val dailyStreak: Int = 0,
  val dailyTotal: Int = 0,
  val rewardedToday: Int = 0,
  val rewardedDate: LocalDate? = null,
  val sessions: Int = 0,
  val runsSinceInterstitial: Int = 0,
  val lastFullScreenAdAt: Long = 0,
  val onboarded: Boolean = false,
)
data class Settings(sound, haptics, cvdFriendly,
  brightnessBoost: Boolean)
```

## L11 · SPEED (Simo, P09 — not on the design board)
```
unlock    = 40 crickets (L5), sheet 22
clock     = 60 s total, one clock for the whole run
board k   = Hunt level k (k = 1, 2, 3 …)
lives     = none
find      → the next board is dealt at once
wrong tap → −2 s (the clock never goes below 0)
Squint    = not available
second chance = none
score     = boards found
speedBest in Progress (best score)
crickets  = floor(found ÷ 2), ledger reason "speed"
ads       = the normal run-end interstitial rules (L6)
species   = unlock only from Hunt and Today’s Hide, never from Speed
run over  = 13 / 14 with Speed copy: "Found N in 60 s", best = speedBest
```

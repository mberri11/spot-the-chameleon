# Sound — Spot the Chameleon

All audio is synthesized from code (`tools/sound/make_sounds.py`, numpy) — the studio owns every sample, no licences, no attribution.
Files are in `design/android/raw/` (OGG Vorbis, 44.1 kHz mono). Copy them to `app/src/main/res/raw/` unchanged.
Re-generate (deterministic): `python3 tools/sound/make_sounds.py chameleon design/android/raw`.

## Map (event → file)
| File | When | Notes |
|---|---|---|
| `sfx_tap_ui` | UI buttons |  |
| `sfx_pop_tongue` | found it: reveal (09) and Today's Hide hit | double tick |
| `sfx_thud_soft` | wrong tap (10) | heavy click |
| `sfx_tick` | timer, each whole second in the last 3 s | tick |
| `sfx_tick_high` | timer at 1 s |  |
| `sfx_whoosh` | new board deals in |  |
| `sfx_squint` | Squint power-up activates (12) |  |
| `sfx_sting_down` | run over (13) | long soft buzz |
| `sfx_fanfare` | new best (14), Today's Hide result fill | success pattern |
| `sfx_chime` | new species found sheet (15) | double tick |
| `sfx_cricket` | crickets received (+ ledger) | double tick |
| `music_jungle_ambience` | every screen, onboarding included; loops | ducked ×0.5 on play screens; pauses while a full-screen ad is shown (13b); off with Sound |

## Rules
- SFX: one `SoundPool` (maxStreams 6, USAGE_GAME), all files preloaded in `core/audio` at app start. Pitch variation = SoundPool `rate`, never extra files.
- Music: one looping player (`MediaPlayer` with `isLooping = true`, or `SoundPool` loop for ≤ 5 s loops). Loops are cut to bar length and crossfaded at the seam. Pause on `ON_STOP`, while any full-screen ad is showing, and when the setting is off.
- Volumes: SFX 1.0, music 0.35, ambience loops as noted. Duck music −6 dB (×0.5) on the play screens (06–12, 17).
- Respect ringer silent/vibrate mode for SFX; the Sound / Music switches gate everything.
- Haptics are listed on the LOGIC board; play the haptic and the sound from the same event, never from two places.

## Swapping a sound later
Change the recipe in `make_sounds.py` in the studio chat, regenerate, replace the one file. File names never change.

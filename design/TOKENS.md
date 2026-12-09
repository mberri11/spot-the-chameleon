# chameleon — tokens (verbatim from the design Tokens board, lines 976-1069)

```
TOKENS
Colour, type, shape, spacing, motion
Jungle
#1F7A4D
Primary, headers, buttons
Jungle dark
#155C39
Pressed, button shadow
Leaf
#A7D94A
Selected chip, nav pill
Leaf deep
#7DBB2E
Icon ring, accents
Leaf tint
#E4F3C4
Tonal button, success toast
Sun
#FFC83D
Crickets, rewards, daily
Sun soft
#FFF3CC
Reward card
Tongue
#FF4F8B
Lives, low timer
Tongue text
#C2185B
Low-timer number (5.9:1)
Ink
#10261A
Text, dark surfaces
Ink 2
#3F5246
Secondary text
Ink 3
#5A6B5F
Disabled text
Outline
#6B7A6F
Chip / switch outline
Surface
#F6F7EE
App background
Card
#FFFFFF
Cards, sheets
Play panel
#E9E5DA
Board backdrop (neutral)
Nav
#E9EEDC
Navigation bar
Error
#B3261E
Reset progress
TYPE (sp)
display · DynaPuff 600 · 32/38
Run over
headline · DynaPuff 600 · 28/34
Parson’s chameleon
title · DynaPuff 600 · 20/26
Level 12
button · DynaPuff 600 · 20/24 +0.5
START HUNTING
label · Albert Sans 600 · 16/22
Today’s Hide · Day 41
body · Albert Sans 400 · 15/22
Find it before time runs out.
caption · Albert Sans 500 · 12/16
levels cleared
Numbers in timers and counters use tabular figures. Bundle both fonts as downloadable Google Fonts (res/font, provider certs).
SHAPE · SPACING · MOTION · HAPTICS
radius.sm 8 (chips)
radius.md 14–16 (rows, icons)
radius.lg 20 (cards)
radius.xl 28 (sheets, header)
radius.full (buttons)
tile = 22% of tile size
space 4 · 8 · 12 · 16 · 20 · 24
screen margin 16 (cards) / 24 (text)
safe top 32, safe bottom 24
min touch 48 × 48
emphasized decel 0.05,0.7,0.1,1
emphasized accel 0.3,0,0.8,0.15
standard 0.2,0,0,1
overshoot 0.34,1.56,0.64,1
short 200 · medium 300 · long 500
tick = CLOCK_TICK
double tick = CONFIRM
heavy = REJECT
success = tick·tick·heavy
all off when Haptics off
reduced motion: no confetti, no shake
```

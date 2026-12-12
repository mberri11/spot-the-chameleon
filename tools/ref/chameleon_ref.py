"""Spot the Chameleon — reference colour model + board generator. Kotlin must match golden.json.
OKLab per Björn Ottosson. Blend = ΔE_OKLab × 100, measured AFTER 8-bit rounding (what the phone shows).
Today's Hide RNG: the design said java.util.SplittableRandom; the kit pins SplitMix64 instead (same core,
but nextInt/nextDouble are pinned here, not left to the platform). Seed = fnv1a64("hide-" + yyyymmdd).
Run: python chameleon_ref.py > golden.json
"""
import json, math
from rng import fnv1a64, SplitMix64

import os
_HERE = os.path.dirname(os.path.abspath(__file__))
_CFG = json.load(open(os.path.join(_HERE, '..', '..', 'content', 'levels.json')))   # repo: tools/ref/ -> content/
LEVELS = _CFG['levels']
SCALE = _CFG.get('channelScale', {'L': 1.0, 'C': 1.0, 'H': 1.0})

def level_row(level):
    if level <= len(LEVELS): return LEVELS[level - 1]
    r = dict(LEVELS[-1]); r['level'] = level; r['blend'] = 1.0; return r

# ---------------- colour ----------------
def srgb_to_lin(c):
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
def lin_to_srgb(c):
    return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055

def lin_to_oklab(r, g, b):
    l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
    l, m, s = [math.copysign(abs(v) ** (1 / 3), v) for v in (l, m, s)]
    return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)

def oklab_to_lin(L, a, b):
    l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
    m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
    s = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
    return (4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)

def lch_to_lab(L, C, h_deg):
    h = math.radians(h_deg); return L, C * math.cos(h), C * math.sin(h)

def in_gamut(rgb, eps=1e-6): return all(-eps <= c <= 1 + eps for c in rgb)

def lab_to_hex(lab):
    r, g, b = [max(0.0, min(1.0, lin_to_srgb(c))) for c in oklab_to_lin(*lab)]
    return '#%02X%02X%02X' % tuple(int(round(c * 255)) for c in (r, g, b))

def hex_to_lab(hx):
    r, g, b = [int(hx[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return lin_to_oklab(*[srgb_to_lin(c) for c in (r, g, b)])

def delta_e100(h1, h2):
    a, b = hex_to_lab(h1), hex_to_lab(h2)
    return 100 * math.sqrt(sum((x - y) ** 2 for x, y in zip(a, b)))

# ---------------- board ----------------
HABITAT = {'Leaf': ((0.58, 0.76), (0.11, 0.15), [(115, 145)]),
           'Bark': ((0.58, 0.70), (0.05, 0.10), [(45, 85)]),
           'Blossom': ((0.66, 0.78), (0.09, 0.13), [(290, 360), (0, 30)])}
CHANNELS = {'L': ['L'], 'L or C': ['L', 'C'], 'L, C or H': ['L', 'C', 'H']}

def uni(rng, lo, hi): return lo + (hi - lo) * rng.next_double()

def pick_hue(rng, ranges):
    total = sum(b - a for a, b in ranges); u = rng.next_double() * total
    for a, b in ranges:
        if u < b - a: return (a + u) % 360
        u -= b - a
    return ranges[-1][1] % 360

def make_board(rng, level, cvd=False):
    """cvd (Settings.cvdFriendly, P10 fixes): the shifted channel is always L, with the blend the drawn
    channel gives. The channel and sign draws consume the RNG as without cvd. So that the chameleon's
    position and every later board never move, the RNG ends where the non-cvd board leaves it and
    oddIndex is the non-cvd board's (computed on a copy of the RNG); only the colours come from the
    L-only attempt loop. A board whose drawn channel is already L is identical with cvd on or off."""
    if cvd:
        twin = SplitMix64(0); twin.s = rng.s
        ref = make_board(twin, level)
        if ref['channel'] == 'L':
            rng.s = twin.s; return ref
        b = _make_board(rng, level, force_l=True)
        b['oddIndex'] = ref['oddIndex']; rng.s = twin.s
        return b
    return _make_board(rng, level)

def _make_board(rng, level, force_l=False):
    row = level_row(level); n = row['grid']
    (L0, L1), (C0, C1), hues = HABITAT[row['habitat']]
    channel = CHANNELS[row['channels']][rng.next_int(len(CHANNELS[row['channels']]))]
    sign = 1 if rng.next_int(2) == 0 else -1
    blend = row['blend'] * SCALE[channel]; d = blend / 100
    if force_l: channel = 'L'
    for attempt in range(64):
        L, C, h = uni(rng, L0, L1), uni(rng, C0, C1), pick_hue(rng, hues)
        base = lch_to_lab(L, C, h)
        if not in_gamut(oklab_to_lin(*base)): continue
        for s in (sign, -sign):
            if channel == 'L': odd = lch_to_lab(L + s * d, C, h)
            elif channel == 'C': odd = lch_to_lab(L, C + s * d, h)
            else: odd = lch_to_lab(L, C, h + s * math.degrees(2 * math.asin(min(1.0, d / (2 * C)))))
            if in_gamut(oklab_to_lin(*odd)): break
        else:
            continue
        bh, oh = lab_to_hex(base), lab_to_hex(odd)
        if abs(delta_e100(bh, oh) - blend) <= 0.15:
            return {'level': level, 'grid': n, 'blend': blend, 'channel': channel, 'direction': s,
                    'base': bh, 'odd': oh, 'deltaE': round(delta_e100(bh, oh), 3),
                    'oddIndex': rng.next_int(n * n), 'timeS': row['timeS'], 'attempts': attempt + 1}
    raise RuntimeError('no board after 64 attempts')

def todays_hide(yyyymmdd: int, cvd=False):
    rng = SplitMix64(fnv1a64('hide-%d' % yyyymmdd))
    return [make_board(rng, b + 2, cvd) for b in range(1, 21)]

TUTORIAL_LEVEL = 3          # caption 01: level 3 difficulty (3x3, blend 17, lightness, Leaf)
TUTORIAL_SEED = fnv1a64('tutorial')

def tutorial_board(layout=0, cvd=False):
    """01/02 tutorial (P11): one fixed board; layout k > 0 (02 Back -> 01, "same board, new layout")
    keeps the colours and moves the chameleon to another tile, drawn from the same RNG."""
    rng = SplitMix64(TUTORIAL_SEED)
    b = make_board(rng, TUTORIAL_LEVEL, cvd); n = b['grid']; idx = b['oddIndex']
    for _ in range(layout):
        j = rng.next_int(n * n - 1); idx = j + 1 if j >= idx else j
    b = dict(b); b['oddIndex'] = idx
    return b

def tile_dp(n, width=360):
    return (width - 32 - 6 * (n - 1)) / n

CANVAS_FIXTURES = [  # L4 rows: (base, odd, ΔE shown on canvas)
    ('#4D8C3E', '#96D987', 24.14), ('#83B755', '#51811A', 17.26), ('#759322', '#A2C358', 15.13),
    ('#AE8B63', '#95734B', 8.05), ('#AF784E', '#978172', 5.49), ('#937D57', '#A18A64', 4.42),
    ('#BD8C73', '#CE835C', 3.74), ('#D67EA9', '#DD7D92', 3.49), ('#E39191', '#DA8989', 2.62),
    ('#B593DC', '#C08FD3', 2.13)]

def golden():
    # New cases go first, so every existing line of the golden file stays byte-identical.
    r = SplitMix64(42)
    g = {'tutorial': [tutorial_board(k) for k in range(4)],
         'tutorial_cvd': [tutorial_board(k, cvd=True) for k in range(4)],
         'huntSeed42_cvd': [make_board(r, lv, cvd=True) for lv in (1, 6, 12, 17, 25, 34, 40)],
         'todaysHide_cvd': {str(d): todays_hide(d, cvd=True) for d in (20261203, 20270101)}}
    g.update({'canvasFixtures': [{'base': b, 'odd': o, 'canvas': e, 'ref': round(delta_e100(b, o), 2)} for b, o, e in CANVAS_FIXTURES],
         'tileDp360': {n: round(tile_dp(n), 2) for n in range(2, 9)},
         'tileDp320': {n: round(tile_dp(n, 320), 2) for n in range(2, 9)},
         'todaysHide': {str(d): todays_hide(d) for d in (20261203, 20270101)},
         'huntSeed42': []})
    r = SplitMix64(42); g['huntSeed42'] = [make_board(r, lv) for lv in (1, 6, 12, 17, 25, 34, 40)]
    return g

if __name__ == '__main__':
    print(json.dumps(golden(), indent=1))

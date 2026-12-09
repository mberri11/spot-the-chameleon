"""Generate every SFX + the music loop for one app. Deterministic (fixed seed).
usage: python make_sounds.py <banana|chameleon|neon|pencil> <out_dir>
Output: OGG Vorbis files named exactly as res/raw expects (lowercase, a-z0-9_).
"""
import sys, os
import numpy as np
from synth import *

def chord(fn, notes, d, **kw):
    return sum(fn(midi(n), d, **kw) for n in notes)

def arp(fn, notes, step, d_each, tail=0.6, **kw):
    total = step * len(notes) + d_each + tail
    return mix(total, *[(fn(midi(n), d_each, **kw), i * step) for i, n in enumerate(notes)])

def whoosh(d, f0, f1, q=3):
    n = int(SR * d); x = noise(d); out = np.zeros(n)
    fs = np.geomspace(f0, f1, 8)
    seg = n // 8
    for i, f in enumerate(fs):
        s = slice(i * seg, n if i == 7 else (i + 1) * seg)
        out[s] = filt(x, 'bp', (f * 0.7, f * 1.4))[s]
    return out * np.sin(np.linspace(0, np.pi, n)) ** 1.5

def squeak(f0, f1, d, vib=0.0):
    f = sweep(f0, f1, d, 0.7)
    if vib: f = f * (1 + vib * np.sin(2 * np.pi * 28 * t_(d)))
    x = sine(f, d) + 0.3 * sine(f * 2, d)
    return x * adsr(len(x), 0.01, 0.04, 0.8, 0.04)

# ======================================================================
def banana():
    S = {}
    S['sfx_tap_ui'] = add(log_drum(midi(84), 0.08), 0.3 * hat(0.02))
    S['sfx_deal'] = mix(0.5, *[(marimba(midi(72 + (i % 3) * 2), 0.12, 0.6) * 0.5, i * 0.035) for i in range(8)])
    S['sfx_blitz_hide'] = add(whoosh(0.35, 6000, 600), 0.4 * mix(0.35, (marimba(midi(60), 0.2), 0.2)))
    S['sfx_peel'] = mix(0.3, (whoosh(0.12, 2500, 7000) * 0.6, 0), (marimba(midi(79), 0.25), 0.05))  # app pitches via rate 0.9–1.3
    S['sfx_munch'] = mix(0.45, *[(filt(noise(0.06), 'bp', (500, 3000)) * env_exp(int(SR * .06), .05), i * 0.11) for i in range(3)])
    S['sfx_bonk'] = mix(0.4, (sine(sweep(330, 150, 0.3, 0.4), 0.3) * env_exp(int(SR * .3), .3), 0), (log_drum(midi(48), 0.2), 0))
    S['sfx_splat'] = add(filt(noise(0.25), 'low', 900) * env_exp(int(SR * .25), .22), 0.5 * sine(sweep(220, 70, 0.2), 0.2) * env_exp(int(SR * .2), .2))
    S['sfx_clear'] = arp(marimba, [72, 76, 79, 84], 0.07, 0.5)
    def chatter(n, base=1100):
        return mix(n * 0.12 + 0.2, *[(squeak(base * RNG.uniform(.8, 1.25), base * RNG.uniform(1.3, 1.8), 0.09, 0.03), i * 0.12) for i in range(n)])
    S['sfx_kiki_chatter'] = chatter(4)
    S['sfx_kiki_laugh'] = mix(1.0, *[(squeak(1400 - i * 60, 900 - i * 50, 0.1, 0.05), i * 0.13) for i in range(6)])
    S['sfx_kiki_clap'] = mix(0.8, *[(filt(noise(0.05), 'bp', (900, 4000)) * env_exp(int(SR * .05), .04), i * 0.16) for i in range(4)])
    S['sfx_kiki_shock'] = squeak(700, 1900, 0.35, 0.02)
    S['sfx_steal'] = arp(marimba, [64, 63, 64, 67], 0.09, 0.15, 0.2, bright=0.4)
    S['sfx_game_over'] = arp(marimba, [67, 64, 60, 55], 0.22, 0.6, 0.4)
    S['sfx_new_best'] = mix(1.6, (arp(marimba, [60, 64, 67, 72], 0.08, 0.4), 0), (chord(bell, [72, 76, 79], 1.2) * 0.5, 0.35))
    S['sfx_banana_thud'] = mix(0.3, (kick(0.25, 120, 60) * 0.8, 0), (filt(noise(0.08), 'low', 1500) * 0.3, 0))
    S['sfx_daily_done'] = mix(1.4, (arp(kalimba, [67, 71, 74, 79], 0.1, 0.8), 0))
    S['sfx_outfit'] = mix(0.9, *[(bell(midi(84 + k), 0.5, 3.0, 1.0) * 0.4, k * 0.05) for k in (0, 4, 7, 12)])
    S['sfx_peels_earned'] = mix(0.7, *[(bell(midi(88 + (i % 2) * 3), 0.25, 2.0, 1.2) * 0.5, i * 0.07) for i in range(4)])
    S['sfx_unlock'] = mix(1.0, (log_drum(midi(55), 0.2), 0), (arp(marimba, [67, 74, 79], 0.06, 0.5), 0.1))
    S['sting_fanfare'] = mix(2.2, (arp(marimba, [60, 62, 64, 67, 72], 0.1, 0.5), 0), (pad([midi(n) for n in (60, 64, 67, 72)], 1.4, 2500, 0.05, 0.6) * 0.6, 0.5))
    # music: 104 bpm, 8 bars, marimba ostinato + bongos + shaker + bass (C major / A minor)
    q = Seq(104, 8)
    prog = [(60, [60, 64, 67]), (57, [57, 60, 64]), (53, [53, 57, 60]), (55, [55, 59, 62])] * 2
    for bar, (root, tri) in enumerate(prog):
        b = bar * 16
        q.add(bass(midi(root - 24), 0.35), b); q.add(bass(midi(root - 24), 0.2), b + 6); q.add(bass(midi(root - 17), 0.3), b + 10)
        patt = [tri[0] + 12, tri[1] + 12, tri[2] + 12, tri[1] + 12, tri[0] + 24, tri[2] + 12, tri[1] + 12, tri[2] + 12]
        for i, n in enumerate(patt): q.add(marimba(midi(n), 0.3, 0.7), b + i * 2, 0.45)
        for s in (0, 3, 8, 11, 14): q.add(bongo(midi(64 if s % 2 else 57)), b + s, 0.5)
        for s in range(0, 16, 2): q.add(shaker(), b + s, 0.6 if s % 4 else 0.35)
        if bar % 2 == 1: q.add(kalimba(midi(tri[2] + 24), 0.9), b + 12, 0.25)
    S['music_jungle_loop'] = q.render()
    return S

# ======================================================================
def chameleon():
    S = {}
    S['sfx_tap_ui'] = log_drum(midi(86), 0.06) * 0.7
    S['sfx_pop_tongue'] = mix(0.35, (sine(sweep(400, 1200, 0.05), 0.05) * env_exp(int(SR * .05), .05), 0),
                              (filt(noise(0.12), 'bp', (1500, 5000)) * np.linspace(0, 1, int(SR * .12)) ** 2 * 0.5, 0.06),
                              (kalimba(midi(84), 0.2) * 0.5, 0.02))
    S['sfx_thud_soft'] = mix(0.3, (kick(0.25, 110, 55) * 0.7, 0))
    S['sfx_tick'] = log_drum(midi(91), 0.05) * 0.5
    S['sfx_tick_high'] = log_drum(midi(98), 0.06) * 0.6
    S['sfx_whoosh'] = whoosh(0.4, 400, 3000) * 0.7
    S['sfx_sting_down'] = arp(kalimba, [72, 67, 63], 0.2, 0.7)
    S['sfx_fanfare'] = mix(2.0, (arp(kalimba, [60, 64, 67, 72, 76], 0.09, 0.8), 0), (pad([midi(n) for n in (60, 67, 76)], 1.3, 2000, 0.05, 0.6) * 0.4, 0.45))
    S['sfx_chime'] = chord(bell, [84, 91], 1.0) * 0.5
    def cricket(d=0.5):
        n = int(SR * d); car = sine(4400, d)
        gate = (np.sin(2 * np.pi * 30 * t_(d)) > 0.2).astype(float)
        return car * gate * np.sin(np.linspace(0, np.pi, n)) * 0.5
    S['sfx_cricket'] = mix(0.9, (cricket(0.25), 0), (cricket(0.25), 0.4))
    S['sfx_squint'] = whoosh(0.3, 3000, 600) * 0.5
    # ambience: 16 s seamless: filtered wind bed + random birds + insects + sparse kalimba
    d = 16.0; amb = filt(noise(d + 2), 'bp', (200, 900)) * 0.08
    for k in range(10):
        f = RNG.uniform(2200, 3800); s = RNG.uniform(0, d)
        bird = mix(0.6, *[(squeak(f, f * RNG.uniform(1.1, 1.4), 0.07, 0.02) * 0.25, j * 0.09) for j in range(RNG.integers(2, 5))])
        place(amb, bird, s)
    place(amb, cricket(d) * 0.12, 0)
    for i, n in enumerate([69, 72, 76, 74, 69, 67, 72, 64]):
        place(amb, kalimba(midi(n), 1.6) * 0.22, 0.5 + i * 2.0)
    S['music_jungle_ambience'] = loopify(amb, d)
    return S

# ======================================================================
def neon():
    S = {}
    def buzz(d, f=120):
        x = saw(f, d, 40) * 0.5 + 0.2 * saw(f * 2, d, 20)
        x = filt(x, 'bp', (90, 2600)) * (1 + 0.15 * np.sin(2 * np.pi * 7 * t_(d)))
        return x
    S['sfx_buzz_hold'] = loopify(buzz(2.2), 2.0)                      # loop while splash held
    S['sfx_glass_tap'] = mix(0.5, (bell(midi(88), 0.45, 2.76, 1.4) * 0.6, 0), (filt(noise(0.01), 'high', 5000) * 0.4, 0))  # pitch +1 semitone per edge via rate
    S['sfx_hiss_loop'] = loopify(filt(noise(2.2), 'bp', (3000, 9000)) * 0.4, 2.0)
    S['sfx_room_hum'] = loopify(add(buzz(4.4, 60) * 0.4, filt(noise(4.4), 'low', 300) * 0.2), 4.0)
    S['sfx_relay_clunk'] = mix(0.4, (kick(0.12, 200, 90), 0), (filt(noise(0.04), 'bp', (800, 3000)) * 0.6, 0.0), (filt(noise(0.03), 'bp', (1500, 5000)) * 0.4, 0.09))
    bo = buzz(0.3); bo *= np.linspace(1, 0, len(bo)) ** 2
    bo *= (RNG.uniform(size=len(bo)) > np.linspace(0, 0.9, len(bo))).astype(float) * 0.5 + 0.5
    S['sfx_buzz_out'] = bo
    S['sfx_clink_dull'] = filt(bell(midi(72), 0.3, 1.41, 2.0), 'low', 2500)
    S['sfx_chime_soft'] = chord(bell, [79, 86], 1.2, ratio=2.0, index=1.2) * 0.5
    sp = np.zeros(int(SR * 0.6))
    for k in range(7):
        place(sp, filt(noise(0.04), 'bp', (300, 1500)) * env_exp(int(SR * .04), .04) * (1 - k / 8), k * 0.07 + RNG.uniform(0, .02))
    S['sfx_gas_sputter'] = sp
    th = mix(1.2, (kick(0.15, 160, 70), 0), (buzz(1.0) * 0.6 * np.minimum(1, np.linspace(0, 6, int(SR * 1.0))), 0.04))
    S['sfx_neon_thunk'] = th
    S['sfx_chip_chime'] = bell(midi(91), 0.6, 2.0, 1.0) * 0.5
    S['sfx_tap_ui'] = bell(midi(96), 0.08, 1.0, 0.5) * 0.4
    # music: 84 bpm night-city synth loop, 8 bars, Am-F-C-G with soft epiano + pad + sub bass + brushed beat
    q = Seq(84, 8)
    prog = [(57, [57, 60, 64]), (53, [53, 57, 60]), (48, [48, 52, 55]), (55, [55, 59, 62])] * 2
    for bar, (root, tri) in enumerate(prog):
        b = bar * 16
        q.add(pad([midi(n + 12) for n in tri], q.step * 16 + 0.3, 1100, 0.3, 0.3), b, 0.5)
        q.add(bass(midi(root - 12), q.step * 7), b, 0.8); q.add(bass(midi(root - 12), q.step * 5), b + 10, 0.6)
        q.add(kick(0.3), b, 0.6); q.add(kick(0.3), b + 10, 0.4)
        q.add(snare_brush(), b + 4, 0.5); q.add(snare_brush(), b + 12, 0.5)
        for s in range(0, 16, 2): q.add(hat(), b + s, 0.25)
        mel = [tri[2] + 12, tri[1] + 12, tri[2] + 12, tri[0] + 24]
        for i, n in enumerate(mel): q.add(epiano(midi(n), 0.9), b + [0, 3, 6, 10][i], 0.35)
    S['music_night_loop'] = q.render()
    return S

# ======================================================================
def pencil():
    S = {}
    def scratch(d, f0, f1, seed):
        r = np.random.default_rng(seed); n = int(SR * d)
        x = r.uniform(-1, 1, n)
        grain = (r.uniform(size=n) > 0.6).astype(float) * 0.6 + 0.4
        x = filt(x * grain, 'bp', (f0, f1))
        return x * np.sin(np.linspace(0, np.pi, n)) ** 0.7
    for i, (d, f0, f1) in enumerate([(0.12, 1800, 6000), (0.15, 1500, 5500), (0.16, 2000, 7000), (0.18, 1600, 6200)]):
        S[f'sfx_pencil_scratch_{i + 1}'] = scratch(d, f0, f1, 100 + i)
    sc = np.zeros(int(SR * 0.4))
    for k in range(5): place(sc, scratch(0.07, 1500 + k * 200, 6000, 200 + k), k * 0.065)
    S['sfx_doodle_scribble'] = sc
    tap = lambda f=2400: add(filt(noise(0.03), 'bp', (f * 0.6, f * 1.6)) * env_exp(int(SR * 0.03), 0.03), 0.4 * log_drum(f / 2, 0.04))
    S['sfx_pen_tap_soft'] = mix(0.5, (tap() * 0.5, 0), (tap(2100) * 0.4, 0.22))
    S['sfx_pencil_tap'] = tap(2000)
    S['sfx_pencil_tick'] = tap(3200) * 0.7
    fl = np.zeros(int(SR * 0.9))
    for k in range(8): place(fl, scratch(0.09, 1400 + k * 150, 6500, 300 + k) * (0.6 + 0.05 * k), k * 0.08)
    place(fl, chord(kalimba, [72, 76, 79, 84], 0.8) * 0.25, 0.1)
    S['sfx_scribble_flourish'] = fl
    S['sfx_page_rustle'] = filt(noise(0.45), 'bp', (800, 6000)) * (np.abs(np.sin(np.linspace(0, 5 * np.pi, int(SR * .45)))) ** 2) * 0.6
    er = np.zeros(int(SR * 0.6))
    for k in range(4): place(er, filt(noise(0.12), 'bp', (300, 1800)) * np.sin(np.linspace(0, np.pi, int(SR * .12))), k * 0.13)
    S['sfx_eraser_rub'] = er
    S['sfx_highlighter_squeak'] = add(squeak(1700, 2300, 0.15, 0.04) * 0.5, 0.3 * filt(noise(0.15), 'bp', (2000, 5000)))
    S['sfx_pencilcase_clack'] = mix(0.35, (log_drum(midi(70), 0.08), 0), (log_drum(midi(77), 0.1), 0.06), (filt(noise(0.05), 'bp', (1000, 4000)) * 0.4, 0.06))
    fp = whoosh(0.35, 700, 4000) * 0.6; place(fp, filt(noise(0.04), 'bp', (500, 3000)) * 0.5, 0.3)
    S['sfx_page_flip'] = fp
    S['sfx_pen_click'] = mix(0.12, (filt(noise(0.008), 'high', 3000), 0), (filt(noise(0.008), 'high', 4000) * 0.7, 0.05))
    S['sfx_tap_ui'] = tap(2600) * 0.6
    # music: 78 bpm lo-fi study loop (kalimba + epiano chords + brushed beat), 8 bars, quiet by design
    q = Seq(78, 8)
    prog = [(53, [53, 57, 60, 64]), (55, [55, 59, 62, 65]), (52, [52, 55, 59, 62]), (57, [57, 60, 64, 67])] * 2
    for bar, (root, ch) in enumerate(prog):
        b = bar * 16
        q.add(sum(epiano(midi(n + 12), q.step * 15) for n in ch) * 0.35, b)
        q.add(bass(midi(root - 12), q.step * 6), b, 0.6); q.add(bass(midi(root - 5), q.step * 4), b + 8, 0.4)
        q.add(kick(0.3), b, 0.45); q.add(kick(0.3), b + 7, 0.3)
        q.add(snare_brush(), b + 4, 0.35); q.add(snare_brush(), b + 12, 0.35)
        for s in range(0, 16, 2): q.add(hat(), b + s, 0.18, swing=0.2)
        for i, s in enumerate([2, 5, 9, 14]): q.add(kalimba(midi(ch[(bar + i) % 4] + 24), 0.8), b + s, 0.3)
    S['music_study_loop'] = q.render()
    return S

APPS = {'banana': banana, 'chameleon': chameleon, 'neon': neon, 'pencil': pencil}

if __name__ == '__main__':
    app, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    S = APPS[app]()
    for name, x in S.items():
        x = fade(np.asarray(x, float).copy(), 0.001, 0.0 if name.startswith('music') or name.endswith(('_loop', '_hold', '_hum')) else 0.01)
        peak = 0.7 if name.startswith('music') else 0.89
        write_ogg(os.path.join(out, name + '.ogg'), x, peak, q=4 if name.startswith('music') else 5)
        print(f'{name}.ogg  {len(x) / SR:.2f}s')

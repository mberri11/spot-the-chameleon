"""Tiny synth toolkit used to make every sound in the kits.
Everything is generated from code, so the studio owns every sample (no licences).
Run:  python make_sounds.py <banana|chameleon|neon|pencil> <out_dir>
Needs: numpy, scipy, ffmpeg (for OGG Vorbis encoding).
"""
import numpy as np, os, subprocess, tempfile
from scipy.signal import butter, sosfilt
from scipy.io import wavfile

SR = 44100
RNG = np.random.default_rng(7)

def t_(d): return np.arange(int(SR * d)) / SR
def midi(n): return 440.0 * 2 ** ((n - 69) / 12)

def env_exp(n, decay):  # decay = seconds to -60 dB
    t = np.arange(n) / SR
    return np.exp(-6.9 * t / max(decay, 1e-4))

def adsr(n, a=0.005, d=0.05, s=0.7, r=0.1):
    e = np.ones(n) * s
    A, D, R = int(a * SR), int(d * SR), int(r * SR)
    A = min(A, n); e[:A] = np.linspace(0, 1, A, endpoint=False) if A else e[:A]
    D2 = min(D, max(n - A, 0)); e[A:A + D2] = np.linspace(1, s, D2, endpoint=False) if D2 else e[A:A + D2]
    if R and n > R: e[-R:] *= np.linspace(1, 0, R)
    return e

def filt(x, kind, f, order=2):
    if kind == 'bp':
        sos = butter(order, [max(f[0], 20) / (SR / 2), min(f[1], SR / 2 - 100) / (SR / 2)], btype='band', output='sos')
    else:
        sos = butter(order, min(f, SR / 2 - 100) / (SR / 2), btype=kind, output='sos')
    return sosfilt(sos, x)

def noise(d): return RNG.uniform(-1, 1, int(SR * d))

def sine(f, d, ph=0.0):
    f = np.broadcast_to(np.asarray(f, float), (int(SR * d),)) if np.ndim(f) else f
    if np.ndim(f):
        return np.sin(2 * np.pi * np.cumsum(f) / SR + ph)
    return np.sin(2 * np.pi * f * t_(d) + ph)

def saw(f, d, harmonics=24):
    out = np.zeros(int(SR * d)); tt = t_(d)
    for k in range(1, harmonics + 1):
        if f * k > SR / 2 - 500: break
        out += ((-1) ** (k + 1)) * np.sin(2 * np.pi * f * k * tt) / k
    return out * 0.6

def sweep(f0, f1, d, curve=1.0):
    n = int(SR * d); x = np.linspace(0, 1, n) ** curve
    return f0 + (f1 - f0) * x

def fm(fc, ratio, index, d, idecay=0.3):
    tt = t_(d); n = len(tt)
    I = index * env_exp(n, idecay)
    return np.sin(2 * np.pi * fc * tt + I * np.sin(2 * np.pi * fc * ratio * tt))

# ---------- instruments ----------
def marimba(f, d=0.6, bright=1.0):
    n = int(SR * d)
    x = np.sin(2 * np.pi * f * t_(d)) * env_exp(n, d)
    x += 0.35 * bright * np.sin(2 * np.pi * f * 3.93 * t_(d)) * env_exp(n, d * 0.25)
    x += 0.12 * bright * np.sin(2 * np.pi * f * 9.2 * t_(d)) * env_exp(n, d * 0.08)
    click = filt(noise(0.01), 'bp', (2000, 6000)) * np.linspace(1, 0, int(SR * 0.01)) * 0.3
    x[:len(click)] += click
    return x * 0.6

def kalimba(f, d=0.9):
    n = int(SR * d)
    x = np.sin(2 * np.pi * f * t_(d)) * env_exp(n, d)
    x += 0.25 * np.sin(2 * np.pi * f * 5.4 * t_(d)) * env_exp(n, 0.12)
    x += 0.1 * np.sin(2 * np.pi * f * 2.0 * t_(d)) * env_exp(n, d * 0.5)
    return x * 0.55

def pluck(f, d=0.8, damp=0.996):
    n = int(SR * d); N = max(int(SR / f), 2)
    buf = RNG.uniform(-1, 1, N); out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % N]
        buf[i % N] = damp * 0.5 * (buf[i % N] + buf[(i + 1) % N])
    return filt(out, 'low', 5000) * 0.6

def epiano(f, d=1.2):
    n = int(SR * d)
    x = fm(f, 1.0, 1.6, d, 0.5) * env_exp(n, d)
    x += 0.15 * fm(f * 14, 1, 0.5, d, 0.05) * env_exp(n, 0.08)
    return x * 0.45

def bell(f, d=1.2, ratio=3.5, index=2.5):
    return fm(f, ratio, index, d, d * 0.4) * env_exp(int(SR * d), d) * 0.5

def pad(freqs, d, cutoff=1400, a=0.4, r=0.6):
    n = int(SR * d); x = np.zeros(n)
    for f in freqs:
        for det in (-0.08, 0.0, 0.08):
            x += saw(f * 2 ** (det / 12), d, 12)
    x = filt(x, 'low', cutoff, 2) / (len(freqs) * 3)
    return x * adsr(n, a, 0.2, 0.9, r) * 0.8

def bass(f, d, kind='sine'):
    n = int(SR * d)
    x = np.sin(2 * np.pi * f * t_(d)) + 0.25 * np.sin(2 * np.pi * 2 * f * t_(d))
    return x * adsr(n, 0.005, 0.08, 0.7, min(0.08, d / 3)) * 0.55

def kick(d=0.35, f0=140, f1=42):
    f = sweep(f0, f1, d, 0.35)
    return sine(f, d) * env_exp(int(SR * d), d) * 0.9

def snare_brush(d=0.25):
    x = filt(noise(d), 'bp', (1500, 7000)) * env_exp(int(SR * d), d * 0.8)
    return x * 0.5

def hat(d=0.06, open_=False):
    dd = 0.25 if open_ else d
    return filt(noise(dd), 'high', 7000) * env_exp(int(SR * dd), dd) * 0.35

def shaker(d=0.09):
    n = int(SR * d)
    e = np.sin(np.linspace(0, np.pi, n)) ** 2
    return filt(noise(d), 'bp', (4000, 10000)) * e * 0.3

def bongo(f, d=0.18):
    fr = sweep(f * 1.5, f, d, 0.3)
    return sine(fr, d) * env_exp(int(SR * d), d) * 0.6

def log_drum(f, d=0.3):
    return (sine(f, d) + 0.4 * sine(f * 2.7, d)) * env_exp(int(SR * d), d) * 0.5

def crackle(d, density=30):
    x = np.zeros(int(SR * d)); k = int(density * d)
    for p in RNG.integers(0, len(x) - 20, k):
        x[p:p + 8] += RNG.uniform(-1, 1) * np.linspace(1, 0, 8)
    return filt(x, 'high', 1500) * 0.25

# ---------- helpers ----------
def place(buf, x, at):
    i = int(at * SR); j = min(len(buf), i + len(x))
    if i < len(buf): buf[i:j] += x[:j - i]
    return buf

def mix(d, *parts):
    buf = np.zeros(int(SR * d))
    for x, at in parts: place(buf, x, at)
    return buf

def fade(x, fi=0.002, fo=0.01):
    n = len(x); a, b = int(fi * SR), int(fo * SR)
    if a: x[:a] *= np.linspace(0, 1, a)
    if b: x[-b:] *= np.linspace(1, 0, b)
    return x

def norm(x, peak=0.89):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak

def loopify(x, loop_len):
    """Wrap everything after loop_len back onto the start so the loop is seamless."""
    L = int(loop_len * SR)
    out = x[:L].copy(); tail = x[L:]
    out[:len(tail)] += tail[:L]
    # tiny crossfade at the seam
    c = int(0.005 * SR); out[:c] *= np.linspace(0.0, 1.0, c) ** 0.5; out[-c:] *= np.linspace(1.0, 0.0, c) ** 0.5
    return out

def write_ogg(path, x, peak=0.89, q=5):
    x = norm(np.asarray(x, float), peak)
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as f:
        wavfile.write(f.name, SR, (x * 32767).astype(np.int16))
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-c:a', 'libvorbis', '-q:a', str(q), path], check=True)
        os.unlink(f.name)

class Seq:
    """Step sequencer: bpm, 16ths. add(instr_fn, step, *args) places a rendered note."""
    def __init__(self, bpm, bars, beats_per_bar=4, tail=2.0):
        self.bpm = bpm; self.step = 60 / bpm / 4
        self.len = bars * beats_per_bar * 60 / bpm
        self.buf = np.zeros(int(SR * (self.len + tail)))
    def at(self, step): return step * self.step
    def add(self, x, step, gain=1.0, swing=0.0):
        s = self.at(step) + (swing * self.step if int(step) % 2 == 1 else 0)
        place(self.buf, x * gain, s)
    def render(self): return loopify(self.buf, self.len)

def add(*xs):
    """Sum arrays of different lengths (pads the shorter ones)."""
    n = max(len(x) for x in xs); out = np.zeros(n)
    for x in xs: out[:len(x)] += x
    return out

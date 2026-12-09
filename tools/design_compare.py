"""Put each Roborazzi screenshot next to its design frame and write a numbers-only report.
usage: python tools/design_compare.py [ID-prefix ...]
Reads   app/build/outputs/roborazzi/*.png   (file name = design frame name, e.g. 06_play-memorize-...png)
        design/screens/*.png
Writes  build/design-compare/<frame>.png   (design | build | diff heat-map)
        build/design-compare/REPORT.md     (mean abs diff %, % of pixels off by > 24/255, size match)
The report has numbers only. It never says a screen "matches": Simo approves on a device.
Needs: pip install pillow numpy
"""
import sys, os, glob
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, 'app', 'build', 'outputs', 'roborazzi')
DESIGN = os.path.join(ROOT, 'design', 'screens')
OUT = os.path.join(ROOT, 'build', 'design-compare')

def load(p, size=None):
    im = Image.open(p).convert('RGB')
    return im.resize(size, Image.LANCZOS) if size and im.size != size else im

def main(prefixes):
    os.makedirs(OUT, exist_ok=True)
    rows = []
    for d in sorted(glob.glob(os.path.join(DESIGN, '*.png'))):
        name = os.path.basename(d)[:-4]
        if prefixes and not any(name.startswith(p) for p in prefixes): continue
        cands = glob.glob(os.path.join(SHOTS, '**', name + '*.png'), recursive=True)
        if not cands:
            rows.append((name, 'no screenshot', '', '')); continue
        des = load(d); got = Image.open(cands[0]).convert('RGB'); same = got.size == des.size
        got = load(cands[0], des.size)
        a, b = np.asarray(des, np.int16), np.asarray(got, np.int16)
        diff = np.abs(a - b).max(axis=2)
        mean = diff.mean() / 255 * 100; off = (diff > 24).mean() * 100
        heat = Image.fromarray(np.clip(diff * 4, 0, 255).astype(np.uint8)).convert('RGB')
        W, H = des.size; sheet = Image.new('RGB', (W * 3 + 40, H), 'white')
        sheet.paste(des, (0, 0)); sheet.paste(got, (W + 20, 0)); sheet.paste(heat, (2 * W + 40, 0))
        sheet.thumbnail((1800, 1800)); sheet.save(os.path.join(OUT, name + '.png'))
        rows.append((name, f'{mean:.2f}', f'{off:.1f}', 'yes' if same else f'no ({Image.open(cands[0]).size})'))
    with open(os.path.join(OUT, 'REPORT.md'), 'w') as f:
        f.write('| frame | mean abs diff % | pixels off > 24/255 % | size 1080x2400 |\n|---|---|---|---|\n')
        for r in rows: f.write('| ' + ' | '.join(r) + ' |\n')
    print(open(os.path.join(OUT, 'REPORT.md')).read())

if __name__ == '__main__':
    main(sys.argv[1:])

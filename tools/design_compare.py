"""Put each Roborazzi screenshot next to its design frame and write a numbers-only report.
usage: python tools/design_compare.py [ID-prefix ...]
Reads   app/build/outputs/roborazzi/*.png   (file name = design frame name, e.g. 06_play-memorize-...png)
        design/screens/*.png
Writes  build/design-compare/<frame>.png   (design | build | diff heat-map)
        build/design-compare/REPORT.md     (mean abs diff %, % of pixels off by > 24/255, size match)
Extra shots: app/build/outputs/roborazzi/species_<NN>_<state>.png (states with no design frame) are
listed under "Extra shots", each against design frame NN: there the numbers measure the content
change (another species, more cells found), not an error.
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

# Frames whose screenshot is not the app's own rendering of the screen.
FRAME_NOTES = {
    '00': '00 is the system SplashScreen window, which the JVM cannot render: the shot is a Compose '
          'drawing of what Theme.Chameleon.Starting asks for (launcher foreground, 240 dp, centred on '
          'Jungle #1F7A4D), at the spec size [60,280 240x240].',
}

def compare(design_path, shot_path, out_name):
    des = load(design_path); raw = Image.open(shot_path).convert('RGB'); same = raw.size == des.size
    got = load(shot_path, des.size)
    a, b = np.asarray(des, np.int16), np.asarray(got, np.int16)
    diff = np.abs(a - b).max(axis=2)
    mean = diff.mean() / 255 * 100; off = (diff > 24).mean() * 100
    heat = Image.fromarray(np.clip(diff * 4, 0, 255).astype(np.uint8)).convert('RGB')
    W, H = des.size; sheet = Image.new('RGB', (W * 3 + 40, H), 'white')
    sheet.paste(des, (0, 0)); sheet.paste(got, (W + 20, 0)); sheet.paste(heat, (2 * W + 40, 0))
    sheet.thumbnail((1800, 1800)); sheet.save(os.path.join(OUT, out_name + '.png'))
    return f'{mean:.2f}', f'{off:.1f}', 'yes' if same else f'no ({raw.size})'

def main(prefixes):
    os.makedirs(OUT, exist_ok=True)
    rows = []
    extra = []
    for d in sorted(glob.glob(os.path.join(DESIGN, '*.png'))):
        name = os.path.basename(d)[:-4]
        if prefixes and not any(name.startswith(p) for p in prefixes): continue
        cands = glob.glob(os.path.join(SHOTS, '**', name + '*.png'), recursive=True)
        if not cands:
            rows.append((name, 'no screenshot', '', '')); continue
        rows.append((name,) + compare(d, cands[0], name))
        frame_id = name.split('_')[0]
        for x in sorted(glob.glob(os.path.join(SHOTS, 'species_' + frame_id + '_*.png'))):
            shot = os.path.basename(x)[:-4]
            extra.append((shot, name) + compare(d, x, shot))
    with open(os.path.join(OUT, 'REPORT.md'), 'w') as f:
        f.write('| frame | mean abs diff % | pixels off > 24/255 % | size 1080x2400 |\n|---|---|---|---|\n')
        for r in rows: f.write('| ' + ' | '.join(r) + ' |\n')
        notes = [FRAME_NOTES[r[0].split('_')[0]] for r in rows if r[0].split('_')[0] in FRAME_NOTES]
        if notes:
            f.write('\nNotes\n\n' + ''.join('- ' + n + '\n' for n in notes))
        if extra:
            f.write('\nExtra shots (no design frame; compared with the frame named, so the numbers measure the content change)\n\n')
            f.write('| shot | vs frame | mean abs diff % | pixels off > 24/255 % | size 1080x2400 |\n|---|---|---|---|---|\n')
            for r in extra: f.write('| ' + ' | '.join(r) + ' |\n')
    print(open(os.path.join(OUT, 'REPORT.md')).read())

if __name__ == '__main__':
    main(sys.argv[1:])

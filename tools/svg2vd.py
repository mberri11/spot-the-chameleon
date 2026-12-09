"""SVG -> Android VectorDrawable for the studio kits.

Handles what the kit SVGs use: path, circle, ellipse, rect (rx/ry), g with inherited
fill/stroke/width/cap/join/opacity, transforms (translate, rotate(a[,cx,cy]), scale),
clip-path on g (defs/clipPath), display="none", stroke-dasharray (expanded to dash
segments, VectorDrawable has no dashes).
usage: python3 svg2vd.py <in.svg> <out.xml>
"""
import re, sys, xml.etree.ElementTree as ET
NS = '{http://www.w3.org/2000/svg}'
INHERIT = ('fill', 'stroke', 'stroke-width', 'stroke-linecap', 'stroke-linejoin',
           'fill-opacity', 'stroke-opacity', 'stroke-dasharray')
DEFAULT = {'fill': '#000', 'stroke': 'none', 'stroke-width': '1', 'stroke-linecap': 'butt',
           'stroke-linejoin': 'miter', 'fill-opacity': '1', 'stroke-opacity': '1',
           'stroke-dasharray': 'none'}


def num(v):
    f = float(v)
    s = ('%.4f' % f).rstrip('0').rstrip('.')
    return '0' if s in ('-0', '') else s


def color(v):
    v = v.strip()
    if v.startswith('#'):
        h = v[1:]
        if len(h) == 3:
            h = ''.join(c * 2 for c in h)
        return '#FF' + h.upper()
    raise ValueError('colour ' + v)


def tag(el):
    return el.tag.replace(NS, '')


def shape_d(el):
    t = tag(el)
    a = el.attrib
    if t == 'path':
        return a['d']
    if t in ('circle', 'ellipse'):
        cx, cy = float(a.get('cx', 0)), float(a.get('cy', 0))
        rx = float(a['r']) if t == 'circle' else float(a['rx'])
        ry = float(a['r']) if t == 'circle' else float(a['ry'])
        return (f'M{num(cx - rx)},{num(cy)}A{num(rx)},{num(ry)} 0 1 0 {num(cx + rx)},{num(cy)}'
                f'A{num(rx)},{num(ry)} 0 1 0 {num(cx - rx)},{num(cy)}Z')
    if t == 'rect':
        x, y = float(a.get('x', 0)), float(a.get('y', 0))
        w, h = float(a['width']), float(a['height'])
        rx = a.get('rx'); ry = a.get('ry')
        rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
        ry = float(ry) if ry is not None else rx
        rx, ry = min(rx, w / 2), min(ry, h / 2)
        if rx <= 0 or ry <= 0:
            return f'M{num(x)},{num(y)}H{num(x + w)}V{num(y + h)}H{num(x)}Z'
        return (f'M{num(x + rx)},{num(y)}H{num(x + w - rx)}'
                f'A{num(rx)},{num(ry)} 0 0 1 {num(x + w)},{num(y + ry)}V{num(y + h - ry)}'
                f'A{num(rx)},{num(ry)} 0 0 1 {num(x + w - rx)},{num(y + h)}H{num(x + rx)}'
                f'A{num(rx)},{num(ry)} 0 0 1 {num(x)},{num(y + h - ry)}V{num(y + ry)}'
                f'A{num(rx)},{num(ry)} 0 0 1 {num(x + rx)},{num(y)}Z')
    raise ValueError('shape ' + t)


def transforms(v):
    """'translate(a b) rotate(r cx cy) scale(s)' -> list of VD group attr dicts, outermost first."""
    out = []
    for name, args in re.findall(r'(\w+)\s*\(([^)]*)\)', v or ''):
        p = [float(x) for x in re.split(r'[\s,]+', args.strip()) if x]
        if name == 'translate':
            g = {'translateX': p[0]}
            if len(p) > 1:
                g['translateY'] = p[1]
        elif name == 'rotate':
            g = {'rotation': p[0]}
            if len(p) == 3:
                g['pivotX'], g['pivotY'] = p[1], p[2]
        elif name == 'scale':
            g = {'scaleX': p[0], 'scaleY': p[1] if len(p) > 1 else p[0]}
        else:
            raise ValueError('transform ' + name)
        out.append({k: x for k, x in g.items() if not (k.startswith('translate') and x == 0)})
    return out


def dashed(d, dash):
    from svgpathtools import parse_path
    pat = [float(x) for x in re.split(r'[\s,]+', dash.strip()) if x]
    if len(pat) % 2:
        pat *= 2
    path = parse_path(d)
    total = path.length()
    pos, i, on, segs = 0.0, 0, True, []
    while pos < total - 1e-9:
        step = pat[i % len(pat)]
        end = min(pos + step, total)
        if on and end - pos > 1e-6:
            t0, t1 = path.ilength(pos), path.ilength(end)
            segs.append(path.cropped(t0, t1).d())
        pos, i, on = end, i + 1, not on
    return ' '.join(segs)


class Conv:
    def __init__(self, root):
        self.root = root
        self.clips = {c.get('id'): c for c in root.iter(NS + 'clipPath')}
        self.lines = []

    def w(self, depth, s):
        self.lines.append('    ' * depth + s)

    def attrs_block(self, depth, pairs, close):
        self.w(depth, '<' + pairs[0])
        body = pairs[1:]
        for j, (k, v) in enumerate(body):
            end = (close if j == len(body) - 1 else '')
            self.w(depth + 1, f'android:{k}="{v}"{end}')
        if not body:
            self.lines[-1] += close

    def group_open(self, depth, g):
        pairs = ['group'] + [(k, num(v)) for k, v in g.items()]
        self.attrs_block(depth, pairs, '>')

    def emit_path(self, depth, el, st):
        d = shape_d(el)
        fill, stroke = st['fill'], st['stroke']
        sw = float(st['stroke-width'])
        if st['stroke-dasharray'] not in ('none', '') and stroke != 'none':
            # dashes: stroke-only segments; fill (if any) drawn separately
            if fill != 'none':
                self.emit_one(depth, d, fill, st, 'none')
            self.emit_one(depth, dashed(d, st['stroke-dasharray']), 'none', st, stroke)
            return
        self.emit_one(depth, d, fill, st, stroke if sw > 0 else 'none')

    def emit_one(self, depth, d, fill, st, stroke):
        pairs = ['path']
        if fill != 'none':
            pairs.append(('fillColor', color(fill)))
            if float(st['fill-opacity']) != 1:
                pairs.append(('fillAlpha', num(st['fill-opacity'])))
        if stroke != 'none':
            pairs.append(('strokeColor', color(stroke)))
            pairs.append(('strokeWidth', num(st['stroke-width'])))
            if float(st['stroke-opacity']) != 1:
                pairs.append(('strokeAlpha', num(st['stroke-opacity'])))
            if st['stroke-linecap'] != 'butt':
                pairs.append(('strokeLineCap', st['stroke-linecap']))
            if st['stroke-linejoin'] != 'miter':
                pairs.append(('strokeLineJoin', st['stroke-linejoin']))
        if fill == 'none' and stroke == 'none':
            return
        pairs.append(('pathData', d))
        self.attrs_block(depth, pairs, '/>')

    def walk(self, el, st, depth):
        for ch in el:
            t = tag(ch)
            if t in ('defs', 'clipPath', 'title', 'desc'):
                continue
            if ch.get('display') == 'none':
                continue
            cst = dict(st)
            for k in INHERIT:
                if k in ch.attrib:
                    cst[k] = ch.attrib[k]
            groups = transforms(ch.get('transform'))
            clip = ch.get('clip-path')
            opened = 0
            for g in groups:
                self.group_open(depth + opened, g); opened += 1
            if t == 'g':
                if clip or not groups:
                    self.w(depth + opened, '<group>'); opened += 1
                if clip:
                    cid = re.match(r'url\(#([^)]+)\)', clip).group(1)
                    ds = ' '.join(shape_d(s) for s in self.clips[cid] if tag(s) in
                                  ('path', 'circle', 'ellipse', 'rect'))
                    self.attrs_block(depth + opened, ['clip-path', ('pathData', ds)], '/>')
                self.walk(ch, cst, depth + opened)
            elif t in ('path', 'circle', 'ellipse', 'rect'):
                self.emit_path(depth + opened, ch, cst)
            else:
                raise ValueError('element ' + t)
            for k in range(opened):
                self.w(depth + opened - 1 - k, '</group>')

    def run(self):
        r = self.root
        vb = [float(x) for x in re.split(r'[\s,]+', r.get('viewBox').strip())]
        assert vb[0] == 0 and vb[1] == 0, 'viewBox origin'
        st = dict(DEFAULT)
        for k in INHERIT:
            if k in r.attrib:
                st[k] = r.attrib[k]
        self.lines = ['<vector xmlns:android="http://schemas.android.com/apk/res/android"',
                      f'    android:width="{num(r.get("width", vb[2]))}dp"',
                      f'    android:height="{num(r.get("height", vb[3]))}dp"',
                      f'    android:viewportWidth="{num(vb[2])}"',
                      f'    android:viewportHeight="{num(vb[3])}">']
        self.walk(r, st, 1)
        self.lines.append('</vector>')
        return '\n'.join(self.lines) + '\n'


if __name__ == '__main__':
    root = ET.parse(sys.argv[1]).getroot()
    open(sys.argv[2], 'w').write(Conv(root).run())

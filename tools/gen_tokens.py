"""Generate the colour tokens from the design kit. Never retype hex by hand.

usage: python3 tools/gen_tokens.py          (writes the files below)
       python3 tools/gen_tokens.py --check  (exit 1 if a generated file is stale)

Reads   design/tokens.json                      (palette, source of truth)
        tools/tokens/component_colors.json      (Components-board colours missing from tokens.json;
                                                 each hex is verified against the design source)
        tools/tokens/chameleon_templates.json   (drawing template -> species in content/species.json;
                                                 each colour is verified against the drawable)
Writes  app/src/main/java/com/simobr/spotthechameleon/core/designsystem/theme/Color.kt
        app/src/main/res/values/colors.xml       (for XML-only consumers: splash theme)
        app/src/debug/java/.../catalog/CatalogSamples.kt  (debug catalog sample boards and species:
                                                 tools/ref/chameleon_golden.json canvasFixtures = LOGIC L4,
                                                 content/species.json)
"""
import base64, gzip, json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TOKENS = os.path.join(ROOT, 'design', 'tokens.json')
EXTRA = os.path.join(ROOT, 'tools', 'tokens', 'component_colors.json')
TEMPLATES = os.path.join(ROOT, 'tools', 'tokens', 'chameleon_templates.json')
SPECIES = os.path.join(ROOT, 'content', 'species.json')
DRAWABLES = os.path.join(ROOT, 'design', 'android', 'drawable')
SLOTS = ('body', 'accent', 'belly')
SOURCE = os.path.join(ROOT, 'design', 'source', 'chameleon_design.html')
HANDOFF = os.path.join(ROOT, 'design', 'DESIGN_HANDOFF.txt')
KT = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'simobr', 'spotthechameleon',
                  'core', 'designsystem', 'theme', 'Color.kt')
XML = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'values', 'colors.xml')
GOLDEN = os.path.join(ROOT, 'tools', 'ref', 'chameleon_golden.json')
SAMPLES = os.path.join(ROOT, 'app', 'src', 'debug', 'java', 'com', 'simobr', 'spotthechameleon',
                       'core', 'designsystem', 'catalog', 'CatalogSamples.kt')


def kotlin_name(token_name):
    """'Jungle dark' -> JungleDark, 'Ink 2' -> Ink2."""
    first = token_name.split('/')[0].strip()
    return ''.join(w[:1].upper() + w[1:] for w in re.split(r'[^A-Za-z0-9]+', first) if w)


def xml_name(token_name):
    first = token_name.split('/')[0].strip().lower()
    return 'cham_' + '_'.join(w for w in re.split(r'[^a-z0-9]+', first) if w)


def design_source_text():
    """The design HTML is a bundle: decode every text asset so hex values can be checked. The canvas
    text (DESIGN_HANDOFF.txt, with the LOGIC board's L4 example boards) counts as design source too."""
    html = open(SOURCE, encoding='utf-8').read()
    m = re.search(r'<script type="__bundler/manifest">\s*(.*?)\s*</script>', html, re.S)
    parts = [html]
    for entry in json.loads(m.group(1)).values():
        if not entry['mime'].startswith('text/'):
            continue
        data = base64.b64decode(entry['data'])
        parts.append((gzip.decompress(data) if entry.get('compressed') else data).decode('utf-8', 'replace'))
    parts.append(open(HANDOFF, encoding='utf-8').read())
    return '\n'.join(parts).upper()


def load():
    palette = json.load(open(TOKENS, encoding='utf-8'))['colors']
    extra = json.load(open(EXTRA, encoding='utf-8'))['colors']
    source = design_source_text()
    for c in extra:
        h = c['hex'].upper()
        short = '#' + h[1] + h[3] + h[5] if h[1] == h[2] and h[3] == h[4] and h[5] == h[6] else None
        if h not in source and not (short and short + ';' in source):
            sys.exit(f'{c["name"]}: {c["hex"]} does not appear in the design source')
    return palette, extra


def load_templates():
    species = {s['id']: s for s in json.load(open(SPECIES, encoding='utf-8'))['species']}
    out = []
    for t in json.load(open(TEMPLATES, encoding='utf-8'))['templates']:
        colors = species[t['species']]['colors']
        xml = open(os.path.join(DRAWABLES, t['drawable'] + '.xml'), encoding='utf-8').read().upper()
        for slot in SLOTS:
            if '"#FF' + colors[slot].lstrip('#').upper() + '"' not in xml:
                sys.exit(f'{t["drawable"]}: {slot} {colors[slot]} ({t["species"]}) is not in the drawable')
        out.append((t, colors))
    return out


def argb(hex_):
    return '0xFF' + hex_.lstrip('#').upper()


def render_templates(templates):
    out = ['', '/**',
           ' * Chameleon drawing template (Components board): the colours each template drawable is',
           ' * drawn in, from content/species.json. ChameleonArt swaps them for a species\' colours.',
           ' */',
           'object ChameleonTemplateColors {']
    for t, colors in templates:
        out.append(f'    /** {t["drawable"]} = {t["species"]} */')
        for slot in SLOTS:
            out.append(f'    val {t["name"]}{slot.capitalize()} = Color({argb(colors[slot])})')
    out.append('}')
    return '\n'.join(out) + '\n'


def render_samples():
    fixtures = json.load(open(GOLDEN, encoding='utf-8'))['canvasFixtures']
    species = [sp for sp in json.load(open(SPECIES, encoding='utf-8'))['species'] if sp.get('colors')]
    out = ['// GENERATED by tools/gen_tokens.py from tools/ref/chameleon_golden.json (canvasFixtures =',
           '// LOGIC L4 example boards, in table order) and content/species.json. Do not edit by hand.',
           'package com.simobr.spotthechameleon.core.designsystem.catalog', '',
           'import androidx.compose.ui.graphics.Color',
           'import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPalette', '',
           '/** Debug catalog only: sample colours, never used by the app. */',
           'internal object CatalogSamples {',
           '    /** LOGIC L4 example boards: base and chameleon colour, in table order. */',
           '    val boards: List<Pair<Color, Color>> = listOf(']
    for f in fixtures:
        out.append(f'        Color({argb(f["base"])}) to Color({argb(f["odd"])}), // ΔE {f["ref"]}')
    out.append('    )')
    out.append('')
    out.append('    /** Drawn species (body / accent / belly) by content id. */')
    out.append('    val species: Map<String, ChameleonPalette> = linkedMapOf(')
    for sp in species:
        c = sp['colors']
        out.append(f'        "{sp["id"]}" to ChameleonPalette(Color({argb(c["body"])}), Color({argb(c["accent"])}), Color({argb(c["belly"])})),')
    out.append('    )')
    out.append('}')
    return '\n'.join(out) + '\n'


def render_kt(palette, extra):
    out = ['// GENERATED by tools/gen_tokens.py from design/tokens.json and',
           '// tools/tokens/component_colors.json. Do not edit by hand.',
           'package com.simobr.spotthechameleon.core.designsystem.theme', '',
           'import androidx.compose.ui.graphics.Color', '',
           '/** Every colour of the design kit. Palette = Tokens board; the rest = Components board. */',
           'object ChameleonColors {']
    for c in palette:
        out.append(f'    /** {c["name"]}: {c["use"]} */')
        out.append(f'    val {kotlin_name(c["name"])} = Color({argb(c["hex"])})')
    out.append('')
    out.append('    // Components board colours that are not in the palette.')
    for c in extra:
        out.append(f'    /** {c["name"]}: {c["use"]} */')
        out.append(f'    val {kotlin_name(c["name"])} = Color({argb(c["hex"])})')
    out.append('')
    out.append('    /** Palette by its design/tokens.json name, for the token test. */')
    out.append('    val palette: Map<String, Color> = linkedMapOf(')
    for c in palette:
        out.append(f'        "{c["name"]}" to {kotlin_name(c["name"])},')
    out.append('    )')
    out.append('}')
    return '\n'.join(out) + '\n'


def render_xml(palette, extra):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<!-- GENERATED by tools/gen_tokens.py from design/tokens.json. Do not edit by hand. -->',
           '<!-- The whole palette, for XML-only consumers (splash / window themes); most entries are unused there. -->',
           '<resources xmlns:tools="http://schemas.android.com/tools" tools:ignore="UnusedResources">']
    for c in palette + extra:
        out.append(f'    <color name="{xml_name(c["name"])}">{c["hex"].upper()}</color>')
    out.append('</resources>')
    return '\n'.join(out) + '\n'


def main():
    palette, extra = load()
    files = {KT: render_kt(palette, extra) + render_templates(load_templates()), XML: render_xml(palette, extra),
             SAMPLES: render_samples()}
    if '--check' in sys.argv:
        stale = [p for p, text in files.items()
                 if not os.path.exists(p) or open(p, encoding='utf-8').read() != text]
        for p in stale:
            print('stale:', os.path.relpath(p, ROOT))
        sys.exit(1 if stale else 0)
    for path, text in files.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        open(path, 'w', encoding='utf-8').write(text)
        print('wrote', os.path.relpath(path, ROOT))


if __name__ == '__main__':
    main()

# Junta la página: la interfaz compilada, la página-motor de la app, las letras y lo de opinar. Sale en pub/.
import glob, os, re, shutil, sys
from fontTools import ttLib
from fontTools.varLib import instancer
A = '../app/src/main/'; P = 'pub/'
shutil.rmtree(P, ignore_errors=True)
for d in ('app', 'motor', 'letras'): os.makedirs(P + d)
b = [f for f in glob.glob('build/compileSync/wasmJs/main/productionExecutable/optimized/*')] or glob.glob('build/compileSync/wasmJs/main/productionExecutable/kotlin/*')
sk = [f for f in glob.glob('build/**/skiko.*', recursive=True) if re.search(r'skiko\.(mjs|wasm)$', f)]
un = {}
for f in glob.glob('build/compileSync/wasmJs/main/productionExecutable/kotlin/*') + b + sk:
    if f.endswith(('.mjs', '.wasm')) and '.map' not in f: un[os.path.basename(f)] = f
print({k: (v, os.path.getsize(v)) for k, v in un.items()})
for n, f in un.items():
    if n.endswith('.wasm'): shutil.copy(f, P + 'app/' + n); continue
    t = open(f).read()
    t = re.sub(r"((?:from|import)\s*\(?\s*['\"])\./([\w.-]+)\.mjs", r"\1./\2.js", t)
    # Los binarios ya bajaron con su barra de avance: se usan esos
    t = re.sub(r"WebAssembly\.instantiateStreaming\(\s*fetch\(\s*new URL\(\s*(['\"])\./([\w.-]+\.wasm)\1\s*,\s*import\.meta\.url\)\.href\)\s*,", r"WebAssembly.instantiate(globalThis.WASM['\2'],", t)
    t = re.sub(r"WebAssembly\.instantiateStreaming\(\s*fetch\(\s*new URL\(\s*(['\"])\./([\w.-]+\.wasm)\1\s*,\s*import\.meta\.url\)\s*\)\s*,", r"WebAssembly.instantiate(globalThis.WASM['\2'],", t)
    if n == 'mallas.uninstantiated.mjs':   # con el celular achicado, el dedo llegaba corrido: se mide en la escala de la pantalla
        for e in 'XY': k = '(_this) => _this.client' + e; assert k in t, k; t = t.replace(k, f"(_this) => globalThis.dedo(_this.client{e}, '{e}')")
    if n == 'skiko.mjs': assert 'var wasmBinary;' in t; t = t.replace('var wasmBinary;', "var wasmBinary=globalThis.WASM['skiko.wasm'];", 1)
    open(P + 'app/' + n.replace('.mjs', '.js'), 'w').write(t); print(n, 'instantiate' in t, 'instantiateStreaming' in t)
R = A + 'res/font/'
for n, f, ws in (('geist', 'geist.ttf', (400, 500, 600, 700)), ('mono', 'geist_mono.ttf', (400, 500, 600))):
    for w in ws:
        x = instancer.instantiateVariableFont(ttLib.TTFont(R + f), {'wght': w}); x.save(f'{P}letras/{n}-{w}.ttf')
shutil.copy(R + 'instrument_serif.ttf', P + 'letras/serif-400.ttf'); shutil.copy(R + 'instrument_serif_italic.ttf', P + 'letras/serif-i-400.ttf')
# En el teléfono, los signos que no trae la letra (el chulo, la flecha circular) los pone el sistema: aquí se toman de DejaVu Sans
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.recordingPen import DecomposingRecordingPen
D = ttLib.TTFont('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'); dg, dc = D.getGlyphSet(), D.getBestCmap()
for f in glob.glob(P + 'letras/*.ttf'):
    x = ttLib.TTFont(f); e = x['head'].unitsPerEm / D['head'].unitsPerEm; c = x.getBestCmap(); n = 0
    for ch in '✓✔✕✖↺↻⚠★☆▾▴→←↗‹›ℹ⋮⌄♻✏⌛':
        u = ord(ch)
        if u in c or u not in dc: continue
        k = 'u%04X' % u; pen = TTGlyphPen(None); r = DecomposingRecordingPen(dg); dg[dc[u]].draw(r); r.replay(TransformPen(pen, (e, 0, 0, e, 0, 0))); g = pen.glyph(); x.setGlyphOrder(x.getGlyphOrder() + [k]) if k not in x.getGlyphOrder() else None
        x['glyf'].glyphs[k] = g; x['glyf'].glyphOrder = x.getGlyphOrder(); g.recalcBounds(x['glyf']); x['hmtx'][k] = (round(dg[dc[u]].width * e), getattr(g, 'xMin', 0)); n += 1
        for s in x['cmap'].tables:
            if s.isUnicode(): s.cmap[u] = k
    x.save(f); print(f, n, 'signos')
W = A + 'assets/www/'
for f in ('app.min.js', 'anden.min.css', 'migrar.js'): shutil.copy(W + f, P + 'motor/' + f)
shutil.copy(R + 'geist.ttf', P + 'motor/geist.ttf'); shutil.copy(R + 'geist_mono.ttf', P + 'motor/geist_mono.ttf'); shutil.copy(R + 'instrument_serif.ttf', P + 'motor/instrument_serif.ttf'); shutil.copy(R + 'instrument_serif_italic.ttf', P + 'motor/instrument_serif_italic.ttf')
open(P + 'motor/fonts.css', 'w').write(open(W + 'fonts.css').read().replace('/res/font/', ''))
h = open(W + 'index.html').read()
h = h.replace('<meta charset="UTF-8">', '<meta charset="UTF-8">\n<script>parent.vivo.preparar(window)</script>', 1); assert 'vivo.preparar' in h
h = h.replace('upgrade-insecure-requests', '')
open(P + 'motor/index.html', 'w').write(h)
shutil.copytree('pagina', P, dirs_exist_ok=True, ignore=shutil.ignore_patterns('fotos'))
import base64, json
json.dump({f[:-5]: 'data:image/webp;base64,' + base64.b64encode(open('pagina/fotos/' + f, 'rb').read()).decode() for f in sorted(os.listdir('pagina/fotos'))}, open(P + 'fotos.json', 'w'))
T = [(p, os.path.getsize(P + p)) for p in ['app/' + n for n in un if n.endswith('.wasm')] + ['letras/' + n for n in sorted(os.listdir(P + 'letras'))] + ['datos.json']]
for f in ('index.html', 'opciones.html'):
    t = open(P + f).read(); assert '/*TAMANOS*/' in t
    open(P + f, 'w').write(t.replace('/*TAMANOS*/', 'const TAMANOS=' + repr([list(x) for x in T]).replace("'", '"') + ';'))
print(sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(P) for f in fs) / 1e6, 'MB')

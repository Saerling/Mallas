# Trae del SIA, de a una consulta, los grupos de las materias de la malla y la lista de libre elección, para que la página de opinar no le pida nada a nadie.
import json, re, sys, time, urllib.parse, urllib.request
t = open('../app/src/main/assets/www/index.html').read(); API = 'https://proxy-sia.onrender.com/api/catalogo'
def trae(u, n=2):
    for i in range(n):
        try: return json.load(urllib.request.urlopen(u, timeout=80))
        except Exception as e: print('falla', u[len(API):][:90], e, flush=True); time.sleep(3)
o = {}
cods = [c for c in dict.fromkeys(re.findall(r'siaId:"(\d+)"', t))] + ['1000005', '2015714', '1000017', '1000006']
lib = re.search(r'LIBRE_DEFAULT="([^"]+)"', t); lib = lib.group(1) if lib else sys.argv[1]
r = trae(f'{API}/libre?{lib}', 3)
if r: o['L'] = r; print('libre', len(r.get('asignaturas', [])), flush=True)
fin = time.time() + 480
for c in dict.fromkeys(['1000005', '2015714', '1000017', '1000006'] + cods):
    if time.time() > fin: print('sin tiempo desde', c); break
    r = trae(f'{API}/grupos?sede=1101&facultad=2055&plan=2549&codigo={c}', 1)
    if r: o['M' + c] = r
for a in (o.get('L', {}).get('asignaturas') or [])[:12]:
    if time.time() > fin + 90: break
    c = str(a.get('codigo', '')); r = trae(f'{API}/libre/grupos?{lib}&codigo={c}', 1)
    if r: o['L' + c] = r
json.dump(o, open('pagina/datos.json', 'w'), ensure_ascii=False, separators=(',', ':')); print(len(o), 'respuestas', len(json.dumps(o)) / 1e6, 'MB')

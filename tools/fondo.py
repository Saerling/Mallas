# Captura todas las pantallas de una compilación de muestra con cada forma del fondo y cada tema.
# Uso: python3 tools/fondo.py completo 1 dia | corto 0:noche:Nord 1:dia:Azul …
import base64, json, os, re, subprocess, sys, time
OUT = 'fondo'; os.makedirs(OUT, exist_ok=True); PK = 'com.saerling.mallas'
def sh(*a): return subprocess.run(['adb', *a], capture_output=True, text=True).stdout
def nodos():
    foco = sh('shell', 'dumpsys', 'window', 'windows').split('mCurrentFocus', 1)[-1][:200]
    if 'Not Responding' in foco: sh('shell', 'input', 'keyevent', '20'); sh('shell', 'input', 'keyevent', '20'); sh('shell', 'input', 'keyevent', '66'); time.sleep(1.5)
    for _ in range(4):
        sh('shell', 'rm', '-f', '/sdcard/v.xml'); sh('shell', 'uiautomator', 'dump', '/sdcard/v.xml'); x = sh('shell', 'cat', '/sdcard/v.xml')
        if "isn't responding" in x or 'isn&apos;t responding' in x or 'isn&#39;t responding' in x:
            m = re.search(r'text="Wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]', x)
            if m: sh('shell', 'input', 'tap', str((int(m[1]) + int(m[3])) // 2), str((int(m[2]) + int(m[4])) // 2)); time.sleep(2); continue
        if '<node' in x: break
        time.sleep(1)
    r = []
    for t in re.findall(r'<node [^>]*>', x):
        g = lambda k: (re.search(' ' + k + r'="([^"]*)"', t) or [None, ''])[1]
        b = [int(v) for v in re.findall(r'\d+', g('bounds'))]
        if len(b) == 4 and b[2] > b[0] and b[3] > b[1]: r.append([g('text'), g('content-desc'), b])
    return r
def foto(n, arbol=True):
    time.sleep(1.3); subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}.png', shell=True)
    if arbol: json.dump(nodos(), open(f'{OUT}/{n}.json', 'w'), ensure_ascii=False)
def buscar(rx, y0=0, y1=9999, primero=False):
    r = [((b[0] + b[2]) // 2, (b[1] + b[3]) // 2) for t, d, b in nodos() if re.search(rx, t + ' | ' + d, re.I) and y0 <= b[1] and b[3] <= y1]
    return (r[0] if primero else r[-1]) if r else None
def tap(p): sh('shell', 'input', 'tap', str(p[0]), str(p[1]))
def tocar(rx, espera=1.2, largo=False, t=5, **k):
    for _ in range(t):
        p = buscar(rx, **k)
        if p:
            if largo: sh('shell', 'input', 'swipe', *map(str, p + p), '900')
            else: tap(p)
            time.sleep(espera); return True
        time.sleep(1)
    print('no encontré', rx, flush=True); return False
def desliza(dy=900, x=540): sh('shell', 'input', 'swipe', str(x), '1650' if dy > 0 else '900', str(x), str(1650 - dy) if dy > 0 else str(900 - dy), '450'); time.sleep(1.2)
def atras(): sh('shell', 'input', 'keyevent', '4'); time.sleep(1.4)
def cerrar():
    for _ in range(4):
        if buscar(r'\| Malla$'): return
        atras()
AV = {'mallas_programa': 'quimica', 'malla_iq_novedades_visto': '5.0',
  'malla_iq_visual_v7': json.dumps({'PQ': 'approved', 'LTB': 'approved', 'OHI': 'approved', 'PAQ': 'approved', 'AL': 'approved', 'CI': 'approved', 'FM': 'failed', 'LPAQ': 'approved', 'BIO': 'approved', 'L1': 'approved'}),
  'calc_iq_history_v7': json.dumps([{'id': 1, 'materias': [{'materiaId': 'CD', 'nombre': 'Cálculo Diferencial', 'nota': 4.1, 'creds': 4}, {'materiaId': 'IIQ', 'nombre': 'Intro. Ing. Química', 'nota': 4.6, 'creds': 3}]}, {'id': 2, 'materias': [{'materiaId': 'ED', 'nombre': 'Ecuaciones Diferenciales', 'nota': 3.8, 'creds': 4}]}]),
  'horario_iq_v1': json.dumps([{'key': 'a', 'codigo': '2015714', 'nombre': 'Fluidos', 'grupo': '1', 'slots': [{'d': 'MAR', 's': 420, 'e': 540, 'salon': '453-201'}, {'d': 'JUE', 's': 420, 'e': 540, 'salon': '453-201'}]},
    {'key': 'b', 'codigo': '1000017', 'nombre': 'Fundamentos de electricidad y magnetismo', 'grupo': '4', 'slots': [{'d': 'LUN', 's': 660, 'e': 780, 'salon': '404-105'}, {'d': 'MIE', 's': 660, 'e': 780, 'salon': '404-105'}]}])}
SEM = base64.b64encode(json.dumps(AV).encode()).decode()
def abrir(forma, modo, color, semilla=True):
    sh('shell', 'am', 'force-stop', PK); time.sleep(1)
    a = ['shell', 'am', 'start', '-n', PK + '/.MainActivity', '--ei', 'fondo', str(forma), '--es', 'modo', modo, '--es', 'color', "'" + ('Blanco y negro' if color == 'Nord' else color) + "'", '--ez', 'nord', 'true' if color == 'Nord' else 'false']
    if semilla: a += ['--es', 'semilla', SEM]
    sh(*a)
def lista():
    # La portada con la cifra y la barra: ya cargó
    for _ in range(25):
        n = nodos(); j = ' '.join(t + d for t, d, _ in n)
        if 'Portada:' in j and '40 de' in j and any(d == 'Malla' for _, d, _ in n): return True
        if 'Portada:' not in j and any(d == 'Malla' for _, d, _ in n): return False
        time.sleep(1)
    print('la portada no cargó', flush=True); return False
def entrar(k):
    lista(); time.sleep(2)
    foto(k + '-portada', False); tocar(r'\| Portada:', 2.5)
def elegir(k):
    tocar(r'Agregar materia', 1.8, y0=300, y1=1900)
    for _ in range(3):
        if tocar(r'Elegir materia', 2, y0=300, y1=1900): return foto(k + '-elegir')
        desliza(250)
def estados(k):
    # La malla con los cinco estados a la vista: despacio, para que quede igual en todas
    desliza(1000); foto(k + '-malla3'); sh('shell', 'input', 'swipe', '900', '1000', '370', '1000', '1800'); time.sleep(1.5); foto(k + '-malla4')
def pestana(n): cerrar(); return tocar(r'\| ' + n + '$', 2.5)
def completo(forma, modo):
    k = f'{forma}-{modo}'
    sh('shell', 'pm', 'clear', PK); abrir(forma, modo, 'Luz verde', False); time.sleep(12)
    for _ in range(15):
        if buscar(r'Qu[ée] estudias'): break
        time.sleep(1.5)
    time.sleep(3); foto(k + '-bienvenida')
    tocar(r'Ingenier[ií]a Qu[ií]mica', 3, primero=True); time.sleep(5); foto(k + '-recorrido')
    sh('shell', 'pm', 'clear', PK); abrir(forma, modo, 'Luz verde'); time.sleep(14); lista(); time.sleep(4)
    for _ in range(3):
        abrir(forma, modo, 'Luz verde')
        if lista(): break
    entrar(k); foto(k + '-malla')
    desliza(700); foto(k + '-malla2')
    p = None
    for _ in range(4):
        p = buscar(r'C[áa]lculo Varias.*disponible$', 420, 1900)
        if p: break
        desliza(200)
    p = p or buscar(r'disponible$', 420, 1900)
    if p: sh('shell', 'input', 'swipe', *map(str, p + p), '900'); time.sleep(2); foto(k + '-conexiones'); cerrar()
    tocar(r'Más opciones de', y0=420, y1=1900); foto(k + '-menu'); cerrar()
    tocar(r'\| Ajustes$|^Ajustes \|', 2); foto(k + '-ajustes'); desliza(1000); foto(k + '-ajustes2')
    if tocar(r'Respaldo de tu avance', 2): foto(k + '-respaldo')
    cerrar(); tocar(r'\| Ajustes$|^Ajustes \|', 2); desliza(1000)
    if tocar(r'^Novedades', 3.5): foto(k + '-novedades')
    cerrar()
    if pestana('Promedio'):
        foto(k + '-promedio'); desliza(900); foto(k + '-promedio2')
        elegir(k)
    if pestana('Programa'):
        foto(k + '-programa')
        if tocar(r'C[áa]lculo integral', 6):
            for _ in range(20):
                if buscar(r'Grupo 1'): break
                time.sleep(1.5)
            foto(k + '-cupos')
    if pestana('Libre'): time.sleep(3); foto(k + '-libre')
    if pestana('Horario'):
        foto(k + '-horario')
        if tocar(r'Fluidos', 2, primero=True): foto(k + '-clase')
        cerrar(); desliza(1200); foto(k + '-horario2')
    if pestana('Info'): foto(k + '-info'); desliza(1000); foto(k + '-info2'); desliza(1300); foto(k + '-info3')
    pestana('Malla'); estados(k)
    if tocar(r'\| Buscar', 2.2): foto(k + '-buscar')
    cerrar(); [sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300') for _ in range(4)]; time.sleep(1.5)
    if tocar(r'Planificar', 3.5): foto(k + '-plan'); desliza(700); foto(k + '-plan2'); desliza(-800); desliza(-800); tocar(r'Salir de planificar', 2)
def video(forma, modo):
    # De la portada a la malla y un paseo por las pestañas, para ver el paso
    abrir(forma, modo, 'Luz verde'); lista(); time.sleep(3)
    pos = {n: buscar(r'\| ' + n + '$') for n in ['Promedio', 'Horario', 'Malla']}
    rec = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '11', '--size', '540x1200', '--bit-rate', '3000000', '/sdcard/v.mp4']); time.sleep(1.8)
    sh('shell', 'input', 'swipe', '540', '1500', '540', '500', '420'); time.sleep(2.4)
    for n in pos:
        if pos[n]: tap(pos[n]); time.sleep(1.7)
    rec.wait(); time.sleep(1); subprocess.run(['adb', 'pull', '/sdcard/v.mp4', f'{OUT}/{forma}-{modo}.mp4'])
def corto(cs):
    sh('shell', 'pm', 'clear', PK); abrir(0, 'noche', 'Luz verde'); time.sleep(10); lista(); time.sleep(3); abrir(0, 'noche', 'Luz verde'); lista()
    for c in cs:
        if c.startswith('giro'):
            # Girar el teléfono y volver: la luz sigue abajo y a todo el ancho; y letra del sistema en grande
            _, forma, modo = c.split(':'); k = f'{forma}-{modo}'; abrir(int(forma), modo, 'Luz verde'); entrar(k + '-x')
            for r in ('1', '0'): sh('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0'); sh('shell', 'settings', 'put', 'system', 'user_rotation', r); time.sleep(3); foto(k + '-giro' + r)
            sh('shell', 'settings', 'put', 'system', 'font_scale', '1.3'); time.sleep(3); abrir(int(forma), modo, 'Luz verde'); entrar(k + '-grande'); foto(k + '-grande-malla')
            if pestana('Promedio'): foto(k + '-grande-promedio')
            sh('shell', 'settings', 'put', 'system', 'font_scale', '1.0'); time.sleep(3); continue
        if c.startswith('estados'):
            _, forma, modo = c.split(':'); k = f'{forma}-{modo}'; abrir(int(forma), modo, 'Luz verde'); entrar(k + '-x'); desliza(700); estados(k)
            sh('shell', 'input', 'swipe', '900', '1000', '390', '1000', '1800'); time.sleep(1.5); foto(k + '-malla5'); continue
        if c.startswith('elegir'):
            _, forma, modo = c.split(':'); abrir(int(forma), modo, 'Luz verde'); lista()
            if pestana('Promedio'): desliza(900); elegir(f'{forma}-{modo}')
            continue
        forma, modo, color = c.split(':'); color = color.replace('_', ' '); k = f'{forma}-{modo}-{color.lower().replace(" ", "")}'
        abrir(forma, modo, color); entrar(k); foto(k + '-malla')
        if color == 'Coral': estados(k)
        if color == 'Nord' or color == 'Blanco y negro':
            for t in ['Promedio', 'Programa', 'Horario', 'Info']:
                if pestana(t): foto(k + '-' + t.lower())
            pestana('Malla'); tocar(r'\| Ajustes$|^Ajustes \|', 2); foto(k + '-ajustes'); cerrar()
def ventanas(modo):
    # Con el ancho de un Galaxy (384 dp), para poner al lado de la página donde se opina
    k = 'v-' + modo; sh('shell', 'wm', 'density', '450'); sh('shell', 'pm', 'clear', PK); abrir(1, modo, 'Luz verde'); time.sleep(12); lista(); time.sleep(3)
    for _ in range(3):
        abrir(1, modo, 'Luz verde')
        if lista(): break
    entrar(k); foto(k + '-malla')
    if tocar(r'Líneas entre materias', 1.5): desliza(500); foto(k + '-lineas'); [sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300') for _ in range(3)]; tocar(r'Líneas entre materias', 1)
    for t in ['Promedio', 'Programa', 'Libre', 'Horario', 'Info']:
        if pestana(t): time.sleep(2); foto(k + '-' + t.lower())
    if pestana('Libre') and tocar(r'Prácticas o pasantía', 3): foto(k + '-grado')
    for rx, n in ((r'^Cambiar de carrera', 'carrera'), (r'^Comentarios', 'comentarios'), (r'^Inv[ií]tame', 'cafe'), (r'^Novedades', 'novedades')):
        pestana('Malla'); tocar(r'\| Ajustes$|^Ajustes \|', 2)
        if n == 'carrera': foto(k + '-ajustes')
        for _ in range(3):
            if tocar(rx, 4, t=1): foto(k + '-' + n); break
            desliza(700)
        else: foto(k + '-sin-' + n)
    pestana('Malla'); tocar(r'\| Buscar', 2.2); foto(k + '-buscar'); cerrar()
    if tocar(r'Planificar', 3.5): foto(k + '-plan')
sh('shell', 'settings', 'put', 'secure', 'immersive_mode_confirmations', 'confirmed'); sh('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1')
if sys.argv[1] == 'completo': completo(int(sys.argv[2]), sys.argv[3]); video(int(sys.argv[2]), sys.argv[3])
elif sys.argv[1] == 'ventanas': ventanas(sys.argv[2])
else: corto(sys.argv[2:])
c = sh('logcat', '-d', '-b', 'crash'); print('CIERRE\n' + c[-2500:] if PK in c else 'sin cierres', flush=True)

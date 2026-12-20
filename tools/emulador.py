# Recorre la app instalada en el emulador y guarda capturas (para revisar la parte nativa en CI).
import re, subprocess, sys, time, os
OUT = 'nativo'; os.makedirs(OUT, exist_ok=True)
def sh(*a): return subprocess.run(['adb', *a], capture_output=True, text=True).stdout
def foto(n): time.sleep(1.2); subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}.png', shell=True)
def nodos():
    sh('shell', 'uiautomator', 'dump', '/sdcard/v.xml'); x = sh('shell', 'cat', '/sdcard/v.xml')
    r = []
    for m in re.finditer(r'<node [^>]*>', x):
        t = m.group(0)
        g = lambda k: (re.search(k + r'="([^"]*)"', t) or [None, ''])[1]
        b = re.findall(r'\d+', g('bounds'))
        if len(b) == 4: r.append((g('text') + ' | ' + g('content-desc'), [int(v) for v in b]))
    return r
def buscar(rx):
    for t, b in nodos():
        if re.search(rx, t, re.I): return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
def asegurar():
    # Si la app quedó atrás (un «atrás» de más), se vuelve a abrir sin perder el recorrido
    if 'com.saerling.mallas' not in sh('shell', 'dumpsys', 'window', 'windows').split('mCurrentFocus', 1)[-1][:200]:
        sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); time.sleep(5)
def esperar(rx, t=15):
    for _ in range(t):
        if buscar(rx): return True
        time.sleep(1)
    print('no apareció', rx); return False
def tocar(rx, largo=False):
    asegurar()
    p = buscar(rx)
    if not p: print('no encontré', rx); return False
    if largo: sh('shell', 'input', 'swipe', str(p[0]), str(p[1]), str(p[0]), str(p[1]), '900')
    else: sh('shell', 'input', 'tap', str(p[0]), str(p[1]))
    return True
sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); time.sleep(0.4)
subprocess.run(f'adb exec-out screencap -p > {OUT}/00-entrada.png', shell=True); time.sleep(13)
foto('01-arranque')
# Portada del lab: elegir Ingeniería Química si aparece
for _ in range(3):
    if buscar(r'créditos,'): break
    tocar(r'Ingenier[ií]a Qu[ií]mica') or tocar(r'Empezar|Comenzar|Entrar|Continuar'); time.sleep(3)
if tocar(r'Entrar a la malla'): time.sleep(2)
foto('02-malla')
sh('shell', 'input', 'swipe', '540', '1700', '540', '700', '400'); foto('03-malla-abajo')
tocar(r'créditos,'); foto('04-toque')
tocar(r'créditos,', largo=True); foto('05-foco')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
tocar(r'Más opciones de'); foto('06-menu')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
# Toques sueltos: leyenda, KPI, botones de la cabecera (incluso los que «no hacen nada»)
for rx in [r'Promedio,|\| Promedio [0-9]', r'Bloqueada', r'Plan', r'Lista']:
    if tocar(rx): time.sleep(1); foto('06x-' + re.sub(r'[^a-z]', '', rx.lower())[:10]); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1)
time.sleep(1.5); tocar(r'\| Ajustes$'); foto('07-ajustes')
# Apariencia nativa: modo día, automático, un color, restablecer y de vuelta a noche
tocar(r'^D[ií]a \|'); time.sleep(1.5); foto('07a-dia')
tocar(r'^Autom[áa]tico \|'); time.sleep(1.5)
tocar(r'^Azul \|'); time.sleep(1.5); foto('07a2-azul')
tocar(r'^Restablecer colores'); time.sleep(1)
tocar(r'^Noche \|'); time.sleep(1.5)
tocar(r'Buscar actualizaciones'); time.sleep(0.6); foto('07b-buscando'); time.sleep(4); foto('07c-buscado')
tocar(r'Respaldo de tu avance'); foto('07d-respaldo')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
tocar(r'\| Ajustes$'); time.sleep(1); tocar(r'Novedades'); time.sleep(2); foto('07e-novedades')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
# Ventana con recompensa: tema Nord a cambio del video de prueba de Google
asegurar(); esperar(r'\| Ajustes$'); tocar(r'\| Ajustes$'); time.sleep(1.5); tocar(r'\| Nord'); foto('07f-ventana')
open(f'{OUT}/ventana.txt', 'w').write('\n'.join(t for t, _ in nodos()))
if tocar(r'Ver video'):
    time.sleep(10); foto('07g-video'); time.sleep(32)
    for _ in range(3):
        if not tocar(r'[Cc]lose|[Cc]errar|Skip|Omitir'): sh('shell', 'input', 'keyevent', '4')
        time.sleep(3)
        if buscar(r'\| Malla$'): break
    foto('07h-nord')
for i, tab in enumerate(['Promedio', 'Programa', 'Libre', 'Horario', 'Info']):
    if tocar(r'\| ' + tab + '$'): foto(f'{8 + i:02d}-{tab.lower()}')
    if tab == 'Promedio':
        # Un semestre con una materia y su nota
        tocar(r'Añadir semestre'); time.sleep(1.5); tocar(r'Agregar materia'); time.sleep(1.5)
        tocar(r'Elegir materia'); foto('08b-elegir')
        tocar(r'Principios de Qu[ií]mica'); time.sleep(1.5)
        if tocar(r'^Nota|\| Nota'): sh('shell', 'input', 'text', '4.2'); time.sleep(1.5)
        sh('shell', 'input', 'keyevent', '4'); foto('08c-promedio-nota')
    if tab == 'Libre':
        time.sleep(4)
        if tocar(r'cr[ée]ditos|C[óo]digo'): time.sleep(2); foto('10b-libre-cupos'); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
    if tab == 'Horario':
        if tocar(r'Buscar|A[ñn]adir materia'): sh('shell', 'input', 'text', 'calculo'); time.sleep(2); foto('11b-horario-buscar'); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
sh('shell', 'input', 'swipe', '540', '1700', '540', '500', '400'); foto('12b-info-abajo')
sh('shell', 'input', 'swipe', '540', '1700', '540', '300', '400'); foto('12c-info-mas')
tocar(r'Ver modalidades|Copiar|Abrir'); time.sleep(1.5); foto('12d-info-boton'); asegurar()
tocar(r'\| Malla$'); foto('13-vuelta')
# Reapertura en frío: la entrada debe verse sin pantallazo blanco
sh('shell', 'am', 'force-stop', 'com.saerling.mallas'); time.sleep(1)
sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); time.sleep(0.5)
subprocess.run(f'adb exec-out screencap -p > {OUT}/13b-reentrada.png', shell=True); time.sleep(1)
subprocess.run(f'adb exec-out screencap -p > {OUT}/13c-reentrada.png', shell=True); time.sleep(8)
tocar(r'\| Buscar materia'); time.sleep(1); foto('15-buscar')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
sh('shell', 'cmd', 'uimode', 'night', 'yes'); time.sleep(3); foto('14-claro-oscuro')
open(f'{OUT}/consola.txt', 'w').write(sh('logcat', '-d', '-s', 'chromium:*'))
log = sh('logcat', '-d', '-b', 'crash'); open(f'{OUT}/crash.txt', 'w').write(log or 'sin cierres\n')
open(f'{OUT}/arbol.txt', 'w').write('\n'.join(t for t, _ in nodos()))
print(log[-3000:] if log else 'sin cierres')
sys.exit(1 if ('FATAL' in log and 'com.saerling.mallas' in log) else 0)

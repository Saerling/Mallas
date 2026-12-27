# Recorre la app instalada en el emulador y guarda capturas (para revisar la parte nativa en CI).
import re, subprocess, sys, time, os
OUT = 'nativo'; os.makedirs(OUT, exist_ok=True)
def sh(*a): return subprocess.run(['adb', *a], capture_output=True, text=True).stdout
def foto(n): time.sleep(1.2); subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}.png', shell=True)
def nodos():
    x = ''
    for _ in range(3):   # con animaciones en curso el volcado a veces sale vacío: se reintenta
        sh('shell', 'rm', '-f', '/sdcard/v.xml'); sh('shell', 'uiautomator', 'dump', '/sdcard/v.xml'); x = sh('shell', 'cat', '/sdcard/v.xml')
        if '<node' in x: break
        time.sleep(1)
    r = []
    for m in re.finditer(r'<node [^>]*>', x):
        t = m.group(0)
        g = lambda k: (re.search(k + r'="([^"]*)"', t) or [None, ''])[1]
        b = re.findall(r'\d+', g('bounds'))
        if len(b) == 4: r.append((g('text') + ' | ' + g('content-desc'), [int(v) for v in b]))
    return r
def buscar(rx):
    # La interfaz nativa va encima de la página: si el texto está en las dos, se toca el último (el nativo)
    r = None
    for t, b in nodos():
        if re.search(rx, t, re.I) and b[2] > b[0] and b[3] > b[1]: r = ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
    return r
def ensenar(n):
    # Ráfaga de capturas en el arranque en frío: la entrada animada (ícono, bolitas, anillo, «Mallas», círculo que abre)
    t0 = time.time()
    for i, t in enumerate([0.3, 0.7, 1.1, 1.5, 2.0, 2.6, 3.4, 4.5, 6.0, 8.0]):
        time.sleep(max(0, t - (time.time() - t0)))
        subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}-{i:02d}.png', shell=True)
def atras_si_hace_falta():
    # Atrás solo si algo quedó abierto encima (sin la barra de pestañas): en la Malla sola, atrás cierra la app
    if not buscar(r'\| Malla$'): sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
def asegurar():
    # Si el sistema del emulador muestra «X isn't responding» (el launcher, no la app), se elige «Wait» y se sigue
    foco = sh('shell', 'dumpsys', 'window', 'windows').split('mCurrentFocus', 1)[-1][:200]
    if 'Not Responding' in foco or 'Application Error' in foco:
        p = buscar(r'^Wait|^Esperar')
        if p: print('aviso del sistema cerrado:', foco.strip()[:80]); sh('shell', 'input', 'tap', str(p[0]), str(p[1])); time.sleep(1.5)
        foco = sh('shell', 'dumpsys', 'window', 'windows').split('mCurrentFocus', 1)[-1][:200]
    # Si la app quedó atrás (un «atrás» de más), se vuelve a abrir sin perder el recorrido
    if 'com.saerling.mallas' not in foco:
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
def rafaga(n, cmd, tiempos):
    # Lanza un gesto sin esperar a que termine y va capturando mientras anima (tinta, trazos, cifras que ruedan)
    t0 = time.time(); subprocess.Popen(['adb', 'shell', *cmd])
    for i, t in enumerate(tiempos):
        time.sleep(max(0, t - (time.time() - t0)))
        subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}-{i:02d}.png', shell=True)
def portada():
    # Al abrir, la portada va antes de la malla: se espera a que la malla esté lista y se entra tocando
    for _ in range(14):
        if any('Portada:' in s for s, _ in nodos()): tocar(r'Portada:'); time.sleep(1.5)
        if buscar(r'\| Malla$') and not any('Portada:' in s for s, _ in nodos()): return True
        if buscar(r'Qu[ée] estudias'): return True
        time.sleep(1.5)
    print('la portada no se fue'); return False
def visible(rx):
    # Centro de un nodo que esté de verdad en pantalla (no tapado por la barra de abajo)
    for t, b in nodos():
        if re.search(rx, t, re.I) and b[2] > b[0] and 300 < b[1] and b[3] < 1900: return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
    return None
def entrar_quimica():
    # En la portada, el «Entrar» de la tarjeta de Ingeniería Química (el primero debajo de su título)
    y0 = None
    for t, b in nodos():
        if y0 is None and re.search(r'Ingenier[ií]a Qu[ií]mica', t): y0 = b[1]
        elif y0 is not None and re.search(r'Entrar', t) and b[1] > y0 and b[2] > b[0]:
            sh('shell', 'input', 'tap', str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); return True
    return False
# El emulador a veces muestra «Pixel Launcher isn't responding» y tapa todo (el árbol sale vacío): se ocultan esos avisos del sistema
sh('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1')
sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity')
ensenar('00-entrada'); time.sleep(5)
foto('01-arranque')
# Primera vez (instalación limpia): «¿Qué estudias?» nativo, elegir carrera y el recorrido con el paso A/B
if esperar(r'Qu[ée] estudias', 25):
    foto('b01-bienvenida')
    open(f'{OUT}/bienvenida.txt', 'w').write('\n'.join(t for t, _ in nodos()))
    if tocar(r'^Doble titulaci[óo]n'): time.sleep(1); tocar(r'Ingenier[ií]a Qu[ií]mica, '); time.sleep(1); foto('b02-doble'); tocar(r'^Una carrera'); time.sleep(1)
    if tocar(r'Buscar carrera'): time.sleep(1); sh('shell', 'input', 'text', 'quim'); time.sleep(1.5); foto('b03-buscar'); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
    tocar(r'Ingenier[ií]a Qu[ií]mica, '); time.sleep(0.4); foto('b04-eligiendo')
    if esperar(r'Recorrido, paso 1', 20):
        time.sleep(1.5); foto('b05-paso1')
        tocar(r'^Siguiente'); time.sleep(1.2)
        # Las dos cajitas animadas en bucle (A: la malla se atenúa y se trazan las líneas; B: sube la tarjeta flotante)
        rafaga('b06-ab', ['input', 'keyevent', '0'], [0.3, 0.9, 1.5, 2.1, 2.7, 3.3])
        open(f'{OUT}/recorrido-ab.txt', 'w').write('\n'.join(t for t, _ in nodos()))
        if tocar(r'Opci[óo]n A'): time.sleep(0.35); subprocess.run(f'adb exec-out screencap -p > {OUT}/b07-elegida-a.png', shell=True)
        time.sleep(1.5); print('elegir A no salta el paso:', bool(buscar(r'Recorrido, paso 2')))
        tocar(r'^Siguiente'); time.sleep(1.2); foto('b08-paso3')
        for n in ['b09-paso4', 'b10-paso5', 'b11-paso6']:
            tocar(r'^Siguiente'); time.sleep(1.2); foto(n)
        tocar(r'^Empezar'); time.sleep(1.5)
    # Modo A de verdad: la presión larga resalta en la propia malla (atenuada, con las líneas trazándose)
    p = None
    time.sleep(1); asegurar()
    for paso in range(5):
        p = visible(r'créditos,')
        if p: break
        sh('shell', 'input', 'swipe', '540', '1500', '540', '1100', '300'); time.sleep(1)
    if not p:
        # Respaldo: cualquier tarjeta de materia que esté en pantalla
        for t, b in nodos():
            if re.search(r'créditos,', t, re.I) and b[2] > b[0] and 200 < b[1] and b[3] < 2100: p = ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2); break
    if not p: print('modo A: no encontré una materia en pantalla')
    if p:
        rafaga('b12-modo-a', ['input', 'swipe', str(p[0]), str(p[1]), str(p[0]), str(p[1]), '900'], [1.0, 1.15, 1.3, 1.5, 1.8, 2.4])
        time.sleep(1); foto('b12-modo-a')
        open(f'{OUT}/modo-a.txt', 'w').write('\n'.join(t for t, _ in nodos()))
        tocar(r'^Listo'); time.sleep(1); foto('b13-modo-a-listo')
    # Ajustes: «Al mantener presionado» A/B y «Ver recorrido otra vez»
    sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1)
    asegurar(); esperar(r'(^|\| )Ajustes( \|)?\s*$', 6); tocar(r'(^|\| )Ajustes( \|)?\s*$'); time.sleep(1.5)
    sh('shell', 'input', 'swipe', '700', '1700', '700', '500', '400'); time.sleep(1.2)
    esperar(r'Al mantener presionado', 6); foto('b14-ajustes-presion')
    tocar(r'B · En una hoja'); time.sleep(1); foto('b15-ajustes-b')
    if tocar(r'Ver recorrido otra vez'): time.sleep(2.5); foto('b16-recorrido-otra-vez'); tocar(r'^Saltar'); time.sleep(1.2)
    atras_si_hace_falta()
else: print('no apareció la bienvenida nativa')
# Portada del lab: elegir Ingeniería Química si aparece
for _ in range(3):
    if buscar(r'créditos,'): break
    asegurar(); entrar_quimica() or tocar(r'Ingenier[ií]a Qu[ií]mica') or tocar(r'Empezar|Comenzar|Continuar'); time.sleep(3)
portada(); esperar(r'créditos,', 10)
if tocar(r'Entrar a la malla'): time.sleep(2)
foto('02-malla')
# Aprobar con tinta desde el dedo y el porcentaje que rueda: se baja lo justo para ver una disponible y la frase
for paso in range(3):
    p = visible(r'disponible$')
    if p: break
    sh('shell', 'input', 'swipe', '540', '1500', '540', '1100', '300'); time.sleep(1)
if p:
    rafaga('02a-aprobar', ['input', 'tap', str(p[0]), str(p[1])], [0.15, 0.3, 0.45, 0.7, 1.0, 1.6])
    time.sleep(1.5); rafaga('02b-desmarcar', ['input', 'tap', str(p[0]), str(p[1])], [0.15, 0.3, 0.5, 1.0])
    time.sleep(1.5)
else: print('no hay disponible a la vista')
sh('shell', 'input', 'swipe', '540', '900', '540', '1900', '300'); time.sleep(1)
sh('shell', 'input', 'swipe', '540', '1700', '540', '700', '400'); foto('03-malla-abajo')
tocar(r'créditos,'); foto('04-toque')
p = buscar(r'créditos,')
if p:
    # La hoja de conexiones abriéndose: líneas que se trazan semestre por semestre
    rafaga('05-foco', ['input', 'swipe', str(p[0]), str(p[1]), str(p[0]), str(p[1]), '700'], [0.55, 0.7, 0.85, 1.0, 1.2, 1.5, 2.2])
    time.sleep(1); foto('05-foco')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
tocar(r'Más opciones de'); foto('06-menu')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
# Toques sueltos: leyenda, KPI, botones de la cabecera (incluso los que «no hacen nada»)
for rx in [r'Bloqueada', r'Disponibles']:
    if tocar(rx): time.sleep(1); foto('06x-' + re.sub(r'[^a-z]', '', rx.lower())[:10]); atras_si_hace_falta()
# Modo plan (la página entera con la barra nativa encima) y de vuelta a la Malla nativa
if tocar(r'Planificar'): time.sleep(2); foto('06y-plan'); tocar(r'Salir de planificar'); time.sleep(2)
sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1)
asegurar(); esperar(r'(^|\| )Ajustes( \|)?\s*$')
time.sleep(1.5); tocar(r'(^|\| )Ajustes( \|)?\s*$'); esperar(r'Restablecer colores', 6); foto('07-ajustes')
open(f'{OUT}/ajustes.txt', 'w').write('\n'.join(t for t, _ in nodos()))
# Apariencia nativa: modo día, un color, restablecer, automático y de vuelta a noche
tocar(r'^D[ií]a(\s|\|)'); time.sleep(2); foto('07a-dia')
# Día con el cajón cerrado: la Malla, Promedio y Horario en crema (y de vuelta a Ajustes)
sh('shell', 'input', 'keyevent', '4'); time.sleep(1.5); asegurar(); foto('07a-malla-dia')
if tocar(r'\| Promedio$'): foto('07a-promedio-dia')
if tocar(r'\| Horario$'): foto('07a-horario-dia')
tocar(r'\| Malla$'); time.sleep(1.5)
tocar(r'(^|\| )Ajustes( \|)?\s*$'); esperar(r'Restablecer colores', 6)
tocar(r'^Azul|\| Azul'); time.sleep(2); foto('07a2-azul')
tocar(r'^Restablecer colores'); time.sleep(2); foto('07a3-restablecer')
tocar(r'^Autom[áa]tico'); time.sleep(2); foto('07a4-automatico')
tocar(r'^Noche(\s|\|)'); time.sleep(2)
# Con «Al mantener presionado» y «Ver recorrido otra vez», el final del cajón queda más abajo: se baja antes
sh('shell', 'input', 'swipe', '700', '1700', '700', '500', '400'); time.sleep(1.2)
tocar(r'Buscar actualizaciones'); time.sleep(0.6); foto('07b-buscando'); time.sleep(4); foto('07c-buscado')
tocar(r'Respaldo de tu avance'); foto('07d-respaldo')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
tocar(r'(^|\| )Ajustes( \|)?\s*$'); time.sleep(1); tocar(r'Novedades'); time.sleep(2); foto('07e-novedades')
sh('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
# Ventana con recompensa: tema Nord a cambio del video de prueba de Google
asegurar(); esperar(r'(^|\| )Ajustes( \|)?\s*$'); tocar(r'(^|\| )Ajustes( \|)?\s*$'); time.sleep(1.5)
# Nord es la última muestra: se desliza la fila de colores hasta que Nord esté de verdad a la vista
# (el panel puede estar terminando de abrir y un solo deslizamiento a veces se queda corto)
esperar(r'^Azul|\| Azul', 6)
def muestras():
    return [(t, b) for t, b in nodos() if re.search(r'\| (Luz verde|Blanco|Azul|Esmeralda|Coral|[ÁA]mbar|Cian|Grafito|Nord)', t)]
for k in range(4):
    ms = muestras(); print('muestras', k, [(t.split('|')[1].strip()[:12], b) for t, b in ms])
    nord = [b for t, b in ms if '| Nord' in t and b[2] - b[0] > 150 and b[0] >= 0 and b[2] <= 1080]
    if nord: break
    vis = [b for t, b in ms if b[2] - b[0] > 40 and b[2] <= 1080]
    if vis:
        y = (vis[0][1] + vis[0][3]) // 2
        sh('shell', 'input', 'swipe', '880', str(y), '200', str(y), '400')
    time.sleep(1.2)
tocar(r'^Nord|\| Nord'); foto('07f-ventana')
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
        # Los cupos reales: se baja hasta la lista y se deja que el SIA conteste
        time.sleep(4); sh('shell', 'input', 'swipe', '540', '1700', '540', '700', '500'); time.sleep(45); foto('10a-libre-cupos')
        open(f'{OUT}/libre-cupos.txt', 'w').write('\n'.join(t for t, _ in nodos()))
        if tocar(r'cr[ée]ditos|C[óo]digo'): time.sleep(2.5); foto('10b-libre-cupos'); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
    if tab == 'Horario':
        if tocar(r'Buscar|A[ñn]adir materia'): sh('shell', 'input', 'text', 'calculo'); time.sleep(2); foto('11b-horario-buscar'); sh('shell', 'input', 'keyevent', '4'); time.sleep(1)
        for _ in range(3):
            if buscar(r'\| Info$'): break
            sh('shell', 'input', 'keyevent', '4'); time.sleep(1.2)
        asegurar()
sh('shell', 'input', 'swipe', '540', '1700', '540', '500', '400'); foto('12b-info-abajo')
sh('shell', 'input', 'swipe', '540', '1700', '540', '300', '400'); foto('12c-info-mas')
tocar(r'Ver modalidades|Copiar|Abrir'); time.sleep(1.5); foto('12d-info-boton'); asegurar()
tocar(r'\| Malla$'); foto('13-vuelta')
# Reapertura en frío: la entrada debe verse sin pantallazo blanco
sh('shell', 'am', 'force-stop', 'com.saerling.mallas'); time.sleep(1)
def rafaga(n, cmd, tiempos):
    # Lanza un gesto sin esperar a que termine y va capturando mientras anima (tinta, trazos, cifras que ruedan)
    t0 = time.time(); subprocess.Popen(['adb', 'shell', *cmd])
    for i, t in enumerate(tiempos):
        time.sleep(max(0, t - (time.time() - t0)))
        subprocess.run(f'adb exec-out screencap -p > {OUT}/{n}-{i:02d}.png', shell=True)
def visible(rx):
    # Centro de un nodo que esté de verdad en pantalla (no tapado por la barra de abajo)
    for t, b in nodos():
        if re.search(rx, t, re.I) and b[2] > b[0] and 300 < b[1] and b[3] < 1900: return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
    return None
def entrar_quimica():
    # En la portada, el «Entrar» de la tarjeta de Ingeniería Química (el primero debajo de su título)
    y0 = None
    for t, b in nodos():
        if y0 is None and re.search(r'Ingenier[ií]a Qu[ií]mica', t): y0 = b[1]
        elif y0 is not None and re.search(r'Entrar', t) and b[1] > y0 and b[2] > b[0]:
            sh('shell', 'input', 'tap', str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); return True
    return False
sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity')
ensenar('13b-reentrada'); time.sleep(2)
rafaga('13c-deslizar', ['input', 'swipe', '540', '1700', '540', '700', '500'], [0.15, 0.35, 0.55, 0.8, 1.3]); portada()
tocar(r'\| Buscar'); time.sleep(1); foto('15-buscar')
# La lupa que se estira, con el teclado de verdad: el campo debe quedar encima
sh('shell', 'input', 'text', 'calculo'); time.sleep(1.2); foto('15b-buscar-calculo'); print('la búsqueda halla materias:', bool(buscar(r'C[áa]lculo Integral')))
tocar(r'C[áa]lculo Integral'); time.sleep(1.5); foto('15c-buscar-va'); atras_si_hace_falta(); time.sleep(1)
# Girar con la búsqueda abierta, ida y vuelta: ni se cae ni se sale
asegurar(); tocar(r'\| Buscar'); time.sleep(1); sh('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
for i, r in enumerate(['1', '0']): sh('shell', 'settings', 'put', 'system', 'user_rotation', r); time.sleep(2.5); foto('15d-gira-%d' % i)
print('la búsqueda sigue viva al girar:', bool(buscar(r'Cerrar la b[úu]squeda|Borrar'))); atras_si_hace_falta(); time.sleep(1)
# Cambiar de carrera en la hoja: una, y la doble con «Tu camino»
asegurar(); tocar(r'\| Malla$'); time.sleep(1); sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1)
if tocar(r'Carrera: '):
    time.sleep(1); foto('17-carrera-hoja'); tocar(r'Ingenier[ií]a Industrial, ')
    for i in range(6): subprocess.run(f'adb exec-out screencap -p > {OUT}/17b-cambio-{i:02d}.png', shell=True)
    time.sleep(3); foto('17c-industrial'); print('cambió a Industrial:', bool(buscar(r'Carrera: Ingenier[ií]a Industrial')))
    tocar(r'Carrera: '); time.sleep(1); tocar(r'^Doble titulaci[óo]n|\| Doble titulaci[óo]n'); time.sleep(1); foto('17d-doble'); tocar(r'Ingenier[ií]a Qu[ií]mica, '); time.sleep(1.5); foto('17e-camino')
    print('sale Tu camino:', bool(buscar(r'Entrar con las dos'))); tocar(r'Entrar con las dos'); time.sleep(4); foto('17f-dos')
    tocar(r'Carrera: '); time.sleep(1); tocar(r'^Una carrera|\| Una carrera'); time.sleep(.8); tocar(r'Ingenier[ií]a Qu[ií]mica, '); time.sleep(4); foto('17g-vuelta')
else: print('no hallé el nombre de la carrera')
asegurar(); time.sleep(1)
sh('shell', 'cmd', 'uimode', 'night', 'yes'); time.sleep(3); foto('14-claro-oscuro')
# Con «quitar animaciones» del sistema la entrada es solo un fundido corto (y nunca se queda pegada)
sh('shell', 'settings', 'put', 'global', 'animator_duration_scale', '0')
sh('shell', 'am', 'force-stop', 'com.saerling.mallas'); time.sleep(1)
sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); ensenar('16-reducida'); portada(); foto('16-reducida-malla')
sh('shell', 'settings', 'put', 'global', 'animator_duration_scale', '1')
# Video corto del recorrido (entrada, pestañas, aprobar, presión larga, Ajustes y Noche/Día).
# Primero se buscan las posiciones con el árbol (lento) y luego se graba con toques fijos, para que el video sea fluido.
def reinicio():
    sh('shell', 'am', 'force-stop', 'com.saerling.mallas'); time.sleep(1)
    sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); time.sleep(9); asegurar(); portada()
try:
    reinicio(); esperar(r'\| Malla$', 10)
    pos = {k: buscar(rx) for k, rx in [('promedio', r'\| Promedio$'), ('malla', r'\| Malla$')]}
    bajadas = 0
    for _ in range(3):
        if visible(r'disponible$'): break
        sh('shell', 'input', 'swipe', '540', '1500', '540', '1100', '300'); bajadas += 1; time.sleep(1.2)
    pos['aprobar'] = visible(r'disponible$'); pos['largo'] = visible(r'créditos,')
    sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1.5)
    esperar(r'(^|\| )Ajustes( \|)?\s*$', 6); pos['ajustes'] = buscar(r'(^|\| )Ajustes( \|)?\s*$')
    if pos['ajustes']:
        sh('shell', 'input', 'tap', *map(str, pos['ajustes'])); esperar(r'Restablecer colores', 6)
        pos['dia'] = buscar(r'^D[ií]a(\s|\|)'); pos['noche'] = buscar(r'^Noche(\s|\|)')
    print('posiciones del video:', pos, 'bajadas', bajadas)
    sh('shell', 'am', 'force-stop', 'com.saerling.mallas'); time.sleep(1)
    rec = subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', '60', '--size', '540x1200', '--bit-rate', '4000000', '/sdcard/recorrido.mp4'])
    time.sleep(1)
    def toque(k, espera=1.6):
        if pos.get(k): sh('shell', 'input', 'tap', *map(str, pos[k]))
        time.sleep(espera)
    sh('shell', 'am', 'start', '-n', 'com.saerling.mallas/.MainActivity'); time.sleep(5)
    time.sleep(7); sh('shell', 'input', 'swipe', '540', '1700', '540', '700', '450'); time.sleep(2.5)   # la portada se sube con el dedo; en el emulador el arranque en frío tarda: no se toca nada antes
    toque('promedio'); toque('malla')
    for _ in range(bajadas): sh('shell', 'input', 'swipe', '540', '1500', '540', '1100', '300'); time.sleep(1.2)
    toque('aprobar', 1.8)
    if pos.get('largo'): x, y = pos['largo']; sh('shell', 'input', 'swipe', str(x), str(y), str(x), str(y), '800'); time.sleep(2.2)
    atras_si_hace_falta()   # cierra la hoja de conexiones (en la Malla sola, atrás cerraría la app)
    toque('aprobar', 1.0)   # se desmarca para dejar el avance como estaba
    sh('shell', 'input', 'swipe', '540', '700', '540', '1900', '300'); time.sleep(1.5)
    toque('ajustes', 1.6); toque('dia', 2.2); toque('noche', 2.2)
    sh('shell', 'pkill', '-INT', 'screenrecord')   # con SIGINT el mp4 se cierra bien
    try: rec.wait(timeout=10)
    except Exception: rec.terminate()
    time.sleep(2); time.sleep(2)
    subprocess.run(['adb', 'pull', '/sdcard/recorrido.mp4', f'{OUT}/recorrido.mp4'])
    print('video:', os.path.getsize(f'{OUT}/recorrido.mp4') if os.path.exists(f'{OUT}/recorrido.mp4') else 'no se grabó')
except Exception as e:
    print('video falló:', e)
open(f'{OUT}/consola.txt', 'w').write(sh('logcat', '-d', '-s', 'chromium:*'))
log = sh('logcat', '-d', '-b', 'crash'); open(f'{OUT}/crash.txt', 'w').write(log or 'sin cierres\n')
open(f'{OUT}/arbol.txt', 'w').write('\n'.join(t for t, _ in nodos()))
print(log[-3000:] if log else 'sin cierres')
sys.exit(1 if ('FATAL' in log and 'com.saerling.mallas' in log) else 0)

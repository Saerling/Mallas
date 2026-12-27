# Copia la interfaz de la app a gen/ con los pocos cambios que pide el navegador. No toca la app.
import os, re, shutil
O = '../app/src/main/java/com/saerling/mallas/'; os.makedirs('gen', exist_ok=True)
def cambia(t, a, b, n=1):
    assert t.count(a) >= 1 and (n == 0 or t.count(a) == n), (t.count(a), a[:80]); return t.replace(a, b)
for f in 'Nativo Pantallas Horario Info Paneles Recompensa Signo Fondo Fluido Efectos Bienvenida'.split():
    t = open(O + f + '.kt').read()
    t = re.sub(r'^import androidx\.compose\.ui\.text\.font\.(Font|FontVariation)\n', '', t, flags=re.M)
    # Las piezas se anuncian: así, al opinar, se sabe qué se está señalando
    t = t.replace('import androidx.compose.ui.semantics.semantics\n', 'import com.saerling.mallas.pieza.semantics\n').replace('androidx.compose.ui.semantics.semantics', 'com.saerling.mallas.pieza.semantics')
    if f == 'Nativo':
        i = t.index('private fun geist(w: Int)'); j = t.index('fun ts(size: Int')
        t = t[:i] + '''val Geist = Letras.familia("geist", 400, 500, 600, 700)
val GeistMono = Letras.familia("mono", 400, 500, 600)
val Serif = Letras.serif()

''' + t[j:]
        t = cambia(t, 'BasicText(a, modifier, st, maxLines', 'BasicText(a, modifier.pieza(text.replace("*", "")), st, maxLines')
        t = cambia(t, 'BasicText(text, modifier, style.let', 'BasicText(text, modifier.pieza(text), style.let')
        t = cambia(t, 'return this.semantics { if (enabled)', 'return this.piezaToque().semantics { if (enabled)')
        t = cambia(t, 'if (px != null && Est.tab != "horario") MiniBarra(px, palB)', 'if (px != null && Est.tab != "horario") Box(Modifier.guia("mini")) { MiniBarra(px, palB)')
        t = cambia(t, '{ Portada.entrar(); a.ir("horario") }', '{ Portada.entrar(); a.ir("horario") } }')
        # Las opciones para escoger (27 dic): solo en la página de muestra
        t = cambia(t, '.toque { a.js("openProgramas()") }', '.toque { if (Opc.carrera > 0) Opc.abrirCarrera(a) else a.js("openProgramas()") }')
        t = cambia(t, """a.js("mallasNativo.ajuste('carrera')")""", """if (Opc.carrera > 0) Opc.abrirCarrera(a) else a.js("mallasNativo.ajuste('carrera')")""")
        t = cambia(t, '.toque { Tacto.tic(); a.js("mallasNativo.buscar()") }', '.toque { if (Opc.lupa > 0) Opc.abrirLupa() else { Tacto.tic(); a.js("mallasNativo.buscar()") } }')
        t = cambia(t, '        if (Est.recargando) Box(', '        OpcionesCapa(pal, a)\n        if (Est.recargando && Opc.elegida == null) Box(')
        t = cambia(t, 'm?.landing == true || Est.menu != null || Est.bienvenida', 'm?.landing == true || Est.menu != null || Est.bienvenida || Opc.tapa')
    for g, a, n in (('Nativo', '.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = Est.top + 12.dp', 'Ajustes'), ('Bienvenida', 'Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())', 'Bienvenida')):
        if f == g: t = cambia(t, a, a.replace('rememberScrollState()', f'DESPLAZAMIENTOS.getOrPut("{n}") {{ ScrollState(0) }}'))
    if f == 'Horario': t = cambia(t, r'l.estado.replace(Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}]\\s*"), "")', 'sinDibujos(l.estado)')
    # Lo que cada pantalla guarda para sí (búsquedas, desplegables): el índice también lo puede abrir
    for g, v, n, x in (('Horario', 'comparar', 'comparar', 'false'), ('Horario', 'busca', 'busca', '""'), ('Horario', 'fuentesAbiertas', 'fuentes', 'false'), ('Bienvenida', 'modo', 'bModo', '"una"'), ('Bienvenida', 'q', 'bBusca', '""')):
        if f == g: t = cambia(t, f'var {v} by remember {{ mutableStateOf({x}) }}', f'var {v} by Vivo.{n}')
    if f == 'Bienvenida':
        for v in ('principal', 'segunda'): t = cambia(t, f'var {v} by remember {{ mutableStateOf<String?>(null) }}', f'var {v} by Vivo.{v}')
    if f in ('Signo', 'Efectos', 'Bienvenida'): t = re.sub(r'^@file:OptIn.*\n', '', t, flags=re.M) if f == 'Signo' else t
    open('gen/' + f + '.kt', 'w').write(t)
shutil.copy('opciones/Opciones.kt', 'gen/Opciones.kt')
print('listo')

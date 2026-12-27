package com.saerling.mallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt


/* ============================================================================
   Cambiar de carrera (una hoja con las nueve) y buscar (la lupa que se estira). Las dos las escogió Juan el 27 de
   diciembre. Los datos los da la página: las carreras y su avance, «Tu camino» y la lista de la búsqueda.
   ============================================================================ */
@androidx.compose.runtime.Immutable data class PasoDt(val t: String, val s: String, val d: String, val st: String, val bar: Int)
@androidx.compose.runtime.Immutable data class Camino(val p: String, val s: String, val comunes: Map<String, Int>, val n: Int, val cr: Int, val ya: Int, val falta: Int, val pasos: List<PasoDt>, val fuente: String)
@androidx.compose.runtime.Immutable data class Hallazgo(val i: Int, val g: String, val t: String, val sub: String, val k: String)

object Elegir {
    var abierta by mutableStateOf(false)          // cambiar de carrera está abierto
    var busca by mutableStateOf(false)            // la búsqueda está abierta
    var carreras by mutableStateOf<List<Carrera>>(emptyList())
    var actual by mutableStateOf("")
    var doble by mutableStateOf<Pair<String, String>?>(null)
    var camino by mutableStateOf<Camino?>(null)
    var elegida by mutableStateOf<String?>(null)  // la que acabas de tocar, mientras llega su malla
    var hallazgos by mutableStateOf<List<Hallazgo>>(emptyList())
    var q by mutableStateOf("")
    var n by mutableIntStateOf(0); var bn by mutableIntStateOf(0)   // cuántas veces se abrió: cada vez empieza limpia
    /** Cómo se dibuja la pantalla mientras cambia: 0 = en su sitio, 1 = ya salió (se lee al dibujar, no recompone). */
    var vino = false                               // la página ya empezó a traerla
    var llega by mutableStateOf(false)            // la malla nueva ya está entrando
    /** Entre que se cierra la hoja y queda la malla nueva: el encabezado de paso manda. */
    val pasa get() = elegida != null && !abierta && Est.tab == "malla"
    val fuera = Animatable(0f)
    var lado = 1f
    val tapa: Boolean get() = abierta || busca || elegida != null

    fun abrirCarreras(o: JSONObject) {
        val l = o.optJSONArray("l") ?: return
        val x = (0 until l.length()).mapNotNull { i -> l.optJSONObject(i)?.let { c -> val s = c.optJSONArray("s")
            Carrera(c.optString("k"), c.optString("n"), c.optString("c"), c.optInt("cr"), c.optInt("m"), if (s == null) emptyList() else (0 until s.length()).map { s.optInt(it) }, c.optInt("p"), c.optString("b")) } }
        if (x.isEmpty() || elegida != null) return
        carreras = x; actual = o.optString("id"); val p = o.optString("dp"); val s = o.optString("ds"); doble = if (p.isNotBlank() && s.isNotBlank()) p to s else null
        camino = null; Est.foco = null; Est.focoA = null; Est.drawer = false; busca = false; n++; abierta = true
    }
    fun ponerCamino(o: JSONObject) {
        val c = o.optJSONObject("com"); val ps = o.optJSONArray("pasos")
        camino = Camino(o.optString("p"), o.optString("s"), if (c == null) emptyMap() else carreras.associate { it.k to c.optInt(it.k, -1) }, o.optInt("n"), o.optInt("cr"), o.optInt("ya"), o.optInt("falta"),
            if (ps == null) emptyList() else (0 until ps.length()).mapNotNull { i -> ps.optJSONObject(i)?.let { PasoDt(it.optString("t"), it.optString("s"), it.optString("d"), it.optString("st"), it.optInt("bar", -1)) } }, o.optString("fuente"))
    }
    fun abrirBusca(a: JSONArray) {
        hallazgos = (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { Hallazgo(i, it.optString("g"), it.optString("t"), it.optString("s"), it.optString("k")) } }
        if (hallazgos.isEmpty() || elegida != null) return
        Est.foco = null; Est.focoA = null; abierta = false; q = ""; bn++; busca = true
    }
    fun cierra() { abierta = false; busca = false }
    fun reiniciar() { abierta = false; busca = false; elegida = null; camino = null }
}

private val FRENA = SALIDA
private fun mezcla(a: Float, b: Float, t: Float) = a + (b - a) * t
/** Con movimiento reducido, todo llega de una. */
private suspend fun Animatable<Float, androidx.compose.animation.core.AnimationVector1D>.va(a: Float, c: androidx.compose.animation.core.AnimationSpec<Float>) { if (Est.reducido) snapTo(a) else animateTo(a, c) }

/** La malla vieja sale por la izquierda y la nueva entra por la derecha; el encabezado se queda quieto. */
fun Modifier.cambioDeMalla(): Modifier = drawWithContent {
    // Mientras cambia, el encabezado lo pone la hoja (quieto): el de la página se tapa para que no se vean dos
    if (Elegir.pasa && Elegir.fuera.value != 0f) clipRect(top = Est.top.toPx() + 64.dp.toPx()) { this@drawWithContent.drawContent() } else drawContent()
}.graphicsLayer { val f = Elegir.fuera.value; if (f != 0f) { translationX = -size.width * .16f * f * Elegir.lado; alpha = 1f - f } }

/** El encabezado se queda en su sitio mientras lo demás cambia: solo el nombre rueda. Es el hilo que une las dos mallas. */
@Composable
private fun Encabezado(pal: Pal, viejo: String, nuevo: String, visible: Boolean) {
    AnimatedVisibility(visible, enter = fadeIn(tween(1)), exit = fadeOut(tween(160))) {
        var nombre by remember { mutableStateOf(viejo) }; LaunchedEffect(nuevo) { if (nuevo != "") { delay(120); nombre = nuevo } }
        Row(Modifier.clearAndSetSemantics { }.padding(top = Est.top + 12.dp).padding(horizontal = 20.dp).fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).drawBehind { drawRect(Verde.A); drawImage(Luz.verde, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = .75f) }, contentAlignment = Alignment.Center) { SignoVivo(Color.White, 27.dp, false) }
            Spacer(Modifier.width(12.dp))
            androidx.compose.animation.AnimatedContent(nombre, Modifier.weight(1f), transitionSpec = { if (Est.reducido) fadeIn(tween(1)) togetherWithX fadeOut(tween(1)) else
                (androidx.compose.animation.slideInVertically(tween(360, easing = FRENA)) { it } + fadeIn(tween(240))) togetherWithX (androidx.compose.animation.slideOutVertically(tween(260, easing = FastOutLinearInEasing)) { -it } + fadeOut(tween(160)))
            }, label = "nombre") { n -> Box(Modifier.height(48.dp), contentAlignment = Alignment.CenterStart) { T(n, ts(16, 500, pal.text, -0.1f), max = 1) } }
            Spacer(Modifier.width(8.dp)); Redondo(P.gear, pal, 48.dp, "Ajustes") {}
        }
    }
}
private infix fun androidx.compose.animation.EnterTransition.togetherWithX(e: androidx.compose.animation.ExitTransition) = androidx.compose.animation.ContentTransform(this, e)

/** La forma de la malla que viene, con sus semestres de verdad, mientras la página trae las materias. */
@Composable
private fun Silueta(c: Carrera?, pal: Pal, visible: Boolean, modifier: Modifier) {
    AnimatedVisibility(visible && c != null, modifier, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
        val u = c ?: return@AnimatedVisibility
        val p = remember(u.k) { Animatable(0f) }; LaunchedEffect(u.k) { if (Est.reducido) p.snapTo(1f) else p.animateTo(1f, tween(620, easing = androidx.compose.animation.core.LinearEasing)) }
        Column(Modifier.fillMaxSize().padding(top = Est.top + 100.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) { TS("Tu malla", 40, pal.text, max = 1); Spacer(Modifier.height(10.dp)); T("${u.cr} créditos, ${u.mats} materias y ${u.sems.size} semestres.", ts(14, 400, pal.dim)) }
            Spacer(Modifier.height(22.dp))
            Canvas(Modifier.fillMaxWidth().height(470.dp)) {
                val w = 164.dp.toPx(); val g = 12.dp.toPx(); val h = 62.dp.toPx(); val mx = (u.sems.maxOrNull() ?: 1).coerceAtLeast(1)
                u.sems.take(3).forEachIndexed { i, cr -> val x = 20.dp.toPx() + i * (w + g); val n = (cr.toFloat() / mx * 6f).roundToInt().coerceIn(2, 6)
                    for (j in 0 until n) { val q = FRENA.transform(((p.value * 620f - i * 70f - j * 45f) / 300f).coerceIn(0f, 1f)); if (q <= 0f) continue
                        drawRoundRect(pal.surface, Offset(x, j * (h + g) + (1f - q) * 26.dp.toPx()), Size(w, h), CornerRadius(18.dp.toPx()), alpha = q * .9f) } }
            }
        }
    }
}

@Composable
fun ElegirCapa(pal: Pal, a: Acciones) {
    val sc = rememberCoroutineScope()
    /** Si es la de ahora, solo se cierra; si es otra, se llena de luz, sale lo viejo, se pide la nueva y entra cuando llega. */
    fun elegir(k: String, s: String?) {
        if (Elegir.elegida != null) return
        if (k == Elegir.actual && (if (s == null) Elegir.doble == null else Elegir.doble == (k to s))) { Tacto.tic(); Elegir.cierra(); return }
        Tacto.confirmar(); Elegir.llega = false; Elegir.vino = false; Elegir.elegida = k; val vez = Elegir.n
        sc.launch {
            delay(if (Est.reducido) 0 else 360); Elegir.abierta = false; delay(if (Est.reducido) 0 else 120)
            if (Elegir.elegida != k || Elegir.n != vez) return@launch
            Elegir.lado = 1f; Elegir.fuera.va(1f, tween(240, easing = FastOutLinearInEasing))
            a.js("window.mallasNativo && mallasNativo.cambiar(${JSONObject.quote(k)}, ${JSONObject.quote(s ?: "")})")
            // Si la página no contesta, la pantalla vuelve como estaba
            delay(3500); if (Elegir.elegida == k && Elegir.n == vez && !Elegir.vino) { Est.aviso = "No pude cambiar de malla" to "Vuelve a intentarlo"; Est.avisoN++; Elegir.elegida = null; Elegir.fuera.va(0f, tween(240)) }
        }
    }
    // La malla nueva llegó: entra por el otro lado y el encabezado de paso se retira
    LaunchedEffect(Est.recargando) {
        if (Est.recargando) Elegir.vino = true
        if (Est.recargando || Elegir.elegida == null) return@LaunchedEffect
        delay(if (Est.reducido) 0 else 380); Elegir.actual = Elegir.elegida ?: return@LaunchedEffect
        DESPLAZAMIENTOS.values.forEach { it.scrollTo(0) }
        Elegir.llega = true; Elegir.lado = -1f; Elegir.fuera.snapTo(1f)
        launch { Elegir.fuera.va(0f, tween(460, easing = FRENA)) }; delay(if (Est.reducido) 0 else 300); Elegir.elegida = null
    }
    // La pantalla nunca se queda corrida si el cambio se corta a la mitad
    LaunchedEffect(Elegir.elegida) { if (Elegir.elegida == null && Elegir.fuera.value != 0f && !Elegir.fuera.isRunning) Elegir.fuera.va(0f, tween(240)) }
    if (Elegir.elegida != null) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } })
    val nueva = Elegir.carreras.firstOrNull { it.k == Elegir.elegida }
    Silueta(nueva, pal, Elegir.pasa && !Elegir.llega, Modifier)
    Encabezado(pal, Elegir.carreras.firstOrNull { it.k == Elegir.actual }?.n ?: "", nueva?.n ?: "", Elegir.pasa)
    CarreraHoja(pal, a) { k, s -> elegir(k, s) }
    LupaEstira(pal, a)
}

@Composable
private fun Barritas(c: Carrera, col: Color, modifier: Modifier) = Canvas(modifier) {
    val mx = (c.sems.maxOrNull() ?: 1).coerceAtLeast(1); val n = c.sems.size.coerceAtLeast(1); val g = 2.dp.toPx(); val w = (size.width - g * (n - 1)) / n
    c.sems.forEachIndexed { i, cr -> val h = size.height * (.22f + .78f * cr / mx); drawRoundRect(col, Offset(i * (w + g), size.height - h), Size(w, h), CornerRadius(w * .35f)) }
}

// ---------- Cambiar de carrera ----------
@Composable
private fun CarreraHoja(pal: Pal, a: Acciones, ir: (String, String?) -> Unit) {
    var modo by remember(Elegir.n) { mutableStateOf(if (Elegir.doble != null) "doble" else "una") }
    var p by remember(Elegir.n) { mutableStateOf(Elegir.doble?.first) }; var s by remember(Elegir.n) { mutableStateOf(Elegir.doble?.second) }
    var lista by remember(Elegir.n) { mutableStateOf(true) }       // en doble titulación, con las dos elegidas se ve «Tu camino»
    fun pide() { if (p != null) a.js("window.mallasNativo && mallasNativo.camino(${JSONObject.quote(p!!)}, ${JSONObject.quote(s ?: "")})") }
    fun toca(k: String) {
        if (Elegir.elegida != null) return
        if (modo == "una") { ir(k, null); return }
        Tacto.tic(); when { p == null -> { p = k; s = null }; k == p -> { p = null; s = null }; else -> { s = k; lista = false } }; pide()
    }
    val corto = { k: String? -> Elegir.carreras.firstOrNull { it.k == k }?.corto ?: "" }
    LaunchedEffect(Elegir.n) { if (Elegir.abierta && modo == "doble") { pide(); if (s != null) lista = false } }
    val sc = remember(Elegir.n) { androidx.compose.foundation.ScrollState(0) }; LaunchedEffect(lista, modo) { sc.scrollTo(0) }
    HojaAbajo(Elegir.abierta, pal, { if (Elegir.elegida == null) Elegir.cierra() }, sc) {
        val conDos = modo == "doble" && !lista && p != null && s != null
        Eyebrow(if (conDos) "Doble titulación" else "Tu carrera", pal.faint); Spacer(Modifier.height(4.dp))
        if (conDos) TS("${corto(p)} y *${corto(s)}*", 32, pal.text, max = 2) else TS("¿A cuál te *pasas*?", 32, pal.text)
        Spacer(Modifier.height(14.dp))
        Segmentos(listOf("una" to "Una carrera", "doble" to "Doble titulación"), modo, pal) { m -> if (Elegir.elegida == null) { modo = m; if (m == "doble") { if (p == null) p = Elegir.actual; if (s != null) lista = false; pide() } } }
        if (conDos) VistaCamino(pal, corto(p), corto(s), Elegir.camino?.takeIf { it.p == p && it.s == s }, { Tacto.tic(); s = null; lista = true; pide() }) { ir(p!!, s) }
        else {
            val ayuda = if (modo != "doble") "" else if (p == null) "Toca primero tu carrera principal, la que estudias hoy." else "Ahora toca la segunda. En cada una ves cuántas materias comparte con ${corto(p)}."
            if (ayuda != "") { Spacer(Modifier.height(10.dp)); T(ayuda, ts(14, 500, pal.acento, lh = 20f)) }
            Spacer(Modifier.height(10.dp))
            Elegir.carreras.forEachIndexed { i, c -> Fila(c, pal, modo == "doble", p, corto(p)) { toca(c.k) }; if (i < Elegir.carreras.lastIndex) Spacer(Modifier.height(2.dp)) }
        }
    }
}
@Composable
private fun Fila(c: Carrera, pal: Pal, dos: Boolean, p: String?, principal: String, tocar: () -> Unit) {
    val aqui = !dos && c.k == Elegir.actual && Elegir.doble == null; val esP = dos && c.k == p; val va = Elegir.elegida == c.k
    val comun = if (dos && p != null && !esP) Elegir.camino?.takeIf { it.p == p }?.comunes?.get(c.k) ?: -1 else -1
    // La elegida se llena de luz desde tu dedo, igual que al aprobar una materia
    val luz = remember(c.k) { Animatable(0f) }; var dedo by remember { mutableStateOf(Offset.Zero) }; val caja = remember { arrayOf(Offset.Zero) }
    LaunchedEffect(va) { if (va) { dedo = Dedo.p - caja[0]; luz.snapTo(0f); luz.va(1f, tween(420, easing = FRENA)) } else luz.snapTo(0f) }
    val dato = (if (aqui) "TU CARRERA · " else if (esP) "PRINCIPAL · " else "") + if (comun >= 0) "$comun EN COMÚN" else "${c.cr} CR" + (if (aqui || esP) "" else " · ${c.mats} MAT") + if (c.pct > 0) " · ${c.pct}\u00a0%" else ""
    Row(Modifier.fillMaxWidth().onGloballyPositioned { caja[0] = it.boundsInWindow().topLeft }.clip(RoundedCornerShape(16.dp)).background(if (aqui || esP) pal.chip else Color.Transparent)
        .drawBehind { if (luz.value > 0f) clipPath(Path().apply { addOval(Rect(dedo, hypot(size.width, size.height) * luz.value)) }) { drawRect(Verde.A); drawImage(Luz.verde, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())) } }
        .semantics { contentDescription = "${c.n}, ${c.cr} créditos, ${c.pct} % completado" + (if (aqui) ", tu carrera de ahora" else if (esP) ", principal" else "") + if (comun >= 0) ", $comun materias en común con $principal" else ""; role = Role.Button; selected = aqui || esP }
        .toque(c.k, escala = .985f) { tocar() }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(c.n, ts(16, 600, if (va) Color.White else pal.text, -.2f, lh = 20f), max = 2)
            Spacer(Modifier.height(3.dp))
            T(dato, ts(12, 500, if (va) Color.White else if (aqui || esP) pal.acento else pal.dim, .3f, true), max = 2)
        }
        Spacer(Modifier.width(12.dp)); Barritas(c, if (va) Color.White else pal.text.copy(alpha = if (aqui || esP) .8f else .34f), Modifier.size(56.dp, 26.dp))
    }
}
/** Lo que implican las dos: las cifras, entrar, y los pasos de la doble titulación con su detalle. */
@Composable
private fun VistaCamino(pal: Pal, p: String, s: String, c: Camino?, cambiar: () -> Unit, entrar: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf((c?.n?.toString() ?: "···") to "materias en común" + if (c != null) " (${c.cr} cr.)" else "", (c?.ya?.toString() ?: "···") to "créditos que ya llevas de $s", (c?.let { "~${it.falta}" } ?: "···") to "créditos por hacer en la segunda").forEach { (v, t) ->
            Column(Modifier.weight(1f)) { TS(v, 32, pal.text, max = 1); T(t, ts(13, 400, pal.dim, lh = 17f)) } }
    }
    Row(Modifier.padding(top = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.height(52.dp).clip(CircleShape).background(pal.chip).semantics { role = Role.Button }.toque("otra") { if (Elegir.elegida == null) cambiar() }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { T("Cambiar", ts(15, 500, pal.text), max = 1) }
        Box(Modifier.weight(1f).height(52.dp).clip(CircleShape).background(pal.ink).semantics { role = Role.Button }.toque("dos") { entrar() }, contentAlignment = Alignment.Center) { T("Entrar con las dos", ts(16, 600, pal.inkOn), max = 1) }
    }
    if (c == null || c.pasos.isEmpty()) return
    var ab by remember(c.p, c.s) { mutableIntStateOf(c.pasos.indexOfFirst { it.st == "cur" }) }
    Spacer(Modifier.height(22.dp)); TS("Tu *camino*", 26, pal.text); Spacer(Modifier.height(6.dp))
    c.pasos.forEachIndexed { i, x ->
        val hecho = x.st == "done"; val on = ab == i
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).semantics { role = Role.Button; stateDescription = if (on) "Abierto" else "Cerrado" }.toque("paso$i", escala = .99f) { Tacto.tic(); ab = if (on) -1 else i }.padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(if (x.st == "cur") pal.acento else pal.chip), contentAlignment = Alignment.Center) {
                if (hecho) Ico(P.check, pal.text, 15.dp, 2.2f) else T("${i + 1}", ts(13, 600, if (x.st == "cur") pal.sheet else pal.dim), max = 1) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(x.t, ts(16, 600, pal.text, -.2f, lh = 20f)); Spacer(Modifier.height(2.dp)); T(x.s, ts(14, 400, pal.dim, lh = 19f))
                if (x.bar >= 0 && !hecho) Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(pal.chip)) { Box(Modifier.fillMaxWidth(x.bar / 100f).height(6.dp).clip(CircleShape).background(pal.acento)) }
                AnimatedVisibility(on, enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(240, easing = FRENA)), exit = fadeOut(tween(100)) + androidx.compose.animation.shrinkVertically(tween(180))) { T(x.d, ts(14, 400, pal.text, lh = 21f), Modifier.padding(top = 8.dp)) }
            }
        }
    }
    if (c.fuente != "") T(c.fuente, ts(12, 400, pal.faint, lh = 17f), Modifier.padding(top = 10.dp))
}

// ---------- Buscar: la lupa se estira ----------
private val ICONOS = listOf("día/noche" to P.tema, "Cambiar de carrera" to P.carrera, "Actualizar cupos" to P.volver, "Copiar horario" to P.agrup, "Imprimir" to P.horario, "Exportar" to P.upd, "Importar" to P.upd, "novedades" to P.novedades, "comentarios" to P.comentarios, "café" to P.comentarios)
private fun icono(h: Hallazgo) = when (h.g) { "Pestañas" -> TABS.firstOrNull { h.t.startsWith(it.second) }?.let { TAB_ICON[it.first] } ?: P.malla
    "Materias" -> if (h.k.startsWith("ok ")) P.check else P.agrup
    else -> ICONOS.firstOrNull { h.t.contains(it.first) }?.second ?: P.agrup }

@Composable
private fun Filas(l: List<Hallazgo>, q: String, pal: Pal, p: (Int) -> Float, correr: (Hallazgo) -> Unit) {
    if (l.isEmpty()) T("Nada con «${q.trim()}».", ts(15, 400, pal.dim), Modifier.padding(horizontal = 12.dp, vertical = 18.dp))
    l.forEachIndexed { i, h ->
        if (i == 0 || l[i - 1].g != h.g) Eyebrow(h.g, pal.faint, Modifier.graphicsLayer { alpha = p(i) }.padding(start = 12.dp, top = if (i == 0) 6.dp else 16.dp, bottom = 6.dp))
        Row(Modifier.fillMaxWidth().graphicsLayer { val v = p(i); alpha = v; translationY = (1f - v) * 16.dp.toPx() }.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).semantics { role = Role.Button }.toque(h.i, escala = .985f) { correr(h) }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(icono(h), pal.text, 20.dp, 1.9f); Spacer(Modifier.width(13.dp)); T(h.t, ts(16, 500, pal.text, -.15f), Modifier.weight(1f), max = 2); if (h.sub != "") { Spacer(Modifier.width(8.dp)); T(h.sub, ts(13, 400, pal.dim), Modifier.weight(.8f, fill = false), max = 2, align = androidx.compose.ui.text.style.TextAlign.End) }
        }
    }
}
@Composable
private fun CampoBusca(q: String, pal: Pal, foco: FocusRequester, modifier: Modifier, ir: () -> Unit, en: (String) -> Unit) = Box(modifier, contentAlignment = Alignment.CenterStart) {
    if (q.isEmpty()) T("Materia, pestaña o acción", ts(16, 400, pal.dim), max = 1)
    BasicTextField(q, { en(it.take(50)) }, Modifier.fillMaxWidth().focusRequester(foco).semantics { contentDescription = "Busca una materia, pestaña o acción" }, singleLine = true, cursorBrush = SolidColor(pal.acento),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { ir() }), textStyle = ts(16, 400, pal.text))
}
/** Abre y cierra una búsqueda: 0 a 1, con lo que cada fila tarda en llegar. */
@Composable
private fun rememberAbre(abre: Float, dur: Int): Triple<Animatable<Float, *>, Animatable<Float, *>, Boolean> {
    val v = remember { Animatable(0f) }; val f = remember { Animatable(0f) }; var m by remember { mutableStateOf(false) }
    LaunchedEffect(Elegir.busca) {
        if (Elegir.busca) { m = true; launch { f.snapTo(0f); if (Est.reducido) f.snapTo(1f) else f.animateTo(1f, tween(dur, easing = androidx.compose.animation.core.LinearEasing)) }; if (Est.reducido) v.snapTo(1f) else v.animateTo(1f, spring(dampingRatio = abre, stiffness = 300f)) }
        else if (m) { launch { f.animateTo(0f, tween(90)) }; if (Est.reducido) v.snapTo(0f) else v.animateTo(0f, tween(260, easing = androidx.compose.animation.core.CubicBezierEasing(.4f, 0f, .2f, 1f))); m = false }
    }
    PideFrecuencia(Elegir.busca, 700)
    return Triple(v, f, m)
}
private fun fila(f: Float, i: Int, dur: Float) = FRENA.transform(((f * dur - 110f - min(i, 9) * 26f) / 260f).coerceIn(0f, 1f))

@Composable
private fun LupaEstira(pal: Pal, a: Acciones) {
    val (v, f, on) = rememberAbre(.82f, 640); val q = Elegir.q; val foco = remember { FocusRequester() }
    androidx.activity.compose.BackHandler(enabled = Elegir.busca) { Elegir.cierra() }
    if (!on) return
    LaunchedEffect(Elegir.bn) { delay(if (Est.reducido) 0 else 180); runCatching { foco.requestFocus() } }
    val d = LocalDensity.current.density
    val l = remember(q, Elegir.hallazgos) { val t = sinTildes(q.trim()); if (t.isEmpty()) Elegir.hallazgos.filter { it.g != "Materias" } else Elegir.hallazgos.filter { sinTildes(it.t + " " + it.sub + " " + it.k).contains(t) }.take(60) }
    fun corre(h: Hallazgo) { if (!Elegir.busca) return; Tacto.tic(); Elegir.cierra(); if (h.t.startsWith("Importar un respaldo")) a.importarRespaldo() else a.js("window.mallasNativo && mallasNativo.comando(${h.i})") }
    BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = "Buscar" }) {
        val W = constraints.maxWidth; val H = constraints.maxHeight
        val alto0 = remember(Elegir.bn, W) { H }                                   // sin teclado
        val caja = remember(Elegir.bn, W) { Guia.r["lupa"]?.takeIf { it.width > 1f && it.right <= W + 1f && it.bottom <= H + 1f } ?: Rect(W - 76f * d, H - 80f * d, W - 12f * d, H - 16f * d) }
        val der = (W - caja.right).coerceIn(8f * d, max(8f * d, (W - 300f * d) / 2f)); val dx = W - der   // al girar, la caja guardada puede ser la de antes
         val piso = if (H < alto0) 10f * d else alto0 - caja.bottom
        // Al salir o irse el teclado, el campo sube o baja con él en vez de saltar
        val salto = remember { mutableFloatStateOf(0f) }; val antes = remember { floatArrayOf(H - piso) }
        if (antes[0] != H - piso) { if (!Est.reducido) salto.floatValue += antes[0] - (H - piso); antes[0] = H - piso }
        LaunchedEffect(H) { if (salto.floatValue != 0f) androidx.compose.animation.core.animate(salto.floatValue, 0f, animationSpec = tween(260, easing = FRENA)) { x, _ -> salto.floatValue = x } }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = v.value.coerceIn(0f, 1f) }.background(pal.scrim).pointerInput(Unit) { detectTapGestures { Elegir.cierra() } })
        val lugar = H / d - (piso + caja.height) / d - Est.top.value - 24f
        // Los resultados crecen desde la barra hacia arriba
        Box(Modifier.align(Alignment.BottomCenter).padding(start = (der / d).dp, end = (der / d).dp, bottom = ((piso + caja.height) / d + 8f).dp).fillMaxWidth().graphicsLayer {
                val t = ((v.value - .25f) / .75f).coerceIn(0f, 1.05f); alpha = min(1f, t * 2f); scaleY = .5f + .5f * t; scaleX = .9f + .1f * t; transformOrigin = TransformOrigin(.9f, 1f); translationY = salto.floatValue }
            .sombra(FORMA_HOJA).clip(FORMA_HOJA).background(pal.sheet).filoDock(FORMA_HOJA, pal).pointerInput(Unit) { detectTapGestures { } }) {
            val sc = rememberScrollState(); LaunchedEffect(q) { sc.scrollTo(0) }
            Column(Modifier.heightIn(max = min(alto0 / d * .58f, max(96f, lugar)).dp).verticalScroll(sc).padding(10.dp)) { Filas(l, q, pal, { i -> fila(f.value, if (q.isEmpty()) max(0, 9 - i) else 0, 640f) }) { corre(it) } }
        }
        // La lupa: el mismo círculo, que se estira hacia la izquierda hasta ser el campo
        Row(Modifier.offset { val an = mezcla(caja.width, W - 2f * der, v.value); IntOffset((dx - an).roundToInt(), (H - piso - caja.height + salto.floatValue).roundToInt()) }.anchoDe { mezcla(caja.width, W - 2f * der, v.value) }.height((caja.height / d).dp).sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal).pointerInput(Unit) { detectTapGestures { } }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size((caja.width / d).dp), contentAlignment = Alignment.Center) { Ico(P.buscar, pal.text, 23.dp, 2f) }
            CampoBusca(q, pal, foco, Modifier.weight(1f).graphicsLayer { alpha = ((v.value - .45f) / .4f).coerceIn(0f, 1f) }, { if (q.isNotBlank()) l.firstOrNull()?.let { corre(it) } }) { Elegir.q = it }
            Box(Modifier.graphicsLayer { val t = ((v.value - .6f) / .4f).coerceIn(0f, 1f); alpha = t; rotationZ = (1f - t) * -90f }.size(48.dp).clip(CircleShape).semantics { contentDescription = if (q.isEmpty()) "Cerrar la búsqueda" else "Borrar"; role = Role.Button }.toque("x") { if (q.isNotEmpty()) Elegir.q = "" else Elegir.cierra() }, contentAlignment = Alignment.Center) { Ico(P.cerrar, pal.text, 18.dp, 2f) }
        }
    }
}
private fun Modifier.anchoDe(w: () -> Float) = layout { m, c -> val x = w().roundToInt().coerceAtLeast(1); val p = m.measure(c.copy(minWidth = x, maxWidth = x)); layout(x, p.height) { p.place(0, 0) } }

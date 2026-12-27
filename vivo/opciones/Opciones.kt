package com.saerling.mallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.saerling.mallas.pieza.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ============================================================================
   Opciones para escoger (27 dic): tres formas de cambiar de carrera y tres de abrir la búsqueda.
   Viven solo en la página de muestra; la app no las trae hasta que Juan escoja.
   ============================================================================ */
@JsFun("() => window.vivo.carreras()") private external fun vCarreras(): String
@JsFun("() => window.vivo.codigos()") private external fun vCodigos(): String

object Opc {
    var carrera by mutableIntStateOf(0)          // 0 = como hoy, 1 hoja, 2 baraja, 3 índice
    var lupa by mutableIntStateOf(0)             // 0 = como hoy, 1 se estira, 2 hoja, 3 luz
    var abierta by mutableStateOf(false)         // cambiar de carrera está abierto
    var busca by mutableStateOf(false)           // la búsqueda está abierta
    var lista by mutableStateOf<List<Carrera>>(emptyList())
    var actual by mutableStateOf("")             // clave de la carrera de ahora
    var doble by mutableStateOf<Pair<String, String>?>(null)
    var elegida by mutableStateOf<String?>(null) // la que acabas de tocar, mientras entra
    /** Cómo se dibuja la pantalla de la app mientras algo pasa encima (se lee al dibujar, no recompone). */
    var fuera = Animatable(0f)                   // 0 = en su sitio, 1 = ya salió
    var entra = 1f                               // por dónde vuelve a entrar
    val abre = Animatable(0f)                    // la baraja: 0 pantalla completa, 1 tarjeta
    val pos = Animatable(0f)                     // la baraja: qué carrera está al centro
    var n by mutableIntStateOf(0); var bn by mutableIntStateOf(0)   // cuántas veces se abrió: cada vez empieza limpia
    var codigos = emptyMap<String, String>()
    fun abrirLupa() { codigos = runCatching { JSONObject(vCodigos()).m.mapValues { it.value.toString() } }.getOrDefault(emptyMap()); bn++; busca = true; Tacto.tic() }
    val tapa: Boolean get() = abierta || busca || elegida != null

    fun abrirCarrera(a: Acciones) {
        val o = runCatching { JSONObject(vCarreras()) }.getOrNull() ?: return
        val l = o.optJSONArray("l") ?: return
        lista = (0 until l.length()).mapNotNull { i -> l.optJSONObject(i)?.let { c -> val s = c.optJSONArray("s")
            Carrera(c.optString("k"), c.optString("n"), c.optString("c"), c.optInt("cr"), c.optInt("m"), if (s == null) emptyList() else (0 until s.length()).map { s.optInt(it) }, c.optInt("p"), "") } }
        actual = o.optString("id"); val p = o.optString("dp"); val s = o.optString("ds"); doble = if (p.isNotBlank() && s.isNotBlank()) p to s else null
        if (lista.isEmpty()) return
        Est.foco = null; Est.focoA = null; Est.drawer = false; elegida = null; n++; abierta = true; Tacto.tic()
    }
    /** Le pide a la página la carrera nueva (o la doble titulación). */
    fun pide(a: Acciones, k: String, s: String?) = a.js("(function(){var P=window.PROG;" + (if (s != null) "P.setDoble({p:${JSONObject.quote(k)},s:${JSONObject.quote(s)}});" else "if(P.doble)P.setDoble(null);") + "try{sessionStorage.setItem('mallas_bienvenida','1')}catch(e){}window.setPrograma(${JSONObject.quote(k)})})()")
    fun cierra() { abierta = false; busca = false }
    suspend fun quieto() { abierta = false; busca = false; elegida = null; fuera.snapTo(0f); abre.snapTo(0f) }
}

private val FRENA = SALIDA
/** Con movimiento reducido, todo llega de una. */
private suspend fun Animatable<Float, androidx.compose.animation.core.AnimationVector1D>.va(a: Float, c: androidx.compose.animation.core.AnimationSpec<Float>) { if (Est.reducido) snapTo(a) else animateTo(a, c) }
private fun mezcla(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Lo que le pasa a la pantalla entera de la app: se corre, se apaga o se vuelve una tarjeta. */
@Composable
fun Modifier.escena(): Modifier {
    if (Opc.carrera == 0) return this
    val pal = paleta(); val forma = RoundedCornerShape(34.dp)
    return graphicsLayer {
        val f = Opc.fuera.value; val t = Opc.abre.value
        when (Opc.carrera) {
            1 -> { translationX = -size.width * .16f * f * Opc.entra; alpha = 1f - f }
            2 -> { val i = Opc.lista.indexOfFirst { it.k == Opc.actual }.coerceAtLeast(0); val s = mezcla(1f, .70f, t); scaleX = s; scaleY = s
                translationX = (i - Opc.pos.value) * size.width * .76f * t; translationY = -size.height * .035f * t; alpha = 1f - f
                if (t > .002f) { clip = true; shape = RoundedCornerShape((34f * t * density)) } }
            else -> { translationY = size.height * .10f * f * Opc.entra; alpha = 1f - f }
        }
    }.drawBehind { val t = Opc.abre.value; if (Opc.carrera == 2 && t > .002f) drawRect(pal.sheet, alpha = t.coerceIn(0f, 1f)) }
}

/** El encabezado se queda en su sitio mientras lo demás cambia: solo el nombre rueda. Es el hilo que une las dos mallas. */
@Composable
private fun Encabezado(pal: Pal, nombre: String, visible: Boolean) {
    AnimatedVisibility(visible, enter = fadeIn(tween(1)), exit = fadeOut(tween(160))) {
        Row(Modifier.padding(top = Est.top + 12.dp).padding(horizontal = 20.dp).fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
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
fun OpcionesCapa(pal: Pal, a: Acciones) {
    val sc = rememberCoroutineScope()
    val nueva = Opc.lista.firstOrNull { it.k == Opc.elegida }
    /** Elegir: si es la de ahora, solo se cierra; si es otra, sale lo viejo, se pide la nueva y entra cuando llega. */
    fun elegir(k: String, s: String?) {
        if (Opc.elegida != null) return
        if (k == Opc.actual && s == null && Opc.doble == null || s != null && Opc.doble == (k to s) && k == Opc.actual) { Tacto.tic(); Opc.cierra(); return }
        Tacto.confirmar(); Opc.elegida = k
        val vez = Opc.n
        sc.launch {
            when (Opc.carrera) { 1 -> { delay(360); Opc.abierta = false; delay(120); if (Opc.elegida != k || Opc.n != vez) return@launch; Opc.entra = 1f; Opc.fuera.va(1f, tween(240, easing = FastOutLinearInEasing)) }
                2 -> { if (k == Opc.actual) { launch { Opc.pos.va(Opc.lista.indexOfFirst { it.k == k }.toFloat(), tween(260, easing = FRENA)) }; launch { Opc.abre.va(0f, spring(dampingRatio = .92f, stiffness = 320f)) } }   // doble con la tuya de principal: vuelve a crecer tu malla
                    delay(if (Est.reducido) 0 else 430) }
                else -> { Opc.fuera.snapTo(1f); delay(420); if (Opc.elegida == k && Opc.n == vez) Opc.abierta = false } }
            if (Opc.elegida != k || Opc.n != vez) return@launch   // se cambió de opción a mitad de camino
            Opc.pide(a, k, s)
        }
    }
    // La malla nueva llegó: entra por el otro lado y el encabezado de paso se retira
    LaunchedEffect(Est.recargando) {
        if (Est.recargando || Opc.elegida == null || Opc.carrera == 0) return@LaunchedEffect
        val k = Opc.elegida!!; delay(if (Est.reducido) 0 else 380)
        Opc.actual = k
        if (Opc.carrera == 2) { DESPLAZAMIENTOS["Mallas"]?.scrollTo(0); Opc.abre.snapTo(0f); Opc.abierta = false; Opc.elegida = null }
        else { Opc.entra = -1f; Opc.fuera.snapTo(1f); if (Est.reducido) Opc.fuera.snapTo(0f) else launch { Opc.fuera.animateTo(0f, tween(460, easing = FRENA)) }; delay(300); Opc.elegida = null }
    }
    val sale = Opc.elegida != null && Opc.carrera != 2
    Silueta(nueva, pal, sale && !Opc.abierta && Est.tab == "malla", Modifier)
    Encabezado(pal, if (sale && !Opc.abierta) nueva?.n ?: "" else Est.malla?.prog ?: "", sale && !Opc.abierta)
    when (Opc.carrera) { 1 -> CarreraHoja(pal) { k, s -> elegir(k, s) }; 2 -> CarreraBaraja(pal) { k, s -> elegir(k, s) }; 3 -> CarreraIndice(pal) { k, s -> elegir(k, s) } }
    when (Opc.lupa) { 1 -> LupaEstira(pal, a); 2 -> LupaHoja(pal, a); 3 -> LupaLuz(pal, a) }
}

/** Una carrera o las dos de la doble titulación: lo mismo en las tres formas. */
private class Elige { var modo by mutableStateOf(if (Opc.doble != null) "doble" else "una"); var p by mutableStateOf(Opc.doble?.first); var s by mutableStateOf(Opc.doble?.second)
    fun toca(k: String, ir: (String, String?) -> Unit) { if (modo == "una") { ir(k, null); return }; Tacto.tic()
        when { p == null -> p = k; k == p -> { p = null; s = null }; k == s -> s = null; else -> s = k } }
    fun rol(k: String) = if (modo != "doble") null else when (k) { p -> "Principal"; s -> "Segunda"; else -> null }
    fun ayuda() = when { modo != "doble" -> ""; p == null -> "Toca primero tu carrera principal."; s == null -> "Ahora toca la segunda."; else -> "" } }

@Composable
private fun Barritas(c: Carrera, col: Color, modifier: Modifier) = Canvas(modifier) {
    val mx = (c.sems.maxOrNull() ?: 1).coerceAtLeast(1); val n = c.sems.size.coerceAtLeast(1); val g = 2.dp.toPx(); val w = (size.width - g * (n - 1)) / n
    c.sems.forEachIndexed { i, cr -> val h = size.height * (.22f + .78f * cr / mx); drawRoundRect(col, Offset(i * (w + g), size.height - h), Size(w, h), CornerRadius(w * .35f)) }
}
@Composable
private fun EntrarConDos(e: Elige, pal: Pal, modifier: Modifier = Modifier, ir: (String, String?) -> Unit) {
    AnimatedVisibility(e.modo == "doble" && e.p != null && e.s != null, modifier, enter = fadeIn(tween(180)) + androidx.compose.animation.expandVertically(tween(240, easing = FRENA)), exit = fadeOut(tween(120)) + androidx.compose.animation.shrinkVertically(tween(200))) {
        Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp).clip(CircleShape).background(pal.ink).toque("dos") { ir(e.p!!, e.s) }, contentAlignment = Alignment.Center) { T("Entrar con las dos", ts(16, 600, pal.inkOn)) }
    }
}

// ---------- 1. Hoja ----------
@Composable
private fun CarreraHoja(pal: Pal, ir: (String, String?) -> Unit) {
    val e = remember(Opc.n) { Elige() }
    HojaAbajo(Opc.abierta, pal, { if (Opc.elegida == null) Opc.cierra() }) {
        Eyebrow("Tu carrera", pal.faint); Spacer(Modifier.height(4.dp))
        TS("¿A cuál te *pasas*?", 32, pal.text); Spacer(Modifier.height(14.dp))
        Segmentos(listOf("una" to "Una carrera", "doble" to "Doble titulación"), e.modo, pal) { e.modo = it }
        if (e.ayuda() != "") { Spacer(Modifier.height(10.dp)); T(e.ayuda(), ts(14, 500, pal.acento)) }
        Spacer(Modifier.height(10.dp))
        Opc.lista.forEachIndexed { i, c ->
            val aqui = c.k == Opc.actual && Opc.doble == null; val rol = e.rol(c.k); val va = Opc.elegida == c.k
            // La elegida se llena de luz desde tu dedo, igual que al aprobar una materia
            val luz = remember(c.k) { Animatable(0f) }; var dedo by remember { mutableStateOf(Offset.Zero) }; var caja by remember { mutableStateOf(Offset.Zero) }
            LaunchedEffect(va) { if (va) { dedo = Dedo.p - caja; luz.snapTo(0f); luz.va(1f, tween(420, easing = FRENA)) } else luz.snapTo(0f) }
            Row(Modifier.fillMaxWidth().onGloballyPositioned { caja = it.boundsInWindow().topLeft }.clip(RoundedCornerShape(16.dp)).background(if (aqui || rol != null) pal.chip else Color.Transparent)
                .drawBehind { if (luz.value > 0f) clipPath(Path().apply { addOval(Rect(dedo, hypot(size.width, size.height) * luz.value)) }) { drawRect(Verde.A); drawImage(Luz.verde, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())) } }
                .semantics { contentDescription = "${c.n}, ${c.cr} créditos" + if (aqui) ", tu carrera de ahora" else ""; role = Role.Button; selected = aqui || rol != null }
                .toque(c.k, escala = .985f) { e.toca(c.k, ir) }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(c.n, ts(16, 600, pal.text, -.2f, lh = 20f), max = 2)
                    Spacer(Modifier.height(3.dp))
                    T((if (aqui) "TU CARRERA · " else rol?.uppercase()?.plus(" · ") ?: "") + "${c.cr} CR · ${c.mats} MAT" + if (c.pct > 0) " · ${c.pct} %" else "", ts(12, 500, if (aqui || rol != null) pal.acento else pal.dim, .3f, true), max = 1)
                }
                Spacer(Modifier.width(12.dp)); Barritas(c, if (va) Color.White else pal.text.copy(alpha = if (aqui) .8f else .34f), Modifier.size(64.dp, 26.dp))
            }
            if (i < Opc.lista.lastIndex) Spacer(Modifier.height(2.dp))
        }
        EntrarConDos(e, pal, ir = ir)
    }
}

// ---------- 2. Baraja ----------
@Composable
private fun CarreraBaraja(pal: Pal, ir: (String, String?) -> Unit) {
    val sc = rememberCoroutineScope(); val n = Opc.lista.size; val abierta = Opc.abierta
    val crece = remember { Animatable(0f) }       // la escogida crece hasta llenar la pantalla
    val texto = remember { Animatable(0f) }
    val e = remember(Opc.n) { Elige() }
    var viva by remember { mutableStateOf(false) }
    LaunchedEffect(abierta) {
        if (abierta) { crece.snapTo(0f); Opc.pos.snapTo(Opc.lista.indexOfFirst { it.k == Opc.actual }.coerceAtLeast(0).toFloat()); viva = true
            launch { delay(90); texto.animateTo(1f, tween(300)) }; if (Est.reducido) Opc.abre.snapTo(1f) else Opc.abre.animateTo(1f, spring(dampingRatio = .84f, stiffness = 260f)) }
        else if (viva) { launch { texto.animateTo(0f, tween(130)) }
            if (Opc.abre.value > 0f) { if (Est.reducido) Opc.abre.snapTo(0f) else { launch { Opc.pos.animateTo(Opc.lista.indexOfFirst { it.k == Opc.actual }.coerceAtLeast(0).toFloat(), tween(260, easing = FRENA)) }; Opc.abre.animateTo(0f, spring(dampingRatio = .92f, stiffness = 320f)) } }
            else if (crece.value > 0f) { crece.animateTo(2f, tween(300)) }   // la malla de verdad ya está debajo: la tarjeta se desvanece
            viva = false }
    }
    LaunchedEffect(Opc.elegida) { if (Opc.elegida != null && Opc.carrera == 2) { if (Opc.elegida == Opc.actual) { texto.animateTo(0f, tween(130)); return@LaunchedEffect }; launch { texto.animateTo(0f, tween(130)) }; if (Est.reducido) crece.snapTo(1f) else crece.animateTo(1f, spring(dampingRatio = .92f, stiffness = 210f)) } }
    PideFrecuencia(abierta, 900)
    androidx.activity.compose.BackHandler(enabled = abierta && Opc.elegida == null) { Opc.cierra() }
    if (!viva) return
    fun ve(i: Int) { sc.launch { Opc.pos.animateTo(i.coerceIn(0, n - 1).toFloat(), spring(dampingRatio = .86f, stiffness = 320f)) } }
    val i0 = Opc.lista.indexOfFirst { it.k == Opc.actual }.coerceAtLeast(0)
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(n) {
        var v = 0f; var t = 0L
        detectHorizontalDragGestures(onDragStart = { v = 0f }, onDragEnd = { val p = Opc.pos.value; ve(if (abs(v) > .9f) (if (v < 0) kotlin.math.floor(p) + 1 else kotlin.math.ceil(p) - 1).toInt() else p.roundToInt()) }) { ch, d ->
            val dt = (ch.uptimeMillis - t).coerceIn(1, 60); t = ch.uptimeMillis; v = .6f * v + .4f * (d / density / dt); if (Opc.elegida == null) sc.launch { val p = Opc.pos.value - d / (size.width * .76f); Opc.pos.snapTo(if (p < 0f) p * .4f + 0f else if (p > n - 1) n - 1 + (p - n + 1) * .4f else p) } }
    }.pointerInput(n) { detectTapGestures { o -> if (Opc.elegida != null) return@detectTapGestures; val c = Opc.pos.value.roundToInt()
        val m = size.width * .15f; if (o.x < m) ve(c - 1) else if (o.x > size.width - m) ve(c + 1) else if (o.y > size.height * .11f && o.y < size.height * .82f && e.modo == "una") Opc.lista.getOrNull(c)?.let { ir(it.k, null) } } }) {
        val W = constraints.maxWidth.toFloat(); val H = constraints.maxHeight.toFloat()
        Opc.lista.forEachIndexed { i, c -> key(c.k) {
            if (i != i0 && abs(i - Opc.pos.value) < 2.2f) Box(Modifier.fillMaxSize().graphicsLayer {
                val t = Opc.abre.value; val g = if (Opc.elegida == c.k || crece.value > 1f && abs(i - Opc.pos.value) < .5f) min(crece.value, 1f) else 0f
                val s = mezcla(.70f, 1f, g); scaleX = s; scaleY = s
                translationX = (i - Opc.pos.value) * W * mezcla(.95f, .76f, min(t, 1f)) * (1f - g); translationY = -H * .035f * (1f - g)
                clip = true; shape = RoundedCornerShape(34f * (1f - g) * density + .1f)
                alpha = (if (Opc.elegida != null && Opc.elegida != c.k) 1f - min(1f, crece.value * 1.6f) else min(1f, max(t, g) * 1.4f)) * (if (crece.value > 1f) 2f - crece.value else 1f)
            }) { Naipe(c, pal) { if (Opc.elegida == c.k || crece.value > 1f) min(crece.value, 1f) else 0f } }
        } }
        // Arriba, qué es esto; abajo, el nombre de la del centro y entrar
        val c = Opc.lista.getOrNull(Opc.pos.value.roundToInt().coerceIn(0, n - 1))
        Column(Modifier.fillMaxWidth().padding(top = Est.top + 14.dp).graphicsLayer { alpha = texto.value }, horizontalAlignment = Alignment.CenterHorizontally) { Eyebrow("Desliza para ver otra", pal.dim) }
        if (c != null) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = Est.bottom + 14.dp).graphicsLayer { alpha = texto.value; translationY = (1f - texto.value) * 24.dp.toPx() }, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.heightIn(min = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Opc.lista.indices.forEach { i -> val on = i == Opc.pos.value.roundToInt(); Box(Modifier.size(if (on) 18.dp else 6.dp, 6.dp).clip(CircleShape).background(if (on) pal.text else pal.text.copy(alpha = .3f))) } }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val rol = e.rol(c.k); val listo = e.modo == "doble" && e.p != null && e.s != null
                Box(Modifier.height(52.dp).clip(CircleShape).background(pal.surface2).semantics { selected = e.modo == "doble" }.toque("dt") { Tacto.tic(); if (e.modo == "doble") { e.modo = "una" } else { e.modo = "doble"; e.p = Opc.actual; e.s = null } }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { T(if (e.modo == "doble") "Solo una" else "Doble", ts(15, 500, pal.text), max = 1) }
                Box(Modifier.weight(1f).height(52.dp).clip(CircleShape).background(pal.ink).toque("entrar") { if (e.modo == "una") ir(c.k, null) else if (listo && rol != null) ir(e.p!!, e.s) else e.toca(c.k, ir) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    T(when { e.modo == "una" -> if (c.k == Opc.actual) "Seguir en ${c.corto}" else "Entrar a ${c.corto}"; listo && rol != null -> "Entrar con las dos"; rol != null -> "Principal: busca la segunda"; e.p == null -> "${c.corto} es la principal"; else -> "${c.corto} es la segunda" }, ts(15, 600, pal.inkOn), max = 1) }
            }
        }
    }
}
/** Una carrera como tarjeta: su nombre, sus cifras y la forma de su malla, semestre por semestre. */
@Composable
private fun Naipe(c: Carrera, pal: Pal, g: () -> Float) {
    Column(Modifier.fillMaxSize().fondoPantalla(pal).border(1.dp, pal.border, RoundedCornerShape(34.dp)).padding(start = 26.dp, end = 26.dp, top = Est.top + 34.dp)) {
        Eyebrow(if (c.pct > 0) "Llevas ${c.pct} %" else "Ingeniería", pal.dim)
        Spacer(Modifier.height(8.dp)); TS(cursivaFinal(c.n), 46, pal.text, max = 3)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) { listOf("${c.cr}" to "créditos", "${c.mats}" to "materias", "${c.sems.size}" to "semestres").forEach { (v, t) -> Column(Modifier.weight(1f)) { TS(v, 34, pal.text, md = false); T(t, ts(14, 400, pal.dim)) } } }
        Spacer(Modifier.height(28.dp))
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val n = c.sems.size.coerceAtLeast(1); val gp = 5.dp.toPx(); val w = (size.width - gp * (n - 1)) / n; val h = 24.dp.toPx()
            c.sems.forEachIndexed { i, cr -> val m = (cr / 3f).roundToInt().coerceIn(1, 9); for (j in 0 until m) drawRoundRect(if (c.pct > 0 && i * 100 < c.pct * n) Verde.B else pal.surface2, Offset(i * (w + gp), j * (h + gp)), Size(w, h), CornerRadius(7.dp.toPx())) }
        }
    }
}

// ---------- 3. Índice ----------
@Composable
private fun CarreraIndice(pal: Pal, ir: (String, String?) -> Unit) {
    val e = remember(Opc.n) { Elige() }
    val p = remember { Animatable(0f) }; val vuela = remember { Animatable(0f) }
    var montada by remember { mutableStateOf(false) }
    val ys = remember { HashMap<String, Float>() }
    LaunchedEffect(Opc.abierta) {
        if (Opc.abierta) { montada = true; vuela.snapTo(0f); p.snapTo(0f); Opc.entra = 1f; launch { if (Est.reducido) Opc.fuera.snapTo(1f) else Opc.fuera.animateTo(1f, tween(260, easing = FRENA)) }; if (Est.reducido) p.snapTo(1f) else p.animateTo(1f, tween(760, easing = androidx.compose.animation.core.LinearEasing)) }
        else if (montada) { if (Opc.elegida == null) { launch { Opc.fuera.va(0f, tween(320, easing = FRENA)) }; p.va(0f, tween(220, easing = androidx.compose.animation.core.LinearEasing)) }; montada = false }
    }
    LaunchedEffect(Opc.elegida) { if (Opc.elegida != null && Opc.abierta) { if (Est.reducido) vuela.snapTo(1f) else vuela.animateTo(1f, tween(420, easing = androidx.compose.animation.core.CubicBezierEasing(.5f, 0f, .1f, 1f))) } }
    androidx.activity.compose.BackHandler(enabled = Opc.abierta && Opc.elegida == null) { Opc.cierra() }
    if (!montada) return
    val d = LocalDensity.current.density
    fun paso(i: Int) = FRENA.transform(((p.value * 760f - 60f - i * 38f) / 320f).coerceIn(0f, 1f))
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { if (Opc.elegida == null) Opc.cierra() } }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(Est.top + 12.dp))
            Row(Modifier.fillMaxWidth().height(48.dp).graphicsLayer { alpha = min(1f, p.value * 5f) * (1f - vuela.value) }, verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("¿Qué estudias?", pal.dim, Modifier.weight(1f)); Redondo(P.cerrar, pal, 48.dp, "Cerrar") { if (Opc.elegida == null) Opc.cierra() } }
            Spacer(Modifier.height(18.dp))
            Opc.lista.forEachIndexed { i, c ->
                val aqui = c.k == Opc.actual; val rol = e.rol(c.k)
                Row(Modifier.fillMaxWidth().onGloballyPositioned { ys[c.k] = it.boundsInWindow().center.y }.graphicsLayer {
                        val q = paso(i); val v = vuela.value; val yo = Opc.elegida == c.k
                        // Las líneas salen de donde estaba el nombre; la escogida vuelve a subir a ese sitio
                        translationY = (1f - q) * -34.dp.toPx() + if (yo) v * ((Est.top + 36.dp).toPx() - (ys[c.k] ?: 0f)) else 0f
                        translationX = if (yo) v * 56.dp.toPx() else 0f
                        val s = if (yo) mezcla(1f, .55f, v) else 1f; scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0f, .5f)
                        alpha = q * if (Opc.elegida == null) 1f else if (yo) 1f - ((v - .72f) / .28f).coerceIn(0f, 1f) else (1f - v * 3f).coerceIn(0f, 1f) }
                    .semantics { contentDescription = "${c.n}, ${c.cr} créditos" + if (aqui) ", tu carrera de ahora" else ""; role = Role.Button; selected = aqui }
                    .toque(c.k, escala = .985f) { e.toca(c.k, ir) }.heightIn(min = 54.dp).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    TS(if (aqui || rol != null) "*${c.corto}*" else c.corto, 34, if (e.modo == "doble" && rol == null && e.s != null) pal.dim else pal.text, Modifier.weight(1f), max = 1)
                    Spacer(Modifier.width(10.dp)); T(rol?.uppercase() ?: if (aqui) "AQUÍ" else "${c.cr} CR", ts(12, 500, if (aqui || rol != null) pal.acento else pal.dim, .3f, true), Modifier.graphicsLayer { alpha = 1f - vuela.value }, max = 1)
                }
            }
            Column(Modifier.graphicsLayer { alpha = paso(Opc.lista.size) * (1f - vuela.value) }) {
                Spacer(Modifier.height(16.dp)); Segmentos(listOf("una" to "Una carrera", "doble" to "Doble titulación"), e.modo, pal) { e.modo = it }
                if (e.ayuda() != "") T(e.ayuda(), ts(14, 500, pal.acento), Modifier.padding(top = 10.dp, start = 4.dp))
                EntrarConDos(e, pal, ir = ir)
            }
            Spacer(Modifier.height(Est.bottom + 30.dp))
        }
    }
}

// =================================================================================================
// La búsqueda
// =================================================================================================
private class Hallazgo(val g: String, val ic: String, val t: String, val sub: String, val run: () -> Unit) { var mas = "" }
private fun hallazgos(a: Acciones, q0: String): List<Hallazgo> {
    val q = sinTildes(q0.trim()); val js = { c: String -> { a.js(c) } }
    val tabs = TABS.map { (k, n) -> Hallazgo("Pestañas", TAB_ICON[k] ?: P.malla, if (k == "libre") "Libre elección" else n, "") { a.ir(k) } }
    val acc = listOf(Hallazgo("Acciones", P.tema, "Cambiar modo día o noche", "", js("mallasNativo.ajuste('tema')")), Hallazgo("Acciones", P.carrera, "Cambiar de carrera", "") { if (Opc.carrera > 0) Opc.abrirCarrera(a) else a.js("openProgramas()") },
        Hallazgo("Acciones", P.volver, "Actualizar cupos del horario", "", js("switchTab('horario');window.horRefrescar&&horRefrescar()")), Hallazgo("Acciones", P.agrup, "Copiar horario", "", js("switchTab('horario');window.horCopiar&&horCopiar()")),
        Hallazgo("Acciones", P.horario, "Imprimir horario", "", js("switchTab('horario');setTimeout(function(){MallasApp.print()},300)")), Hallazgo("Acciones", P.upd, "Exportar mi avance", "", js("respaldoExportar()")), Hallazgo("Acciones", P.upd, "Importar un respaldo", "") { a.importarRespaldo() },
        Hallazgo("Acciones", P.novedades, "Ver novedades", "", js("mallasNativo.ajuste('novedades')")), Hallazgo("Acciones", P.comentarios, "Enviar comentarios", "", js("mallasNativo.ajuste('comentarios')")), Hallazgo("Acciones", P.comentarios, "Invítame un café", "", js("mallasNativo.ajuste('cafe')")))
    if (q.isEmpty()) return tabs + acc
    val mats = Est.malla?.sems.orEmpty().flatMap { s -> s.items.mapNotNull { (it as? MatItem)?.m }.map { m -> Hallazgo("Materias", if (m.st == "approved") P.check else P.agrup, m.n, "Sem. ${s.s} · ${m.c} cr.") { if (Est.tab != "malla") a.ir("malla"); Est.enfocar(m.id) }.also { h -> h.mas = Opc.codigos[m.id] ?: "" } } }
    return (mats + tabs + acc).filter { sinTildes(it.t + " " + it.sub).contains(q) || it.mas.contains(q) }.take(40)
}
@Composable
private fun Filas(l: List<Hallazgo>, q: String, pal: Pal, titulos: Boolean = true, p: (Int) -> Float) {
    var g = ""
    if (l.isEmpty()) T("Nada con «${q.trim()}».", ts(15, 400, pal.dim), Modifier.padding(horizontal = 12.dp, vertical = 18.dp))
    l.forEachIndexed { i, h ->
        if (titulos && h.g != g) { g = h.g; Eyebrow(h.g, pal.faint, Modifier.graphicsLayer { alpha = p(i) }.padding(start = 12.dp, top = if (i == 0) 6.dp else 16.dp, bottom = 6.dp)) }
        Row(Modifier.fillMaxWidth().graphicsLayer { val v = p(i); alpha = v; translationY = (1f - v) * 16.dp.toPx() }.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).semantics { role = Role.Button }.toque(h.t, escala = .985f) { Tacto.tic(); Opc.cierra(); h.run() }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(h.ic, pal.text, 20.dp, 1.9f); Spacer(Modifier.width(13.dp)); T(h.t, ts(16, 500, pal.text, -.15f), Modifier.weight(1f), max = 1); if (h.sub != "") { Spacer(Modifier.width(8.dp)); T(h.sub, ts(13, 400, pal.dim), max = 1) }
        }
    }
}
@Composable
private fun CampoBusca(q: String, pal: Pal, foco: FocusRequester, tam: Int, modifier: Modifier, en: (String) -> Unit) = Box(modifier, contentAlignment = Alignment.CenterStart) {
    if (q.isEmpty()) { if (tam > 20) TS("Materia, pestaña o acción", tam, pal.faint, max = 1, md = false) else T("Materia, pestaña o acción", ts(tam, 400, pal.faint), max = 1) }
    BasicTextField(q, { en(it.take(50)) }, Modifier.fillMaxWidth().focusRequester(foco).semantics { contentDescription = "Buscar" }, singleLine = true, cursorBrush = SolidColor(pal.acento),
        textStyle = if (tam > 20) androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontSize = androidx.compose.ui.unit.TextUnit(tam.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp), color = pal.text) else ts(tam, 400, pal.text))
}
/** Abre y cierra una búsqueda: 0 a 1, con lo que cada fila tarda en llegar. */
@Composable
private fun rememberAbre(abre: Float, dur: Int): Triple<Animatable<Float, *>, Animatable<Float, *>, Boolean> {
    val v = remember { Animatable(0f) }; val f = remember { Animatable(0f) }; var m by remember { mutableStateOf(false) }
    LaunchedEffect(Opc.busca) {
        if (Opc.busca) { m = true; launch { f.snapTo(0f); if (Est.reducido) f.snapTo(1f) else f.animateTo(1f, tween(dur, easing = androidx.compose.animation.core.LinearEasing)) }; if (Est.reducido) v.snapTo(1f) else v.animateTo(1f, spring(dampingRatio = abre, stiffness = 300f)) }
        else if (m) { launch { f.animateTo(0f, tween(90)) }; if (Est.reducido) v.snapTo(0f) else v.animateTo(0f, tween(260, easing = androidx.compose.animation.core.CubicBezierEasing(.4f, 0f, .2f, 1f))); m = false }
    }
    PideFrecuencia(Opc.busca, 700)
    return Triple(v, f, m)
}
private fun fila(f: Float, i: Int, dur: Float) = FRENA.transform(((f * dur - 110f - min(i, 9) * 26f) / 260f).coerceIn(0f, 1f))
private fun lupaCaja(): Rect = Guia.r["lupa"] ?: Rect(0f, 0f, 1f, 1f)

// ---------- 1. La lupa se estira ----------
@Composable
private fun LupaEstira(pal: Pal, a: Acciones) {
    val (v, f, on) = rememberAbre(.82f, 640); var q by remember(Opc.bn) { mutableStateOf("") }; val foco = remember { FocusRequester() }
    androidx.activity.compose.BackHandler(enabled = Opc.busca) { Opc.cierra() }
    if (!on) return
    LaunchedEffect(Unit) { delay(180); runCatching { foco.requestFocus() } }
    val caja = remember { lupaCaja() }; val l = remember(q, Est.malla) { hallazgos(a, q) }; val d = LocalDensity.current.density
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val W = constraints.maxWidth; val H = constraints.maxHeight
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = v.value.coerceIn(0f, 1f) }.background(pal.scrim).pointerInput(Unit) { detectTapGestures { Opc.cierra() } })
        val der = W - caja.right; val abajo = H - caja.bottom
        // Los resultados crecen desde la barra hacia arriba
        Box(Modifier.align(Alignment.BottomCenter).padding(start = (der / d).dp, end = (der / d).dp, bottom = ((abajo + caja.height) / d + 8f).dp).fillMaxWidth().graphicsLayer {
                val t = ((v.value - .25f) / .75f).coerceIn(0f, 1.05f); alpha = min(1f, t * 2f); scaleY = .5f + .5f * t; scaleX = .9f + .1f * t; transformOrigin = TransformOrigin(.9f, 1f) }
            .sombra(FORMA_HOJA).clip(FORMA_HOJA).background(pal.sheet).filoDock(FORMA_HOJA, pal).pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.heightIn(max = (H / d * .58f).dp).verticalScroll(rememberScrollState()).padding(10.dp)) { Filas(l, q, pal) { i -> fila(f.value, if (q.isEmpty()) max(0, 9 - i) else 0, 640f) } }
        }
        // La lupa: el mismo círculo, que se estira hacia la izquierda hasta ser el campo
        Row(Modifier.offset { val an = mezcla(caja.width, W - 2f * der, v.value); IntOffset((caja.right - an).roundToInt(), caja.top.roundToInt()) }.anchoDe { mezcla(caja.width, W - 2f * der, v.value) }.height((caja.height / d).dp).sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size((caja.width / d).dp), contentAlignment = Alignment.Center) { Ico(P.buscar, pal.text, 23.dp, 2f) }
            CampoBusca(q, pal, foco, 16, Modifier.weight(1f).graphicsLayer { alpha = ((v.value - .45f) / .4f).coerceIn(0f, 1f) }) { q = it }
            Box(Modifier.graphicsLayer { val t = ((v.value - .6f) / .4f).coerceIn(0f, 1f); alpha = t; rotationZ = (1f - t) * -90f }.size(48.dp).clip(CircleShape).semantics { contentDescription = "Cerrar"; role = Role.Button }.toque("x") { if (q.isNotEmpty()) q = "" else Opc.cierra() }, contentAlignment = Alignment.Center) { Ico(P.cerrar, pal.text, 18.dp, 2f) }
        }
    }
}
private fun Modifier.anchoDe(w: () -> Float) = layout { m, c -> val x = w().roundToInt().coerceAtLeast(1); val p = m.measure(c.copy(minWidth = x, maxWidth = x)); layout(x, p.height) { p.place(0, 0) } }

// ---------- 2. Hoja ----------
@Composable
private fun LupaHoja(pal: Pal, a: Acciones) {
    val (v, f, on) = rememberAbre(.86f, 700); var q by remember(Opc.bn) { mutableStateOf("") }; val foco = remember { FocusRequester() }
    val l = remember(q, Est.malla, Opc.busca) { hallazgos(a, q) }; var meta by remember { mutableStateOf(Offset.Zero) }; val caja = remember(on) { lupaCaja() }; val d = LocalDensity.current.density
    LaunchedEffect(on) { if (on) { delay(260); runCatching { foco.requestFocus() } } }
    HojaAbajo(Opc.busca, pal, { Opc.cierra() }) {
        TS("¿Qué *buscas*?", 32, pal.text); Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(pal.chip), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).onGloballyPositioned { meta = it.boundsInWindow().center }.graphicsLayer { alpha = if (v.value > .97f || Est.reducido) 1f else 0f }, contentAlignment = Alignment.Center) { Ico(P.buscar, pal.text, 21.dp, 2f) }
            CampoBusca(q, pal, foco, 16, Modifier.weight(1f)) { q = it }
            if (q.isNotEmpty()) Box(Modifier.size(48.dp).clip(CircleShape).semantics { contentDescription = "Borrar"; role = Role.Button }.toque("x") { q = "" }, contentAlignment = Alignment.Center) { Ico(P.cerrar, pal.dim, 16.dp, 2f) }
        }
        Spacer(Modifier.height(6.dp))
        Column(Modifier.offset(x = (-12).dp).layout { m, c -> val x = 24.dp.roundToPx(); val p = m.measure(c.copy(minWidth = c.maxWidth + x, maxWidth = c.maxWidth + x)); layout(c.maxWidth, p.height) { p.place(0, 0) } }.heightIn(min = 420.dp)) { Filas(l, q, pal) { i -> fila(f.value, i, 700f) } }
    }
    // La lupa viaja del botón a su sitio en el campo
    if (on && !Est.reducido) Box(Modifier.offset { val t = v.value; val c = caja.center; val x = mezcla(c.x, meta.x, t); val y = mezcla(c.y, meta.y, t); IntOffset((x - 12f * d).roundToInt(), (y - 12f * d).roundToInt()) }.graphicsLayer { alpha = if (v.value > .97f && Opc.busca || meta == Offset.Zero) 0f else 1f }.size(24.dp)) { Ico(P.buscar, pal.text, 24.dp, 2f) }
}

// ---------- 3. La luz ----------
@Composable
private fun LupaLuz(pal: Pal, a: Acciones) {
    val (v, f, on) = rememberAbre(1f, 760); var q by remember(Opc.bn) { mutableStateOf("") }; val foco = remember { FocusRequester() }
    androidx.activity.compose.BackHandler(enabled = Opc.busca) { Opc.cierra() }
    if (!on) return
    LaunchedEffect(Unit) { delay(240); runCatching { foco.requestFocus() } }
    val caja = remember { lupaCaja() }; val l = remember(q, Est.malla) { hallazgos(a, q) }
    Box(Modifier.fillMaxSize().graphicsLayer { clip = true; shape = Circulo(caja.center, mezcla(caja.width / 2f, hypot(size.width, size.height), v.value.coerceIn(0f, 1f))) }.fondoPantalla(pal).pointerInput(Unit) { detectTapGestures { } }) {
        // El frente de luz que va abriendo la pantalla
        Canvas(Modifier.fillMaxSize()) { val t = v.value.coerceIn(0f, 1f); val r = mezcla(caja.width / 2f, hypot(size.width, size.height), t); if (t < .995f) drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(0f to Color.Transparent, .62f to Color.Transparent, .9f to pal.acento.copy(alpha = .5f * (1f - t)), 1f to pal.acento.copy(alpha = .9f * (1f - t)), center = caja.center, radius = r), r, caja.center) }
        Column(Modifier.fillMaxSize().padding(top = Est.top + 12.dp, start = 20.dp, end = 20.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp).graphicsLayer { alpha = fila(f.value, 0, 760f) }, verticalAlignment = Alignment.CenterVertically) { Eyebrow("Buscar en toda la app", pal.dim, Modifier.weight(1f)); Redondo(P.cerrar, pal, 48.dp, "Cerrar") { Opc.cierra() } }
            Spacer(Modifier.height(14.dp))
            CampoBusca(q, pal, foco, 32, Modifier.fillMaxWidth().graphicsLayer { val t = fila(f.value, 1, 760f); alpha = t; translationY = (1f - t) * 20.dp.toPx() }) { q = it }
            Canvas(Modifier.padding(top = 12.dp, bottom = 6.dp).fillMaxWidth().height(2.dp)) { val t = fila(f.value, 2, 760f); drawRoundRect(pal.acento, Offset(size.width * (1f - t), 0f), Size(size.width * t, size.height), CornerRadius(size.height)) }
            Column(Modifier.weight(1f).offset(x = (-12).dp).verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) { Filas(l, q, pal) { i -> fila(f.value, 9 - min(i, 9) + 1, 760f) } }
        }
    }
}
private class Circulo(val c: Offset, val r: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density) = androidx.compose.ui.graphics.Outline.Generic(Path().apply { addOval(Rect(c, r)) })
}

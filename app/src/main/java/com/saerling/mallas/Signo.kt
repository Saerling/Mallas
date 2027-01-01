package com.saerling.mallas

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// El signo de Mallas («un lado del hexágono, seis veces»), su luz de puntos y la portada.
// La luz se pinta UNA vez en una imagen pequeña y se reutiliza: nada corre en bucle.
// =================================================================================================

/** Los tres colores de la luz de Mallas: fondo, verde y punta clara. */
object Verde { val A = Color(0xFF04140E); val B = Color(0xFF0C7D52); val C = Color(0xFFCDF08A) }

/** Un lado del hexágono (radio 1): la pieza que se repite girando 60°. */
private val HX: List<Offset> = run {
    val a = .95f; val b = .47f; val s = sqrt(3f) / 2f
    fun r(y: Float, c: Float) = (c - .5f * y) / s
    listOf(Offset(-r(a, b - .12f), -a), Offset(r(a, a), -a), Offset(r(b, a), -b), Offset(-r(b, b - .12f), -b))
}
private val PIEZA = Path().apply { HX.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
private val HEXA = Path().apply { for (i in 0 until 6) { val t = i * Math.PI / 3; val x = (cos(t) * 1.125).toFloat(); val y = (sin(t) * 1.125).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }

/**
 * Dibuja el signo centrado en [c] con radio [r]. [j] = 0 cortado en sus seis piezas (en reposo), 1 entero.
 * [e] = ojos abiertos (0..1): son huecos, así que quien lo dibuja con ojos necesita su propia capa.
 */
fun DrawScope.signo(col: Color, c: Offset, r: Float, j: Float = 0f, e: Float = 0f, giro: Float = 0f) {
    withTransform({ translate(c.x, c.y); scale(r, r, Offset.Zero); rotate(giro, Offset.Zero) }) {
        val corte = 1f - j.coerceIn(0f, 1f)
        val trazo = Stroke(.05f + 1.04f * (1f - corte), join = StrokeJoin.Round)
        val piezas: DrawScope.() -> Unit = { for (i in 0 until 6) rotate(60f * i, Offset.Zero) { drawPath(PIEZA, col, style = Fill); drawPath(PIEZA, col, style = trazo) } }
        if (corte < 1f) clipPath(HEXA) { piezas() } else piezas()
        if (e > .03f) for (s in intArrayOf(-1, 1)) {
            val h = (.42f * e).coerceAtLeast(.05f)
            drawRoundRect(Color.Black, Offset(s * .28f - .075f, -.04f - h / 2), Size(.15f, h), CornerRadius(.075f), blendMode = BlendMode.Clear)
        }
    }
}

/** El signo quieto, cortado. */
@Composable fun Signo(col: Color, tam: Dp, modifier: Modifier = Modifier) { Canvas(modifier.size(tam)) { signo(col, center, size.minDimension / 2f / 1.04f) } }

/** El signo como ser: con un mensaje se cierra, abre los ojos y parpadea una vez; sin mensaje vuelve a su reposo cortado. */
@Composable fun SignoVivo(col: Color, tam: Dp, despierto: Boolean) {
    val j = remember { Animatable(0f) }
    val e = remember { Animatable(0f) }
    LaunchedEffect(despierto) {
        if (Est.reducido) { j.snapTo(if (despierto) 1f else 0f); e.snapTo(if (despierto) 1f else 0f); return@LaunchedEffect }
        if (despierto) {
            j.animateTo(1f, spring(dampingRatio = .62f, stiffness = 260f))
            e.animateTo(1f, spring(dampingRatio = .55f, stiffness = 420f))
            kotlinx.coroutines.delay(650); e.animateTo(.08f, tween(80)); e.animateTo(1f, tween(110))
        } else { if (e.value > 0f) e.animateTo(0f, tween(110)); if (j.value > 0f) j.animateTo(0f, spring(dampingRatio = .7f, stiffness = 300f)) }
    }
    Canvas(Modifier.size(tam).graphicsLayer { compositingStrategy = if (e.value > .03f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }) {
        signo(col, center, size.minDimension / 2f / 1.04f, j.value, e.value)
    }
}

// ---------- La luz ----------
object Luz {
    private fun fr(x: Float) = x - floor(x)
    private fun h(x0: Float, y0: Float): Float { var x = fr(x0 * 123.34f); var y = fr(y0 * 456.21f); val d = x * (x + 45.32f) + y * (y + 45.32f); x += d; y += d; return fr(x * y) }
    private fun n(x: Float, y: Float): Float {
        val ix = floor(x); val iy = floor(y); var fx = x - ix; var fy = y - iy; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
        val a = h(ix, iy); val b = h(ix + 1, iy); val c = h(ix, iy + 1); val d = h(ix + 1, iy + 1)
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy
    }
    private fun flow(x: Float, y: Float, q: Float): Float { val a = n(x * .9f + q, y * .9f + q); val b = n(x * .9f + q + 5.2f, y * .9f + q + 5.2f); return n(x * .8f + a * 2.6f + q * 1.7f, y * .8f + b * 2.6f + q * 1.7f) }
    private fun s3(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    private fun mez(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

    /** Luz verde de lo encendido (materia aprobada, barra de avance): una imagen de 64 × 32 que se estira. El texto blanco siempre se lee encima. */
    val verde: ImageBitmap by lazy {
        val w = 64; val alto = 32; val px = IntArray(w * alto); val azar = java.util.Random(7)
        val hondo = Color(0xFF096041); val claro = Color(0xFF0F8558)
        for (y in 0 until alto) for (x in 0 until w) {
            val v = flow(x / 32f, y / 32f, 2.3f); val g = (azar.nextFloat() - .5f) * .05f
            px[y * w + x] = argb(mez(hondo, claro, s3(.2f, .75f, v + (x / w.toFloat()) * .18f) + g))
        }
        android.graphics.Bitmap.createBitmap(px, w, alto, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    private fun argb(c: Color) = android.graphics.Color.rgb((c.red * 255).roundToInt(), (c.green * 255).roundToInt(), (c.blue * 255).roundToInt())

    /** La luz de la portada, solo al abrir: un resplandor que sube desde abajo y se deshace en puntos hacia arriba. */
    fun portada(w: Int, h: Int, l: Fondo.Luces): ImageBitmap {
        val b = android.graphics.Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b)
        c.drawColor(argb(l.a))
        val rx = maxOf(w * .74f, h * .42f); val ry = h * .80f; val cy = h * 1.07f
        fun color(d: Float) = when { d < .24f -> mez(l.c, mez(l.b, l.c, .62f), d / .24f); d < .52f -> mez(mez(l.b, l.c, .62f), mez(l.b, l.c, .16f), (d - .24f) / .28f); d < .70f -> mez(mez(l.b, l.c, .16f), l.b, (d - .52f) / .18f); else -> mez(l.b, l.a, (d - .70f) / .30f) }
        // Abajo la luz es continua: una imagen chica que se estira
        val m = 48; val n = 64; val px = IntArray(m * n)
        for (y in 0 until n) for (x in 0 until m) { val dx = ((x + .5f) / m - .5f) * w / rx; val Y = (y + .5f) / n * h; val dy = (Y - cy) / ry
            px[y * m + x] = (argb(color(kotlin.math.sqrt(dx * dx + dy * dy))) and 0xFFFFFF) or ((s3(.40f, .92f, Y / h) * 224).toInt() shl 24) }
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(android.graphics.Bitmap.createBitmap(px, m, n, android.graphics.Bitmap.Config.ARGB_8888), null, android.graphics.Rect(0, 0, w, h), p)
        // Y encima la trama: cada punto con el color de su lugar, más chico cuanto más arriba
        val s = h / 104f; val f0 = (104 * .26f).toInt()
        for (f in f0 until 104) for (k in 0..(w / s).toInt()) {
            val x = (k + .5f) * s; val y = (f + .5f) * s; val dx = (x - w / 2f) / rx; val dy = (y - cy) / ry; val d = kotlin.math.sqrt(dx * dx + dy * dy); if (d > 1f) continue
            val r = s * .42f * s3(1f, .45f, d); if (r < .4f) continue
            p.color = argb(color(d)); c.drawCircle(x, y, r, p)
        }
        return b.asImageBitmap()
    }
}

/** Pinta lo aprobado: verde liso o el color que elegiste. */
fun DrawScope.encendido(pal: Pal) = drawRect(pal.apr)

// ---------- Portada ----------
/** Estado de la portada (solo al abrir): 0 = a la vista, 1 = la luz ya cabe en el ícono y quedó la malla. Se lee al dibujar. */
object Portada {
    var visible by mutableStateOf(true)
    val p = mutableFloatStateOf(0f)
    /** Alguien pide entrar (tocó una pestaña, abrió la búsqueda, empezó el recorrido…). */
    var pedir by mutableStateOf(false)
    fun entrar() { if (visible) pedir = true }
}

/** Lo último que se supo del avance, para mostrar la cifra desde el primer cuadro (la página la confirma al despertar). */
object Ultimo { var pct = ""; var creditos = "" }

/**
 * Lo primero que se ve: la luz de puntos, el signo que llega desde el ícono, tu avance y, deslizando, la malla.
 * Al deslizar, el signo se cierra, abre los ojos y viaja con la luz, que se encoge con tu dedo hasta caber en el ícono. Con «quitar animaciones», cambia directo.
 */
@Composable
fun PortadaVista(m: Malla?) {
    // Lo que entra animado (la bienvenida, los títulos) espera esta señal: vale también si la app se rearmó sin portada
    LaunchedEffect(Est.listo && m != null) { if (Est.listo && m != null) Est.entradaFin = true }
    if (!Portada.visible) return
    val scope = rememberCoroutineScope()
    val llega = remember { Animatable(if (Est.reducido) 1f else 0f) }
    val texto = remember { Animatable(if (Est.reducido) 1f else 0f) }
    val sube = remember { Animatable(0f) }
    val listo = Est.listo && m != null
    val saltar = Est.bienvenida || (listo && (m!!.landing || m.primera))
    fun irA(meta: Float, v: Float = 0f) { scope.launch {
        if (Est.reducido) sube.snapTo(meta) else sube.animateTo(meta, spring(dampingRatio = if (meta == 1f) .92f else .75f, stiffness = 260f), initialVelocity = v) { Portada.p.floatValue = value }
        Portada.p.floatValue = meta
        if (meta == 1f) Portada.visible = false
    } }
    LaunchedEffect(Unit) { launch { llega.animateTo(1f, spring(dampingRatio = .74f, stiffness = 170f)) }; kotlinx.coroutines.delay(160); texto.animateTo(1f, tween(380, easing = SALIDA)) }
    LaunchedEffect(Portada.pedir, listo, saltar) {
        if (listo && saltar) { Est.entradaFin = true; irA(1f) }
        else if (Portada.pedir && listo) { Portada.pedir = false; irA(1f) }
    }
    // La portada espera a que la malla esté lista (nada de pantalla negra); si la página no contesta en 25 s, se quita igual
    LaunchedEffect(Est.listo, m == null) { if (Est.listo && m == null) { kotlinx.coroutines.delay(19000); irA(1f) } }
    val pct = if (listo) pctTexto(m!!.pct) else Ultimo.pct
    val cr = if (listo) creditosTexto(m!!) else Ultimo.creditos
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val anchoPx = constraints.maxWidth; val altoPx = constraints.maxHeight
        val luces = Fondo.luces; var luz by remember { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(anchoPx, altoPx, luces) { luz = withContext(Dispatchers.Default) { Luz.portada(anchoPx, altoPx, luces) } }
        val d = LocalDensity.current
        val alto = maxHeight; val ancho = maxWidth
        val tinta = Color.White; val recorte = remember { Path() }; val arriba = Est.top
        // Sale del verde del arranque del sistema: la luz aparece encima, sin salto
        val prende = remember { Animatable(if (Est.reducido) 1f else 0f) }
        LaunchedEffect(luz != null) { if (luz != null) prende.animateTo(1f, tween(360)) }
        Box(Modifier.fillMaxSize().graphicsLayer { val p = Portada.p.floatValue; alpha = if (saltar) 1f - p.coerceIn(0f, 1f) else ((1f - p) / .12f).coerceIn(0f, 1f); translationY = if (p < 0f) -p * size.height else 0f }
            .drawWithContent {
                val k = Portada.p.floatValue.coerceIn(0f, 1f)
                if (k <= 0f || saltar) drawContent() else {
                    // De la pantalla entera al ícono de arriba a la izquierda
                    val q = k * k * (3f - 2f * k); val x = 20.dp.toPx() * q; val y = (arriba + 14.dp).toPx() * q; val t = 44.dp.toPx()
                    val w = size.width + (t - size.width) * q; val h = size.height + (t - size.height) * q; val r = 14.dp.toPx() + 30.dp.toPx() * (1f - q)
                    recorte.reset(); recorte.addRoundRect(androidx.compose.ui.geometry.RoundRect(x, y, x + w, y + h, CornerRadius(r))); clipPath(recorte) { this@drawWithContent.drawContent() }
                }
            }
            .drawBehind { drawRect(Verde.A); drawRect(luces.a, alpha = prende.value); luz?.let { drawImage(it, alpha = prende.value) } }
            .clearAndSetSemantics { contentDescription = "Portada: " + (if (pct.isBlank()) "Mallas, no oficial" else "$pct de tu carrera, $cr") + ". Toca o desliza para ver tu malla"; role = Role.Button; onClick { Portada.entrar(); true } }
            .pointerInput(Unit) { detectTapGestures { Portada.entrar() } }
            .pointerInput(Unit) {
                val vt = androidx.compose.ui.input.pointer.util.VelocityTracker(); var y = 0f
                detectVerticalDragGestures(onDragStart = { vt.resetTracking(); y = sube.value * size.height },
                    onDragEnd = { val v = -vt.calculateVelocity().y; if (Est.listo && Est.malla != null && (y > .22f * size.height || v > 900f)) irA(1f, v / size.height) else irA(0f, v / size.height) },
                    onDragCancel = { irA(0f) }) { ch, dy ->
                    y -= dy; vt.addPosition(ch.uptimeMillis, Offset(0f, -y))
                    val q = (if (y < 0f || !Est.listo || Est.malla == null) -banda(-y, size.height.toFloat(), density) else y) / size.height
                    scope.launch { sube.snapTo(q); Portada.p.floatValue = q }
                }
            }) {
            // El signo sale del centro (donde lo deja el arranque del sistema) y sube a su lugar mientras crece
            Canvas(Modifier.fillMaxSize().graphicsLayer { val k = Portada.p.floatValue; compositingStrategy = if (k > .05f && k < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }) {
                val t = llega.value; val k = Portada.p.floatValue.coerceIn(0f, 1f)
                val r0 = 288.dp.toPx() * .387f / 2f; val r1 = size.width.coerceAtMost(size.height * .5f) * .46f / 2f
                // Y al entrar viaja hasta el ícono, cerrado y con los ojos abiertos a mitad de camino
                val q = if (saltar) 0f else k * k * (3f - 2f * k); val ojos = kotlin.math.sin(k * Math.PI.toFloat()).coerceIn(0f, 1f)
                val x0 = center.x; val y0 = center.y + (size.height * .34f - center.y) * t; val rr = (r0 + (r1 - r0) * t)
                val x1 = 42.dp.toPx(); val y1 = (arriba + 36.dp).toPx()
                signo(tinta, Offset(x0 + (x1 - x0) * q, y0 + (y1 - y0) * q), (rr + (13.5f.dp.toPx() - rr) * q) / 1.04f, j = (ojos * 1.5f).coerceAtMost(1f), e = ((ojos - .45f) / .4f).coerceIn(0f, 1f))
            }
            // La cifra y su frase
            Column(Modifier.fillMaxWidth().padding(top = alto * .5f).graphicsLayer { alpha = texto.value * (1f - Portada.p.floatValue * 4f).coerceIn(0f, 1f); translationY = (1f - texto.value) * 14.dp.toPx() }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (pct.isNotBlank()) {
                    TS(pct, with(d) { (minOf(96.dp, ancho * .26f) / fontScale).value.roundToInt() }, tinta, max = 1, align = TextAlign.Center, md = false, lh = 100f)
                    TS(cr, 24, tinta, Modifier.graphicsLayer { alpha = .86f }, max = 1, align = TextAlign.Center, md = false)
                } else TS("Mallas", 56, tinta, max = 1, md = false)
                Spacer(Modifier.height(10.dp))
                T("NO OFICIAL", ts(12, 500, tinta.copy(alpha = .80f), 1f, true))
            }
            if (!listo) Orbita(tinta, Modifier.align(Alignment.BottomCenter).padding(bottom = Est.bottom + 76.dp).size(28.dp))
        }
    }
}

fun pctTexto(p: Float): String = String.format(java.util.Locale("es", "CO"), "%.1f%%", p.toDouble())
/** «Créditos aprobados: 3 / 180» → «3 de 180 créditos». */
fun creditosTexto(m: Malla): String { val n = creditosDe(m); return if (n.isBlank()) "" else "$n créditos" }
fun creditosDe(m: Malla): String { val x = Regex("(\\d+)\\s*/\\s*(\\d+)").find(m.total) ?: return ""; return "${x.groupValues[1]} de ${x.groupValues[2]}" }

// ---------- Puntos en órbita (cargar) ----------
/** Tres puntos que dan vueltas mientras algo carga. Solo corre mientras se ve. */
@Composable fun Orbita(c: Color, modifier: Modifier = Modifier) {
    var ve by remember { mutableStateOf(true) }   // fuera de la vista no da vueltas
    val t = bucle(ve, 1100)
    Canvas(modifier.onGloballyPositioned { val b = it.boundsInWindow(); val v = b.width > 0f && b.height > 0f; if (v != ve) ve = v }) {
        val r = size.minDimension * .36f; val v = if (Est.reducido) 0f else t.floatValue
        for (k in 0 until 3) { val a = (v + k / 3f) * 2f * Math.PI.toFloat(); drawCircle(c.copy(alpha = c.alpha * (1f - k * .28f)), size.minDimension * .11f, Offset(center.x + cos(a) * r, center.y + sin(a) * r)) }
    }
}

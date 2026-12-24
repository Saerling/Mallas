package com.saerling.mallas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * La luz de la portada como fondo de toda la app: se queda quieta detrás y lo que se mueve es el contenido.
 * [forma] = 1 es la que escogió Juan el 24 dic: la luz en todo, también de día. 0 (fondo liso) y 2 (de día en claro) quedan solo para comparar en las muestras.
 */
object Fondo {
    var forma by mutableIntStateOf(1)
    val activo: Boolean get() = forma > 0

    /** Los tres colores de la luz de cada tema y cuánto se ve detrás del contenido (1 = como en la portada). */
    class Luces(val a: Color, val b: Color, val c: Color, val fuerza: Float) {
        /** El punto más encendido que puede quedar detrás de un texto. */
        fun punto(f: Float = fuerza): Color = lerp(a, lerp(b, c, .8f), f)
    }
    private class Tono(val pal: Pal, val luces: Luces)
    private val hechos = HashMap<String, Tono>()
    private fun contraste(x: Color, y: Color): Float { val p = x.luminance() + .05f; val q = y.luminance() + .05f; return maxOf(p, q) / minOf(p, q) }
    /** Oscurece [c] hasta que su luz no pase de [tope]. */
    private fun hondo(c: Color, tope: Float): Color { var x = c; repeat(40) { if (x.luminance() <= tope) return x; x = lerp(x, Color.Black, .06f) }; return x }

    private fun tono(): Tono {
        val osc = Est.oscura; val n = if (Est.nord) "Nord" else (Est.malla?.apar?.color ?: Est.colorUltimo).ifBlank { "Luz verde" }
        // Un color que no es de la lista (elegido en la web y traído con el respaldo) también tiñe la luz
        val propio = if (COLORES.any { it.first == n }) null else Est.malla?.tema?.ok
        return synchronized(hechos) { hechos.getOrPut("$n ${Est.dark} $osc ${propio?.toArgb()}") { hacer(n, osc, propio) } }
    }
    val pal: Pal get() = tono().pal
    val luces: Luces get() = tono().luces

    private fun hacer(n: String, osc: Boolean, propio: Color?): Tono {
        val (_, noche, dia) = COLORES.firstOrNull { it.first == n } ?: propio?.let { Triple(n, legible(it, true), it) } ?: COLORES[0]
        val verde = n == "Luz verde" || propio == null && COLORES.none { it.first == n }; val bn = n == "Blanco y negro"; val nord = n == "Nord"
        val b0 = when { nord -> if (osc) NordOscuro else NordClaro; osc -> Oscuro; else -> Claro }
        val a = when {
            !osc -> b0.bg
            Est.dark -> when { verde -> Verde.A; nord -> b0.bg; bn -> Color(0xFF09090A); else -> hondo(lerp(Color.Black, dia, .16f), .008f) }
            else -> when { verde -> Color(0xFF0A3A29); nord -> Color(0xFF3A4A63); bn -> Color(0xFF26272A); else -> hondo(lerp(Color.Black, dia, .5f), .034f) }
        }
        val b = when { verde -> if (osc && !Est.dark) Color(0xFF12935F) else Verde.B; bn -> if (osc) Color(0xFF55565B) else Color(0xFF8B8A83); nord -> Color(0xFF5E81AC); else -> dia }
        val c = when { verde -> if (osc) Verde.C else Color(0xFF9CCB4F); bn -> if (osc) Color(0xFFD5D5DA) else Color(0xFFB9B7AE); else -> noche }
        val w = when { osc -> Color.White; verde -> Color(0xFF14210F); nord -> Color(0xFF1F2530); else -> Color(0xFF151714) }
        val texto = lerp(a, w, if (osc) .97f else .95f); val dim = lerp(a, w, if (nord) .95f else .90f); val faint = lerp(a, w, .85f)
        val ok = if (osc) noche else dia
        val conLuz = verde
        var p = b0.copy(bg = a, text = texto, dim = dim, faint = faint, ink = texto, inkOn = a,
            surface = lerp(a, w, if (osc) .075f else 0f).let { if (osc) it else lerp(it, Color.White, .6f) }.copy(alpha = .74f),
            surface2 = lerp(a, w, if (osc) .125f else .05f).copy(alpha = .80f), chip = w.copy(alpha = if (osc) .11f else .08f), border = w.copy(alpha = if (osc) .13f else .12f),
            dock = lerp(a, w, if (osc) .10f else 0f).copy(alpha = .95f), sheet = lerp(a, w, if (osc) .07f else 0f).let { if (osc) it else lerp(it, Color.White, .6f) },
            off = lerp(a, w, .38f), alert = if (n == "Coral") (if (osc) Color(0xFFFF9BD0) else Color(0xFF9C1060)) else if (osc) Color(0xFFFF9195) else Color(0xFFB3242B))
        p = when {
            verde -> p.copy(acc = if (osc) Color(0xFFD3EBA4) else Verde.B, apr = Verde.B, aprOn = Color.White, luz = true)
            bn -> p.copy(acc = if (osc) Color(0xFFD8C8A2) else Color(0xFF6E521F), apr = p.ink, aprOn = p.inkOn, luz = false)
            nord -> p.copy(acc = if (osc) Color(0xFF9FD2E0) else Color(0xFF3F5E86), ink = b0.ink, inkOn = b0.inkOn, apr = b0.ink, aprOn = b0.inkOn, luz = false)
            else -> p.copy(ink = ok, inkOn = sobre(ok), apr = ok, aprOn = sobre(ok), luz = false, acc = legible(ok, osc))
        }
        // La luz baja solo lo necesario para que el texto más tenue se lea aun sobre el punto más encendido.
        // El acento solo va en títulos grandes: ahí basta con 3,3
        var f = if (osc) .70f else .42f
        val muestra = Luces(a, b, c, f)
        while (f > .04f && minOf(contraste(p.faint, muestra.punto(f)), contraste(p.faint, lerp(a, b, f)), contraste(p.acento, muestra.punto(f)) * 1.4f) < 4.6f) f -= .01f
        return Tono(p, Luces(a, b, c, f))
    }

    /** La franja de puntos de este tema. Se hace una vez por tema y tamaño. */
    private val franjas = HashMap<String, ImageBitmap>()
    fun franja(l: Luces, w: Int, h: Int): ImageBitmap = synchronized(franjas) {
        if (franjas.size > 1) franjas.clear()
        franjas.getOrPut("${l.a.toArgb()} ${l.b.toArgb()} $w $h") { Luz.puntos(w, h, l.a, l.b, l.c) }
    }

    /** Para las ventanas de la página: los mismos colores y la misma luz. */
    fun css(w: Int, h: Int): String {
        val p = pal; val l = luces; fun x(c: Color) = "rgba(${(c.red * 255).toInt()},${(c.green * 255).toInt()},${(c.blue * 255).toInt()},${c.alpha})"
        val ancho = 540; val b = Luz.puntos(ancho, ancho * h / w.coerceAtLeast(1), l.a, l.b, l.c).asAndroidBitmap()
        val sobreA = android.graphics.Bitmap.createBitmap(b.width, b.height, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(sobreA).apply { drawColor(l.a.toArgb()); drawBitmap(b, 0f, 0f, android.graphics.Paint().apply { alpha = (l.fuerza * 255).toInt() }) }
        val o = java.io.ByteArrayOutputStream(); sobreA.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, o)
        val img = "url(data:image/jpeg;base64," + android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.NO_WRAP) + ")"
        val osc = Est.oscura
        return "html[data-app][data-fondo][data-theme]{--bg:${x(p.bg)};--surface:${x(p.sheet)};--surface-2:${x(p.surface2.copy(alpha = 1f))};--border:${x(p.border)};--line:${x(p.border)};" +
            "--text:${x(p.text)};--text-dim:${x(p.dim)};--faint:${x(p.faint)};--ink:${x(p.ink)};--ink-on:${x(p.inkOn)};--chip:${x(p.chip)};--sheet:${x(p.sheet)};--sheet-2:${x(p.surface2.copy(alpha = 1f))};" +
            "--glass:${x(p.dock)};--dock:${x(p.dock)};--off:${x(p.off)};--F:${x(p.F)};--D:${x(p.D)};--L:${x(p.L)};--N:${x(p.N)};" +
            // Botones, enlaces y «aprobada» de la página, con los mismos colores que la parte nativa
            "--primary:${x(p.ink)};--on-primary:${x(p.inkOn)};--primary-soft:${x(p.ink.copy(alpha = .15f))};--ok:${x(p.apr)};--ok-on:${x(p.aprOn)};" + (if (osc) "--lk-l:64%;--lk-s:72%;--hm-l:60%;" else "") +
            (if (osc) "--success:#6fdc8c;--warning:#f7b65c;--danger:#ff8d91;--alert:#ff8d91;color-scheme:dark}" else "--success:#1b6b2f;--warning:#7f4f0a;--danger:#b3262c;color-scheme:light}") +
            "html[data-app][data-fondo][data-theme] .rv-score{color:${if (osc) "#f7b65c" else "#7f4f0a"}}" +
            "html[data-app][data-fondo] body{background:transparent!important}" +
            "html[data-app][data-fondo] .modal-overlay.larga .modal-content{background:$img bottom/100% auto no-repeat ${x(p.bg)}!important}"
    }
}

/** ¿La interfaz se ve sobre oscuro? Con la luz en todo, también de día. */
val Est.oscura: Boolean get() = dark || Fondo.forma == 1

/** El tamaño de la ventana, al día también cuando se arma por primera vez o se gira. */
@Composable
private fun medida(): IntSize {
    val v = LocalView.current
    var t by remember(v) { mutableStateOf(IntSize(v.width, v.height)) }
    DisposableEffect(v) {
        val o = android.view.View.OnLayoutChangeListener { _, a, b, c, d, _, _, _, _ -> t = IntSize(c - a, d - b) }
        v.addOnLayoutChangeListener(o); t = IntSize(v.width, v.height); onDispose { v.removeOnLayoutChangeListener(o) }
    }
    return t
}

/** El fondo quieto de toda la app, detrás de todo. En la portada va entero y al entrar a la malla baja. */
@Composable
fun FondoVista() {
    if (!Fondo.activo) return
    val l = Fondo.luces; val v = medida()
    var b by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(l, v) { if (v.width > 0 && v.height > 0) b = withContext(Dispatchers.Default) { Fondo.franja(l, v.width, v.height) } }
    // Sale del verde del arranque del sistema: el fondo toma su color y la luz aparece, sin salto
    val color = remember { Animatable(if (Portada.visible) 0f else 1f) }; val luz = remember { Animatable(0f) }
    LaunchedEffect(Unit) { if (Est.reducido) color.snapTo(1f) else color.animateTo(1f, tween(360)) }
    LaunchedEffect(b != null) { if (b != null) { if (Est.reducido) luz.snapTo(1f) else luz.animateTo(1f, tween(360)) } }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(lerp(Verde.A, l.a, color.value))
        val p = if (Portada.visible) Portada.p.floatValue.coerceIn(0f, 1f) else 1f
        b?.let { drawImage(it, topLeft = Offset(0f, size.height - it.height), alpha = (1f + (l.fuerza - 1f) * p) * luz.value) }
    }
}

/** Fondo de una pantalla completa que se abre encima (Ajustes, bienvenida): el mismo, en el mismo sitio. */
@Composable
fun Modifier.fondoPantalla(pal: Pal): Modifier {
    if (!Fondo.activo) return background(pal.bg)
    val l = Fondo.luces; val v = medida()
    val b = remember(l, v) { if (v.width > 0 && v.height > 0) Fondo.franja(l, v.width, v.height) else null }
    return drawBehind { drawRect(l.a); if (b != null) drawImage(b, topLeft = Offset(0f, size.height - b.height), alpha = l.fuerza) }
}

/** Le pasa a la página los colores del fondo cada vez que cambia el tema. */
@Composable
fun PintaPagina(poner: (String) -> Unit) {
    val l = Fondo.luces; val v = medida()
    LaunchedEffect(l, v) { if (v.width > 0 && v.height > 0) poner(withContext(Dispatchers.Default) { Fondo.css(v.width, v.height) }) }
}

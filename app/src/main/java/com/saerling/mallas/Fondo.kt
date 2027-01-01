package com.saerling.mallas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity

/**
 * Papel con puntos («ya no me gusta la luz de fondo en todo, está bien solo al abrir», 31 dic): el fondo quieto de toda la app, de día y de noche.
 * La luz verde queda en la portada y en el ícono. Cada color de Apariencia cambia lo aprobado, el acento y la luz de la portada, y tiñe apenas el papel.
 */
object Fondo {
    /** Los tres colores de la luz de la portada de cada tema. */
    class Luces(val a: Color, val b: Color, val c: Color)
    private class Tono(val pal: Pal, val luces: Luces)
    private val hechos = HashMap<String, Tono>()
    private fun contraste(x: Color, y: Color): Float { val p = x.luminance() + .05f; val q = y.luminance() + .05f; return maxOf(p, q) / minOf(p, q) }
    /** Lleva [c] hacia [hacia] hasta que se lea sobre [sobre]. */
    private fun lee(c: Color, sobre: Color, hacia: Color, min: Float): Color { var x = c; repeat(40) { if (contraste(x, sobre) >= min) return x; x = lerp(x, hacia, .05f) }; return x }

    private fun tono(): Tono {
        val n = if (Est.nord) "Nord" else (Est.malla?.apar?.color ?: Est.colorUltimo).ifBlank { "Luz verde" }
        // Un color que no es de la lista (elegido en la web y traído con el respaldo) también tiñe
        val propio = if (COLORES.any { it.first == n }) null else Est.malla?.tema?.ok
        return synchronized(hechos) { hechos.getOrPut("$n ${Est.dark} ${propio?.toArgb()}") { hacer(n, Est.dark, propio) } }
    }
    val pal: Pal get() = tono().pal
    val luces: Luces get() = tono().luces

    private fun hacer(n: String, osc: Boolean, propio: Color?): Tono {
        val (_, noche, dia) = COLORES.firstOrNull { it.first == n } ?: propio?.let { Triple(n, legible(it, true), it) } ?: COLORES[0]
        val verde = n == "Luz verde" || propio == null && COLORES.none { it.first == n }; val bn = n == "Blanco y negro"; val nord = n == "Nord"
        val b0 = if (osc) Oscuro else Claro
        if (verde) return Tono(b0, Luces(if (osc) Color(0xFF02100A) else Color(0xFF063323), if (osc) Verde.B else Color(0xFF12935F), Verde.C))
        val papel = when { nord -> if (osc) Color(0xFF2E3440) else Color(0xFFECEFF4); bn -> if (osc) Color(0xFF080809) else Color(0xFFF5F5F4)
            else -> lerp(if (osc) Color(0xFF08090A) else Color(0xFFF6F6F3), dia, if (osc) .05f else .035f) }
        val otro = if (osc) Color.White else Color.Black
        val tarj = if (!osc) Color.White else if (nord) Color(0xFF3B4252) else lerp(papel, Color.White, .055f)
        val gris = lerp(papel, otro, if (osc) .13f else .06f)
        val apr = when { bn -> if (osc) Color(0xFFECECEF) else Color(0xFF1F2023); nord -> Color(0xFF4C6F98); else -> lee(dia, Color.White, Color.Black, 4.7f) }
        val acc = when { bn -> if (osc) Color(0xFFD5D5DA) else Color(0xFF3A3C42); osc -> lee(noche, gris, Color.White, 5f); else -> lee(dia, gris, Color.Black, 4.7f) }
        val p = b0.copy(bg = papel, surface = tarj, surface2 = gris, chip = gris, inkOn = papel, sheet = papel, dock = (if (osc) lerp(papel, Color.White, .10f) else Color.White).copy(alpha = .96f),
            dim = if (nord) lerp(papel, otro, if (osc) .80f else .66f) else b0.dim, faint = if (nord) lerp(papel, otro, if (osc) .72f else .64f) else b0.faint,
            acc = acc, apr = apr, aprOn = if (bn && osc) Color(0xFF111113) else Color.White, alert = if (n == "Coral") (if (osc) Color(0xFFFF9BD0) else Color(0xFF9C1060)) else if (nord && osc) Color(0xFFFFC4BD) else b0.alert)
        return Tono(p, if (bn) Luces(Color(0xFF09090A), Color(0xFF55565B), Color(0xFFD5D5DA)) else Luces(lerp(Color.Black, dia, if (osc) .13f else .3f), dia, noche))
    }

    /** Un punto cada 15 dp, en una baldosa que se repite: se dibuja una vez y el resto lo hace la tarjeta gráfica. */
    private var baldosa: Triple<Int, Int, ImageBitmap>? = null
    fun puntos(lado: Int, c: Color): ImageBitmap = synchronized(hechos) {
        baldosa?.let { if (it.first == lado && it.second == c.toArgb()) return it.third }
        val b = android.graphics.Bitmap.createBitmap(lado, lado, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(b).drawCircle(lado / 2f, lado / 2f, lado * .08f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = c.toArgb() })
        b.asImageBitmap().also { baldosa = Triple(lado, c.toArgb(), it) }
    }
    val punto: Color get() = if (Est.dark) Color(0x15FFFFFF) else Color(0x14121512)

    /** Para las ventanas de la página: los mismos colores y el mismo papel. */
    fun css(): String {
        val p = pal; fun x(c: Color) = "rgba(${(c.red * 255).toInt()},${(c.green * 255).toInt()},${(c.blue * 255).toInt()},${c.alpha})"
        val osc = Est.dark
        return "html[data-app][data-fondo][data-theme]{--bg:${x(p.bg)};--surface:${x(p.surface)};--surface-2:${x(p.surface2)};--border:${x(p.border)};--line:${x(p.dockEdge)};" +
            "--text:${x(p.text)};--text-dim:${x(p.dim)};--faint:${x(p.faint)};--ink:${x(p.ink)};--ink-on:${x(p.inkOn)};--chip:${x(p.chip)};--sheet:${x(p.sheet)};--sheet-2:${x(p.surface)};" +
            "--glass:${x(p.dock)};--dock:${x(p.dock)};--off:${x(p.off)};--F:${x(p.F)};--D:${x(p.D)};--L:${x(p.L)};--N:${x(p.N)};" +
            // Botones, enlaces y «aprobada» de la página, con los mismos colores que la parte nativa
            "--primary:${x(p.ink)};--on-primary:${x(p.inkOn)};--primary-soft:${x(p.chip)};--ok:${x(p.apr)};--ok-on:${x(p.aprOn)};--ac:${x(p.acento)};" + (if (osc) "--lk-l:64%;--lk-s:72%;--hm-l:60%;" else "") +
            (if (osc) "--success:#5fd694;--warning:#f0a24a;--danger:#ff8f84;--alert:#ff8f84;color-scheme:dark}" else "--success:#127044;--warning:#8f560d;--danger:#b0392f;color-scheme:light}") +
            "html[data-app][data-fondo][data-theme] .rv-score{color:${if (osc) "#f0a24a" else "#8f560d"}}" +
            "html[data-app][data-fondo] body{background:transparent!important}" +
            "html[data-app][data-fondo] .modal-overlay :is(.modal-content){background:radial-gradient(circle,${x(punto)} 1.1px,transparent 1.4px) 0 0/15px 15px ${x(p.bg)}!important}" +
            // Los cupos: una tarjeta blanca por grupo, con su título en serif y los cupos en una píldora
            "html[data-app][data-fondo] .grupo-item{background:var(--surface)!important;border:1px solid var(--border)!important;border-radius:24px!important;padding:14px 15px 15px!important}" +
            "html[data-app][data-fondo] .grupo-item strong{font:400 1.5rem/1.1 var(--serif,serif)!important}" +
            "html[data-app][data-fondo] .cupo-badge{background:color-mix(in srgb,var(--success) 15%,var(--surface))!important;color:var(--success)!important;font-weight:600;border:0!important}html[data-app][data-fondo] .cupo-badge.cupo-lleno{background:color-mix(in srgb,var(--danger) 14%,var(--surface))!important;color:var(--danger)!important}" +
            "html[data-app][data-fondo] .grupo-item .hor-addbtn{width:100%;min-height:46px;margin-top:10px;justify-content:center}"
    }
}

/** El papel de una pantalla completa (la app entera, Ajustes, la bienvenida): siempre en el mismo sitio, sin animarse. */
@Composable
fun Modifier.fondoPantalla(pal: Pal): Modifier {
    val lado = (15 * LocalDensity.current.density).toInt().coerceAtLeast(8); val c = Fondo.punto
    val pincel = remember(lado, c) { ShaderBrush(ImageShader(Fondo.puntos(lado, c), TileMode.Repeated, TileMode.Repeated)) }
    return drawBehind { drawRect(pal.bg); drawRect(pincel) }
}

/** El fondo de toda la app, detrás de todo. */
@Composable
fun FondoVista() { Canvas(Modifier.fillMaxSize().fondoPantalla(Fondo.pal)) { } }

/** Le pasa a la página los colores cada vez que cambia el tema. */
@Composable
fun PintaPagina(poner: (String) -> Unit) { val p = Fondo.pal; LaunchedEffect(p, Est.dark) { poner(Fondo.css()) } }

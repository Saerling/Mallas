@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.saerling.mallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.togetherWith
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.withStyle
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.heightIn
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ============================================================================
   Interfaz nativa de Mallas. La página empaquetada sigue siendo el motor (estados, requisitos, avance,
   Calculadora, SIA…) y le pasa a la app lo que hay que dibujar; aquí se dibuja con Compose.
   ============================================================================ */

// ---------- Datos que manda la página ----------
@androidx.compose.runtime.Immutable data class Mat(val id: String, val n: String, val c: Int, val k: String, val st: String, val lib: String,
               val rq: List<String>, val rv: List<String>, val calc: Boolean)
sealed interface Item
@androidx.compose.runtime.Immutable data class Cat(val n: String) : Item
@androidx.compose.runtime.Immutable data class MatItem(val m: Mat) : Item
@androidx.compose.runtime.Immutable data class Sem(val s: String, val t: String, val cr: String, val items: List<Item>)
@androidx.compose.runtime.Immutable data class Kpi(val l: String, val v: String, val s: String)
@androidx.compose.runtime.Immutable data class Acc(val id: String, val t: String, val on: Boolean)
@androidx.compose.runtime.Immutable data class Dt(val i: Int, val t: String, val on: Boolean)
@androidx.compose.runtime.Immutable data class Prox(val hora: String, val cuando: String, val nombre: String, val cls: String)
@androidx.compose.runtime.Immutable data class Malla(val sems: List<Sem>, val kpis: List<Kpi>, val total: String, val perc: String, val pct: Float,
                 val acc: List<Acc>, val dt: List<Dt>, val prog: String, val hint: String, val plan: Boolean,
                 val links: Boolean, val landing: Boolean, val tab: String, val prox: Prox?, val dark: Boolean, val version: String,
                 val tema: Tema = Tema(), val calc: Calc? = null, val agr: List<Agr> = emptyList(), val hor: Hor? = null, val lib: Lib? = null, val info: Info? = null,
                 val apar: Apar? = null, val primera: Boolean = false, val carreras: List<Carrera>? = null, val presion: String = "") {
    val mats: Map<String, Mat> by lazy { sems.flatMap { s -> s.items.mapNotNull { (it as? MatItem)?.m } }.associateBy { it.id } }
}
/** Una carrera de la bienvenida: clave, nombre, nombre corto, créditos, materias, créditos por semestre, % aprobado y sello. */
@androidx.compose.runtime.Immutable data class Carrera(val k: String, val n: String, val corto: String, val cr: Int, val mats: Int, val sems: List<Int>, val pct: Int, val sello: String)
@androidx.compose.runtime.Immutable data class MenuItem(val t: String, val l: String, val i: Int, val on: Boolean, val off: Boolean)
@androidx.compose.runtime.Immutable data class Menu(val id: String, val n: String, val items: List<MenuItem>)

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }

fun parseMalla(json: String): Malla? = runCatching {
    val o = JSONObject(json)
    val sems = o.optJSONArray("sems")?.let { a -> (0 until a.length()).mapNotNull { i ->
        val s = a.optJSONObject(i) ?: return@mapNotNull null
        val items = s.optJSONArray("items")?.let { ia -> (0 until ia.length()).mapNotNull { j ->
            val it = ia.optJSONObject(j) ?: return@mapNotNull null
            when (it.optString("t")) {
                "cat" -> Cat(it.optString("n"))
                "m" -> MatItem(Mat(it.optString("id"), it.optString("n"), it.optInt("c"), it.optString("k"), it.optString("st"),
                    it.optString("lib"), it.optJSONArray("rq").strings(), it.optJSONArray("rv").strings(), it.optBoolean("calc")))
                else -> null
            }
        } } ?: emptyList()
        Sem(s.optString("s"), s.optString("t"), s.optString("cr"), items)
    } } ?: emptyList()
    val kpis = o.optJSONArray("kpis")?.let { a -> (0 until a.length()).mapNotNull { val k = a.optJSONObject(it) ?: return@mapNotNull null; Kpi(k.optString("l"), k.optString("v"), k.optString("s")) } } ?: emptyList()
    val acc = o.optJSONArray("acc")?.let { a -> (0 until a.length()).mapNotNull { val k = a.optJSONObject(it) ?: return@mapNotNull null; Acc(k.optString("id"), k.optString("t"), k.optBoolean("on")) } } ?: emptyList()
    val dt = o.optJSONArray("dt")?.let { a -> (0 until a.length()).mapNotNull { val k = a.optJSONObject(it) ?: return@mapNotNull null; Dt(k.optInt("i"), k.optString("t"), k.optBoolean("on")) } } ?: emptyList()
    val p = o.optJSONObject("prox")?.let { Prox(it.optString("hora"), it.optString("cuando"), it.optString("nombre"), it.optString("cls")) }
    Malla(sems, kpis, o.optString("total"), o.optString("perc"), o.optDouble("pct", 0.0).toFloat(), acc, dt, o.optString("prog"),
        o.optString("hint"), o.optBoolean("plan"), o.optBoolean("links"), o.optBoolean("landing"), o.optString("tab", "malla"), p,
        o.optBoolean("dark", true), o.optString("version"),
        o.optJSONObject("tema")?.let { t -> Tema(colorDe(t.optString("ok")), colorDe(t.optString("okOn")), colorDe(t.optString("req"))) } ?: Tema(),
        o.optJSONObject("calc")?.let { runCatching { parseCalc(it) }.getOrNull() }, o.optJSONArray("agr")?.let { runCatching { parseAgr(it) }.getOrNull() } ?: emptyList(),
        o.optJSONObject("hor")?.let { runCatching { parseHor(it) }.getOrNull() }, o.optJSONObject("lib")?.let { runCatching { parseLib(it) }.getOrNull() },
        o.optJSONObject("info")?.let { runCatching { parseInfo(it) }.getOrNull() }, o.optJSONObject("apar")?.let { Apar(it.optString("modo"), it.optString("color")) },
        o.optBoolean("primera"), o.optJSONArray("carreras")?.let { a -> (0 until a.length()).mapNotNull { i -> val c = a.optJSONObject(i) ?: return@mapNotNull null
            val ss = c.optJSONArray("s"); Carrera(c.optString("k"), c.optString("n"), c.optString("c"), c.optInt("cr"), c.optInt("m"),
                if (ss == null) emptyList() else (0 until ss.length()).map { ss.optInt(it) }, c.optInt("p"), c.optString("b")) } }, o.optString("presion"))
}.getOrNull()

/** El color elegido en Apariencia, tal como lo pinta la página (la Malla nativa usa los mismos). */
@androidx.compose.runtime.Immutable data class Tema(val ok: Color? = null, val okOn: Color? = null, val req: Color? = null)
/** Apariencia guardada en la página (viaja con el respaldo): modo (noche, dia, auto) y color. */
@androidx.compose.runtime.Immutable data class Apar(val modo: String, val color: String)
fun colorDe(hex: String): Color? = if (hex.isBlank()) null else runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
fun paleta(): Pal {
    if (Est.nord) return if (Est.dark) NordOscuro else NordClaro
    val b = if (Est.dark) Oscuro else Claro
    val t = Est.malla?.tema ?: return b
    val ok = t.ok
    return b.copy(ink = ok ?: b.ink, inkOn = if (ok != null) (t.okOn ?: if (ok.luminance() > 0.45f) Color(0xFF0B1020) else Color.White) else b.inkOn, late = t.req ?: b.late,
        acc = if (ok == null || esGris(ok)) b.acc else legible(ok, Est.dark))
}

fun parseMenu(json: String): Menu? = runCatching {
    val o = JSONObject(json)
    val a = o.getJSONArray("items")
    Menu(o.optString("id"), o.optString("n"), (0 until a.length()).map { val it = a.getJSONObject(it)
        MenuItem(it.optString("t"), it.optString("l"), it.optInt("i"), it.optBoolean("on"), it.optBoolean("off")) })
}.getOrNull()

/** Todo lo que la interfaz nativa necesita saber, en estado observable. */
object Est {
    var malla by mutableStateOf<Malla?>(null)
    var dark by mutableStateOf(true)
    var tab by mutableStateOf("malla")
    var capa by mutableStateOf(false)          // una ventana de la página está abierta encima
    var drawer by mutableStateOf(false)
    var menu by mutableStateOf<Menu?>(null)
    var foco by mutableStateOf<String?>(null)
    var aviso by mutableStateOf<Pair<String, String>?>(null)
    var avisoN by mutableIntStateOf(0)
    var top by mutableStateOf(0.dp)
    var bottom by mutableStateOf(0.dp)
    var kb by mutableStateOf(false)
    var version by mutableStateOf("")
    var upd by mutableStateOf("")
    var picker by mutableStateOf<Pair<Long, Int>?>(null)
    var horDet by mutableStateOf<String?>(null)            // clase abierta en la semana del Horario
    var listo by mutableStateOf(false)                     // la página ya respondió: se retira la entrada
    var respaldo by mutableStateOf(false)                  // hoja de respaldo abierta
    var ancla by mutableStateOf<String?>(null)             // tarjeta de Info a la que hay que llevar la vista
    var anclaN by mutableIntStateOf(0)
    var aterriza by mutableIntStateOf(0)                   // una hoja se cerró con el dedo: la barra la «recibe»
    val opt = androidx.compose.runtime.mutableStateMapOf<String, String>()
    var cargas by mutableIntStateOf(0)
    var recargando by mutableStateOf(false)                 // la página se recarga por dentro (cambio de malla)
    var entradaFin by mutableStateOf(false)                 // terminó la entrada animada (la app se asienta)
    var anuncio by mutableStateOf(false)                   // ventana con recompensa abierta
    var anuncioEstado by mutableStateOf("")                // "", "cargando" o "error"
    var nordOk by mutableStateOf(false)                    // tema Nord ganado
    var nord by mutableStateOf(false)                      // tema Nord puesto
    var quietoHasta = 0L                                   // justo tras un cambio de malla: las tarjetas cambian sin tinta
    var reducido = false                                   // el sistema tiene las animaciones quitadas
    var presionModo by mutableStateOf("B")                 // al mantener presionado: "A" = en la malla (como antes), "B" = tarjeta flotante
    var focoA by mutableStateOf<String?>(null)             // materia enfocada en la propia malla (modo A)
    var bienvenida by mutableStateOf(false)                // «¿Qué estudias?» de la primera vez
    var recorrido by mutableIntStateOf(-1)                 // paso del recorrido (-1 = no se muestra)
    var pista by mutableStateOf(true)                      // mostrar la pista de la Malla (hasta el primer toque largo)                    // cuántas veces empezó a cargar la página   // estado que se muestra antes de que la página confirme   // elegir materia en Promedio: (semestre, fila)
    /** Al recrear la pantalla no quedan hojas ni paneles abiertos de antes. */
    fun reiniciar() { drawer = false; menu = null; foco = null; capa = false; malla = null; upd = ""; picker = null; horDet = null; listo = false; respaldo = false; ancla = null; opt.clear(); anuncio = false; anuncioEstado = ""; recargando = false; focoA = null; recorrido = -1 }
    /** Enfoca una materia como lo elegiste: en la malla (A) o en la tarjeta flotante (B). */
    fun enfocar(id: String?) { if (presionModo == "A") { foco = null; focoA = id } else { focoA = null; foco = id } }
}

/** Lo que la interfaz le pide a la página (y al teléfono). */
interface Acciones {
    fun js(code: String)
    fun ir(tab: String)
    fun vibrar(ms: Long)
    fun buscarActualizacion()
    fun importarRespaldo()
    fun verAnuncio()
    fun anuncioNo()
    fun nord(on: Boolean)
    /** Apariencia: modo "noche", "dia" o "auto" (sigue al teléfono). */
    fun modo(m: String)
    /** Apariencia: una de las paletas de COLORES ("Nord" pide el video si aún no lo tienes). */
    fun color(c: String)
    /** Ya dejaste presionada una materia: la pista de la Malla no hace falta más. */
    fun pistaVista()
    /** Bienvenida: carga la carrera elegida (y la segunda, si es doble titulación). */
    fun elegirCarrera(k: String, segunda: String?)
    /** Cómo se ve la presión larga: "A" en la malla, "B" tarjeta flotante. */
    fun presion(m: String)
    /** El recorrido terminó o se saltó. */
    fun recorridoListo()
}

// ---------- Diseño «Andén» ----------
@androidx.compose.runtime.Immutable data class Pal(val bg: Color, val surface: Color, val surface2: Color, val chip: Color, val border: Color, val text: Color, val dim: Color,
               val faint: Color, val ink: Color, val inkOn: Color, val live: Color, val late: Color, val alert: Color, val off: Color,
               val F: Color, val D: Color, val L: Color, val N: Color, val dock: Color, val dockEdge: Color, val scrim: Color, val sheet: Color,
               /** Acento de la cursiva de los títulos y del puntito de las etiquetas (como el verde de Semilleros UNAL). Sin definir = ink. */
               val acc: Color = Color.Unspecified)
/** El acento que se usa de verdad: el propio de la paleta o, en Nord, su ink (azul escarcha). */
val Pal.acento: Color get() = if (acc != Color.Unspecified) acc else ink

/** Lleva un color elegido en Apariencia a un tono que se lea como texto: más claro sobre negro, más hondo sobre crema. */
fun legible(c: Color, dark: Boolean): Color {
    var x = c
    repeat(12) {
        val l = x.luminance()
        x = when { dark && l < 0.30f -> androidx.compose.ui.graphics.lerp(x, Color.White, 0.12f); !dark && l > 0.15f -> androidx.compose.ui.graphics.lerp(x, Color.Black, 0.12f); else -> return x }
    }
    return x
}
/** Un color casi gris (lo que manda «Blanco y negro») no sirve de acento. */
fun esGris(c: Color): Boolean = maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue) < 0.08f

val Oscuro = Pal(Color(0xFF000000), Color(0xFF141416), Color(0xFF1C1C1F), Color(0x14FFFFFF), Color(0x14FFFFFF), Color(0xFFF5F5F7), Color(0xFF9A9AA1),
    Color(0xFF86868D), Color(0xFFF5F5F7), Color(0xFF000000), Color(0xFF34C759), Color(0xFFF2A33D), Color(0xFFFF6369), Color(0xFF4A4A50),
    Color(0xFF6E8FE6), Color(0xFFE8636C), Color(0xFFD9B04A), Color(0xFF4DB3AA), Color(0xF51A1A1D), Color(0x1AFFFFFF), Color(0x8C000000), Color(0xFF141416),
    Color(0xFFD8C8A2))
// Día: el crema cálido de Semilleros UNAL (#F3F1EA) con tarjetas un tono más claras y tinta verdinegra
val Claro = Pal(Color(0xFFF4F2EC), Color(0xFFFBFAF7), Color(0xFFEEECE5), Color(0xFFEBE8E0), Color(0xFFE4E1D8), Color(0xFF151714), Color(0xFF57574F),
    Color(0xFF63625A), Color(0xFF151714), Color(0xFFFFFFFF), Color(0xFF34C759), Color(0xFFF2A33D), Color(0xFFE5484D), Color(0xFFA9A59B),
    Color(0xFF3D63C9), Color(0xFFC8323C), Color(0xFFB8891F), Color(0xFF2C8C84), Color(0xF5F4F2EC), Color(0x14151714), Color(0x47151714), Color(0xFFF4F2EC),
    Color(0xFF85652F))

private fun geist(w: Int) = Font(R.font.geist, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
private fun mono(w: Int) = Font(R.font.geist_mono, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Geist = FontFamily(geist(400), geist(500), geist(600), geist(700))
val GeistMono = FontFamily(mono(400), mono(500), mono(600))
/** Instrument Serif (OFL), como en Plata y Rutas: títulos con carácter, en recta y cursiva. */
val Serif = FontFamily(Font(R.font.instrument_serif, FontWeight.Normal, androidx.compose.ui.text.font.FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, androidx.compose.ui.text.font.FontStyle.Italic))

fun ts(size: Int, w: Int = 400, c: Color, ls: Float = 0f, mono: Boolean = false, lh: Float = 0f, tnum: Boolean = true) = TextStyle(
    fontFamily = if (mono) GeistMono else Geist, fontWeight = FontWeight(w), fontSize = size.sp, color = c,
    letterSpacing = ls.sp, lineHeight = if (lh > 0) lh.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
    // Cifras tabulares por defecto: los números no bailan al cambiar; en Geist además el 1 y el 0 se ven más limpios
    fontFeatureSettings = if (tnum) "tnum" else null)

/** Título en serif; lo que va entre *asteriscos* sale en cursiva («Semestre *3*»). */
@Composable fun TS(text: String, size: Int, c: Color, modifier: Modifier = Modifier, max: Int = Int.MAX_VALUE, align: TextAlign? = null, lh: Float = 0f, md: Boolean = true, acento: Boolean = true) {
    // La parte en cursiva lleva el acento (como «Grupos *en acción*» en Semilleros UNAL); el resto, la tinta normal
    val ac = if (acento) paleta().acento else Color.Unspecified
    val a = remember(text, md, ac) { if (!md) androidx.compose.ui.text.AnnotatedString(text) else androidx.compose.ui.text.buildAnnotatedString {
        text.split('*').forEachIndexed { i, p -> if (i % 2 == 1) withStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = ac)) { append(p) } else append(p) }
    } }
    // Los títulos grandes van un poco más juntos (la serif se ve más fina); los chicos casi sin cambio
    val st = TextStyle(fontFamily = Serif, fontSize = size.sp, color = c, letterSpacing = ((if (size >= 28) -0.014f else -0.008f) * size).sp,
        lineHeight = if (lh > 0) lh.sp else (size * 1.15f).sp, textAlign = align ?: TextAlign.Unspecified)
    BasicText(a, modifier, st, maxLines = max, overflow = TextOverflow.Ellipsis)
}
/** «Semestre 3» → «Semestre *3*» para que el número salga en cursiva. */
fun cursivaFinal(t: String): String { val s = t.replace("*", "").trim(); val i = s.lastIndexOf(' '); return if (i < 0) s else s.substring(0, i + 1) + "*" + s.substring(i + 1) + "*" }

@Composable fun T(text: String, style: TextStyle, modifier: Modifier = Modifier, max: Int = Int.MAX_VALUE, align: TextAlign? = null) =
    BasicText(text, modifier, style.let { if (align != null) it.copy(textAlign = align) else it }, maxLines = max, overflow = TextOverflow.Ellipsis)

@Composable fun Eyebrow(text: String, c: Color, modifier: Modifier = Modifier) = T(text.uppercase(), ts(10, 500, c, 1.2f, mono = true), modifier, 1)

// Resortes con un poco de rebote, como en iOS
val resorte = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
val resortePop = spring<Float>(dampingRatio = 0.7f, stiffness = 700f)

private val SUELTA = Mov.presionar   // fase 21: un resorte por intención
private val SUELTA2 = spring<Float>(dampingRatio = 0.75f, stiffness = 500f)

// ---------- Iconos (trazos de 24×24) ----------
private val iconCache = HashMap<String, ImageVector>()
fun icono(d: String, w: Float = 1.8f): ImageVector = iconCache.getOrPut("$d|$w") {
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).addPath(
        pathData = PathParser().parsePathString(d).toNodes(), fill = null, stroke = SolidColor(Color.Black),
        strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
}
@Composable fun Ico(d: String, c: Color, size: Dp = 22.dp, w: Float = 1.8f) =
    Image(rememberVectorPainter(icono(d, w)), null, Modifier.size(size), colorFilter = ColorFilter.tint(c))

object P {
    const val malla = "M4 6h4v4H4zM10 14h4v4h-4zM16 6h4v4h-4zM8 8h8M12 10v4"
    const val calc = "M8 3h8a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3zM8 7h8M8 12h2M14 12h2M8 16h2M14 16h2"
    const val agrup = "M6 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM15 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM6 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2zM15 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z"
    const val libre = "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0zM12.6 12a.6.6 0 1 1-1.2 0a.6.6 0 1 1 1.2 0z"
    const val horario = "M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM4 10h16M9 3v4M15 3v4"
    const val info = "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM12 11v5M12 8h.01"
    const val buscar = "M18 11a7 7 0 1 1-14 0a7 7 0 1 1 14 0zM20 20l-3.5-3.5"
    const val gear = "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"
    const val chev = "M9 6l6 6-6 6"
    const val cerrar = "M6 6l12 12M18 6L6 18"
    const val check = "M5 12.5l4.5 4.5L19 7.5"
    const val tema = "M12 3a9 9 0 1 0 9 9 7 7 0 0 1-9-9z"
    const val estilo = "M12 2a10 10 0 0 0 0 20c1.1 0 2-.9 2-2 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1.1.9-2 2-2h2.4A5.6 5.6 0 0 0 22 9.8C22 5.5 17.5 2 12 2zM8 9.5h.01M12 7h.01M16 9.5h.01"
    const val carrera = "M22 10 12 5 2 10l10 5 10-5zM6 12v5c3 2 9 2 12 0v-5"
    const val respaldo = "M4 7v12a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1V7M2 4h20v3H2zM10 11h4"
    const val novedades = "M12 3l1.9 5.6L19.5 10l-5.6 1.9L12 17.5l-1.9-5.6L4.5 10l5.6-1.4z"
    const val comentarios = "M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"
    const val cafe = "M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 2v3M12 2v3"
    const val upd = "M12 4v11M7 10l5 5 5-5M5 20h14"
    const val presion = "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM19 12a7 7 0 0 1-7 7M5 12a7 7 0 0 1 7-7"
    const val recorrido = "M5 21V4M5 5h11l-2 4 2 4H5"
    const val ver = "M10 2h4a3 3 0 0 1 3 3v14a3 3 0 0 1-3 3h-4a3 3 0 0 1-3-3V5a3 3 0 0 1 3-3zM11 18h2"
}

/** Toque con respuesta: baja al presionar y vuelve con un pequeño rebote. */
@Composable fun Modifier.toque(key: Any = Unit, enabled: Boolean = true, escala: Float = 0.97f, onLong: (() -> Unit)? = null, alPresionar: ((Boolean) -> Unit)? = null, onTap: () -> Unit): Modifier {
    var down by remember { mutableStateOf(false) }
    // Avisa al presionar y al soltar en el mismo gesto (sin esperar a recomponer): la flecha se mueve con la tarjeta
    val aviso by rememberUpdatedState(alPresionar)
    // La escala se lee al dibujar (no al componer): presionar no recompone la tarjeta
    // Baja rápido con curva de salida fuerte y vuelve con un resorte casi sin rebote
    val s = animateFloatAsState(if (down) escala else 1f, if (down) tween(130, easing = SALIDA) else SUELTA, label = "toque")
    val hap = LocalHapticFeedback.current
    // Siempre la acción más reciente (si el mismo hueco pasa a mostrar otra materia, el toque va a la nueva)
    val tap by rememberUpdatedState(onTap)
    val lng by rememberUpdatedState(onLong)
    val scope = rememberCoroutineScope()
    val soltar = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val desde = remember { longArrayOf(0L) }
    val tieneLargo = onLong != null
    val largo: ((Offset) -> Unit)? = if (!tieneLargo) null else { _: Offset -> hap.performHapticFeedback(HapticFeedbackType.LongPress); lng?.invoke() }
    return this.semantics { if (enabled) { onClick { tap(); true }; if (tieneLargo) onLongClick { lng?.invoke(); true } } }
        .graphicsLayer { scaleX = s.value; scaleY = s.value }.pointerInput(key, enabled, tieneLargo) {
        if (!enabled) return@pointerInput
        detectTapGestures(
            // Un instante de espera: si empiezas a desplazarte, la tarjeta no alcanza a encogerse
            onPress = {
                soltar[0]?.cancel()
                val j = scope.launch { kotlinx.coroutines.delay(45); desde[0] = android.os.SystemClock.uptimeMillis(); down = true; aviso?.invoke(true) }
                val ok = tryAwaitRelease(); j.cancel()
                // Un toque fugaz también se nota: lo presionado se ve al menos 80 ms (como el Pulsar de Fyx)
                val visto = if (down) android.os.SystemClock.uptimeMillis() - desde[0] else 0L
                if (ok && visto < 80L) {
                    if (!down) { down = true; aviso?.invoke(true) }
                    soltar[0] = scope.launch { kotlinx.coroutines.delay(80L - visto); aviso?.invoke(false); down = false }
                } else { if (down) aviso?.invoke(false); down = false }
            },
            onLongPress = largo,
            onTap = { tap() })
    }
}

// =================================================================================================
// Pantalla de la Malla (va DEBAJO de la página, que solo deja ver sus ventanas)
// =================================================================================================
/** Cada pestaña nativa recuerda hasta dónde bajaste. */
val DESPLAZAMIENTOS = HashMap<String, ScrollState>()

/** Qué pestaña dibuja la app (las demás siguen siendo de la página, por ahora). */
val NATIVAS = setOf("malla", "calc", "agrupaciones", "horario", "libre", "info")

@Composable
fun Pantalla(a: Acciones) {
    val m = Est.malla ?: return
    val tab = if (Est.tab in NATIVAS) Est.tab else "malla"
    // Al terminar la entrada, la app se asienta (de un poco más grande a su tamaño), como al abrir una app en iOS
    val asentar by animateFloatAsState(if (Est.entradaFin || Est.reducido) 1f else 1.04f, spring(dampingRatio = 1f, stiffness = 300f), label = "asentar")
    // Cambio de pestaña con fundido de paso: la anterior se va rápido y la nueva entra con un leve ascenso (sin doble imagen)
    // Fondo del tema detrás del cambio de pestaña: sin destello de otro color (p. ej. con Nord)
    val fondo = paleta().bg
    Box(Modifier.fillMaxSize().background(fondo).veloTema(fondo)) {
    androidx.compose.animation.AnimatedContent(tab, Modifier.fillMaxSize().graphicsLayer { scaleX = asentar; scaleY = asentar }, transitionSpec = {
        // La pantalla nueva entra desde el lado hacia el que va la píldora (de Plata): barra y pantalla se mueven como una sola cosa
        val dir = if (TABS.indexOfFirst { it.first == targetState } >= TABS.indexOfFirst { it.first == initialState }) 1 else -1
        (fadeIn(tween(220, delayMillis = 70)) + androidx.compose.animation.slideInHorizontally(tween(260, delayMillis = 70, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { dir * it / 12 })
            .togetherWith(fadeOut(tween(90)))
    }, label = "pantalla") { t ->
        when (t) {
            "calc" -> PantallaPromedio(m, a)
            "agrupaciones" -> PantallaPrograma(m, a)
            "horario" -> PantallaHorario(m, a)
            "libre" -> PantallaLibre(m, a)
            "info" -> PantallaInfo(m, a)
            else -> PantallaMalla(m, a)
        }
    }
    }
}

/** Marco común: cabecera grande (fecha, título, carrera) que se encoge al bajar y barra compacta arriba. */
@Composable
fun Marco(m: Malla, a: Acciones, titulo: String, scroll: ScrollState = remember(titulo) { DESPLAZAMIENTOS.getOrPut(titulo) { ScrollState(0) } }, escalonar: Boolean = true, content: @Composable (ScrollState) -> Unit) {
    val pal = paleta()
    val density = LocalDensity.current
    val yf = { scroll.value / density.density }
    val compactaOn by remember(density) { derivedStateOf { (scroll.value / density.density - 56f) / 30f > 0.5f } }
    // Rebote de iOS al llegar arriba o abajo (en lugar del estirón de Android) y grano de papel tenue en el fondo
    val rebote = rememberRebote()
    Box(Modifier.fillMaxSize().background(pal.bg).grano(Est.dark).nestedScroll(rebote).onSizeChanged { rebote.alto = it.height.toFloat() }) {
        androidx.compose.runtime.CompositionLocalProvider(LocalRebote provides rebote) {
        // La retícula va dentro del contenido que se desplaza: sube sola con él, sin redibujar el fondo en cada cuadro
        Column(Modifier.fillMaxSize().graphicsLayer { translationY = rebote.desplazamiento }.verticalScroll(scroll).reticula(pal)) {
            Spacer(Modifier.height(Est.top + 12.dp))
            Column(Modifier.padding(horizontal = 18.dp).aparece(titulo, 0)) {
                Eyebrow(fecha(), pal.faint, Modifier.graphicsLayer {
                    // Sin capa aparte al desvanecerse: el puntito vive fuera del texto y una capa lo recortaría en cuanto bajas
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                    alpha = (1f - yf() / 40f).coerceIn(0f, 1f) }.puntoColgado(pal.acento))
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Con letra grande, el título se corta antes de empujar el engranaje fuera de la pantalla
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        TS(titulo, 42, pal.text, Modifier.weight(1f, fill = false).revela(titulo).graphicsLayer { val sc = (1f - 0.38f * (yf() / 64f).coerceIn(0f, 1f)) * rebote.crece(this.density); scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }, max = 1)
                        Spacer(Modifier.width(9.dp))
                        Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 8.dp, vertical = 5.dp)) { T("NO OFICIAL", ts(9, 500, pal.dim, 1.2f, true), max = 1) }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.then(if (titulo == "Mallas") Modifier.guia("ajustes") else Modifier)) { Redondo(P.gear, pal, 46.dp, "Ajustes") { Est.drawer = true } }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.clip(CircleShape).background(pal.chip).toque { a.js("openProgramas()") }.padding(start = 12.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(pal.text))
                    Spacer(Modifier.width(8.dp))
                    T(m.prog, ts(13, 500, pal.text, -0.1f), max = 1)
                    Spacer(Modifier.width(6.dp))
                    T("▾", ts(11, 500, pal.dim))
                }
                if (m.dt.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.clip(CircleShape).background(pal.chip).padding(4.dp)) {
                        m.dt.forEach { d ->
                            val on = d.on
                            Box(Modifier.weight(1f).clip(CircleShape).background(if (on) pal.surface else Color.Transparent).toque { a.js("mallasNativo.dt(${d.i})") }
                                .padding(vertical = 12.dp, horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                T(d.t, ts(12, if (on) 600 else 500, if (on) pal.text else pal.dim), max = 1)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            if (escalonar) Column(Modifier.fillMaxWidth().aparece(titulo, 1)) { content(scroll) } else content(scroll)
            Spacer(Modifier.height(Est.bottom + 150.dp))
        }
        }
        // Barra superior compacta (aparece al bajar)
        // Lo que pasa por debajo se desvanece en un degradado (sin línea dura)
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = ((yf() - 56f) / 30f).coerceIn(0f, 1f) }) {
            Box(Modifier.fillMaxWidth().height(Est.top + 50.dp).background(pal.bg.copy(alpha = 0.96f)).padding(top = Est.top)) {
                T(titulo, ts(17, 600, pal.text, -0.4f), Modifier.align(Alignment.Center))
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { if (compactaOn) Redondo(P.gear, pal, 46.dp, "Ajustes") { Est.drawer = true } }
            }
            Box(Modifier.fillMaxWidth().desvanece(pal.bg.copy(alpha = 0.96f), 18.dp))
        }
        if (!compactaOn) Column(Modifier.fillMaxWidth().graphicsLayer { alpha = (yf() / 12f).coerceIn(0f, 1f) }) {
            Box(Modifier.fillMaxWidth().height(Est.top).background(pal.bg))
            Box(Modifier.fillMaxWidth().desvanece(pal.bg, 14.dp))
        }
    }
}

@Composable
fun PantallaMalla(m: Malla, a: Acciones) {
    val pal = paleta()
    // La malla de fondo no se oscurece: la vista de conexiones va en la tarjeta que sube desde abajo
    val sinFoco = remember(m) { relaciones(m, null) }
    // Modo A (como antes): la presión larga resalta requisitos y lo que abre en la propia malla, que se atenúa
    val focoA = Est.focoA
    val relA = remember(m, focoA) { if (focoA != null && m.mats.containsKey(focoA)) relaciones(m, focoA) else sinFoco }
    Marco(m, a, "Mallas", escalonar = false) { scroll ->
        // Una frase en serif arriba, como «Hoy puedes gastar» en Plata
        val pctTxt = String.format(java.util.Locale("es", "CO"), "%.1f %%", m.pct.toDouble())
        val rb = LocalRebote.current
        // Al tirar desde arriba, la frase crece unos puntos con el título (anclada arriba a la izquierda)
        val fm = Modifier.guia("frase").graphicsLayer { val c = rb.crece(this.density); scaleX = c; scaleY = c; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) }.aparece("Mallas", 1).padding(start = 20.dp, end = 20.dp, bottom = 16.dp).revela("Mallas", 1)
        if (m.pct <= 0f) TS("Tu carrera *empieza* aquí", 30, pal.text, fm)
        else FraseRueda("Llevas ", pctTxt, " de tu carrera", 30, pal.text, fm, acc = pal.acento)   // el porcentaje rueda al aprobar
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            m.kpis.chunked(2).forEachIndexed { i, fila ->
                Row(Modifier.then(if (i == 0) Modifier.guia("kpis") else Modifier).aparece("Mallas", 2 + i), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    fila.forEach { k -> KpiCard(k, pal, Modifier.weight(1f)) }
                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Box(Modifier.aparece("Mallas", 4)) { Avance(m, pal, a) }
        }
        Spacer(Modifier.height(14.dp))
        if (m.hint.isNotBlank() && Est.pista) T("Toca = aprobada · mantén presionado = conexiones · ⋮ = más opciones".uppercase(), ts(10, 500, pal.faint, 0.8f, true, 16f), Modifier.aparece("Mallas", 5).fillMaxWidth().padding(horizontal = 24.dp), align = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.aparece("Mallas", 5)) { Cuadricula(m, pal, relA, a, scroll, irA = Est.foco ?: focoA) }
    }
}

@Composable fun Redondo(d: String, pal: Pal, size: Dp, desc: String, onTap: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(pal.chip).semantics { contentDescription = desc; role = Role.Button }.toque(onTap = onTap),
        contentAlignment = Alignment.Center) { Ico(d, pal.text, size * 0.48f) }
}

@Composable fun KpiCard(k: Kpi, pal: Pal, modifier: Modifier) {
    Column(modifier.clip(FORMA_PANEL).background(pal.surface).filo(FORMA_PANEL, pal)
        .padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(k.l, pal.faint)
        Rueda(k.v, ts(34, 540, pal.text, -1.7f, tnum = true))   // un poco menos de peso, como las cifras de Semilleros
        if (k.s.isNotBlank()) T(k.s.replace("Calculadora", "Promedio"), ts(12, 400, pal.dim, lh = 16f), max = 2)
    }
}

@Composable fun Avance(m: Malla, pal: Pal, a: Acciones) {
    Column(Modifier.fillMaxWidth().clip(FORMA_PANEL).background(pal.surface)
        .filo(FORMA_PANEL, pal).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T(m.total.uppercase(), ts(11, 500, pal.dim, 0.9f, true))
        T(m.perc.uppercase(), ts(11, 500, pal.text, 0.9f, true))
        val p by animateFloatAsState((m.pct / 100f).coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = 120f), label = "avance")
        // Un halo suave en la punta de la barra (de Shiori): el avance «brilla» sin neón
        Box(Modifier.fillMaxWidth().height(8.dp).haloPunta(pal.ink) { p }) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(pal.surface2)) {
                Box(Modifier.fillMaxWidth(p.coerceAtLeast(0.015f)).fillMaxHeight().clip(CircleShape).background(pal.ink))
            }
        }
        // Leyenda con puntos de estado
        val ley = listOf("Bloqueada" to pal.off, "Parcial" to pal.late, "Disponible" to pal.live, "Reprobada" to pal.alert, "Aprobada" to pal.ink)
        val leyenda: List<@Composable () -> Unit> = ley.map { (t, c) -> @Composable { Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(7.dp)); T(t.uppercase(), ts(10, 500, pal.dim, 0.8f, true)) } } }
        FlujoFilas(leyenda)
        val botones: List<@Composable () -> Unit> = m.acc.map { ac -> @Composable { Box(Modifier.clip(CircleShape).background(if (ac.on) pal.ink else pal.chip).toque(ac.id) { a.js("mallasNativo.accion('${ac.id}')") }
            .padding(horizontal = 14.dp, vertical = 13.dp)) { T(ac.t, ts(12, 500, if (ac.on) pal.inkOn else pal.text), max = 1) } } }
        FlujoFilas(botones)
    }
}

/** Filas que se parten solas (como un flex-wrap sencillo). */
@Composable fun FlujoFilas(items: List<@Composable () -> Unit>) {
    androidx.compose.ui.layout.Layout(content = { items.forEach { it() } }) { ms, c ->
        val gap = 8.dp.roundToPx(); val ps = ms.map { it.measure(c.copy(minWidth = 0)) }
        var x = 0; var yy = 0; var rowH = 0; val pos = ArrayList<IntOffset>()
        ps.forEach { p -> if (x > 0 && x + p.width > c.maxWidth) { x = 0; yy += rowH + gap; rowH = 0 }; pos += IntOffset(x, yy); x += p.width + gap; rowH = max(rowH, p.height) }
        layout(c.maxWidth, yy + rowH) { ps.forEachIndexed { i, p -> p.place(pos[i]) } }
    }
}

/** De [a] a [b] pasando por la vertical [xm] (el hueco entre dos columnas), con codos redondeados de radio [rMax] como mucho. */
fun codo(a: Offset, b: Offset, xm: Float, rMax: Float): Path {
    val dy = b.y - a.y
    if (abs(dy) < 1f) return Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y) }
    val r = minOf(rMax, abs(dy) / 2f, abs(xm - a.x), abs(b.x - xm))
    val sy = if (dy > 0f) 1f else -1f
    val sa = if (xm >= a.x) 1f else -1f; val sb = if (b.x >= xm) 1f else -1f
    return Path().apply {
        moveTo(a.x, a.y); lineTo(xm - sa * r, a.y); cubicTo(xm, a.y, xm, a.y, xm, a.y + sy * r)
        lineTo(xm, b.y - sy * r); cubicTo(xm, b.y, xm, b.y, xm + sb * r, b.y); lineTo(b.x, b.y)
    }
}

/** Una línea de requisito ya armada (trazo, color, si es válida por otra vía y sus dos extremos). */
class Linea(val path: Path, val col: Color, val dash: Boolean, val a: Offset, val b: Offset)

// ---------- Relaciones para el foco ----------
@androidx.compose.runtime.Immutable data class Rel(val foco: String?, val req: Set<String>, val reqVal: Set<String>, val abre: Set<String>)
fun relaciones(m: Malla, id: String?): Rel {
    if (id == null) return Rel(null, emptySet(), emptySet(), emptySet())
    val me = m.mats[id] ?: return Rel(id, emptySet(), emptySet(), emptySet())
    val req = me.rq.filter { m.mats.containsKey(it) }.toSet()
    val abre = m.mats.values.filter { id in it.rq }.map { it.id }.toSet()
    return Rel(id, req, me.rv.toSet(), abre)
}

@Composable
fun Cuadricula(m: Malla, pal: Pal, rel: Rel, a: Acciones, vs: ScrollState, irA: String? = null) {
    val hs = rememberScrollState()
    val coords = remember { HashMap<String, LayoutCoordinates>() }
    val cajas = remember { HashMap<String, Rect>() }
    var raiz by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val vista = LocalView.current
    fun medir(id: String, c: LayoutCoordinates): Boolean {
        val r = raiz ?: return false
        if (!c.isAttached) { coords.remove(id); return cajas.remove(id) != null }
        if (!r.isAttached) return false
        val b = r.localBoundingBoxOf(c)
        if (cajas[id] == b) return false
        cajas[id] = b; return true
    }
    val enFoco = rel.foco != null
    val lineasAlpha = animateFloatAsState(if (enFoco || m.links) 1f else 0f, tween(260), label = "lineas")
    val hayLineas by remember { derivedStateOf { lineasAlpha.value > 0f } }
    var tamRaiz by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val scope = rememberCoroutineScope()
    // Modo A (en la malla): las líneas de la materia enfocada se trazan sobre la propia cuadrícula, semestre por semestre
    val colDe = remember(m) { HashMap<String, Int>().apply { m.sems.forEachIndexed { i, s -> s.items.forEach { (it as? MatItem)?.m?.let { x -> put(x.id, i) } } } } }
    val avanceA = remember { Animatable(1f) }
    LaunchedEffect(rel.foco) {
        if (rel.foco == null) return@LaunchedEffect
        if (Est.reducido) avanceA.snapTo(1f) else { avanceA.snapTo(0f); avanceA.animateTo(1f, tween(TRAZO_MS.toInt(), easing = androidx.compose.animation.core.LinearEasing)) }
    }
    val guiaId = if (Est.recorrido >= 0) materiaGuia(m) else null
    // El recorrido no debe apuntar a un rectángulo viejo: al dejar de señalar (o al salir de la Malla) se olvida
    androidx.compose.runtime.DisposableEffect(guiaId) { onDispose { Guia.r.remove("materia") } }
    // Y si la materia de ejemplo queda fuera de la vista de lado (quien repite el recorrido con avance), se trae
    LaunchedEffect(guiaId) {
        val g = guiaId ?: return@LaunchedEffect
        var b: Rect? = null
        for (k in 0 until 20) { b = cajas[g]; if (b != null && hs.viewportSize > 0) break; kotlinx.coroutines.delay(50) }
        val bb = b ?: return@LaunchedEffect
        val pad = 14f * vista.resources.displayMetrics.density
        if (bb.left < hs.value || bb.right > hs.value + hs.viewportSize)
            hs.animateScrollTo((bb.left - pad).roundToInt().coerceIn(0, hs.maxValue), spring(dampingRatio = 0.92f, stiffness = 240f))
    }
    // Modo A: espacio extra a los lados para que la materia enfocada quede al centro aunque esté en la primera o la última columna
    val lado0 = remember { Animatable(0f) }
    val lado1 = remember { Animatable(0f) }
    // Al enfocar, la columna de la materia se trae al centro
    LaunchedEffect(irA) {
        val f = irA
        if (f == null || Est.focoA != f) {
            launch { lado0.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 200f)) }
            launch { lado1.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 200f)) }
        }
        if (f == null) return@LaunchedEffect
        // Si vienes de otra pestaña (la búsqueda, «Ver requisitos»), la malla recién se está midiendo: se espera un momento
        var b0 = cajas[f]; var n = 0
        while ((b0 == null || hs.viewportSize == 0) && n++ < 15) { kotlinx.coroutines.delay(40); b0 = cajas[f] }
        val b = b0 ?: return@LaunchedEffect
        if (Est.focoA == f && hs.viewportSize > 0) {
            val vp = hs.viewportSize.toFloat(); val ancho = tamRaiz.width.toFloat()
            val izq = max(0f, vp / 2f - b.center.x); val der = max(0f, b.center.x + vp / 2f - ancho)
            // A la derecha crece de una (fuera de la vista, no mueve nada); a la izquierda se desliza
            if (der >= lado1.value) lado1.snapTo(der) else launch { lado1.animateTo(der, spring(dampingRatio = 0.9f, stiffness = 200f)) }
            launch { lado0.animateTo(izq, spring(dampingRatio = 0.9f, stiffness = 200f)) }
            if (der > 0f) androidx.compose.runtime.withFrameNanos { }
            launch { hs.animateScrollTo(if (izq > 0f) 0 else (b.center.x - vp / 2f).roundToInt().coerceIn(0, hs.maxValue), spring(dampingRatio = 0.9f, stiffness = 200f)) }
        } else launch { hs.animateScrollTo((b.center.x - hs.viewportSize / 2f).roundToInt().coerceIn(0, hs.maxValue), spring(dampingRatio = 0.9f, stiffness = 200f)) }
        // En vertical, la tarjeta queda arriba de la hoja de foco (que tapa la mitad de abajo)
        val c = coords[f]
        if (c != null && c.isAttached) {
            val w = c.boundsInWindow(); val alto = vista.height.toFloat()
            // En el modo A solo la barra «Listo» tapa abajo: basta con que la tarjeta quede a la vista
            val arriba = alto * 0.14f; val abajo = alto * (if (Est.focoA == f) 0.7f else 0.36f)
            val d = when { w.top < arriba -> w.top - arriba; w.bottom > abajo -> min(w.bottom - abajo, w.top - arriba); else -> 0f }
            if (d != 0f) vs.animateScrollBy(d, spring(dampingRatio = 0.9f, stiffness = 200f))
        }
    }
    // La capa hace que desplazar de lado solo mueva la imagen ya dibujada (las líneas no se rehacen)
    // En el modo A, tocar un espacio vacío de la malla la devuelve a la normalidad
    Row(Modifier.pointerInput(enFoco) { if (enFoco) detectTapGestures { Est.focoA = null } }.horizontalScroll(hs)
        .layout { me, c ->
            // Los márgenes del modo A se leen solo al acomodar (no recomponen la malla en cada cuadro)
            val l = lado0.value.roundToInt(); val r = lado1.value.roundToInt()
            val p = me.measure(c)
            layout(p.width + l + r, p.height) { p.place(l, 0) }
        }
        .graphicsLayer { }.onPlaced { r ->
            // Se vuelve a medir todo solo si la cuadrícula cambió de tamaño o es otra (cada tarjeta se mide sola)
            if (raiz !== r || r.size != tamRaiz) {
                raiz = r; tamRaiz = r.size
                var cambio = false
                coords.entries.toList().forEach { (id, c) -> if (medir(id, c)) cambio = true }
                if (cambio) tick++
            }
        }
        .drawWithCache {
            tick
            // Los trazos se arman una vez por cambio (no en cada cuadro de la animación)
            val lineas = ArrayList<Linea>()
            val trazos = ArrayList<Trazo>()
            if (hayLineas) {
                fun caja(id: String): Rect? = if (id in m.mats) cajas[id] else null
                val fc = colDe[rel.foco] ?: 0
                m.mats.values.forEach { t ->
                    t.rq.forEach { rid ->
                        val esIn = enFoco && t.id == rel.foco && rid in rel.req
                        val esOut = enFoco && rid == rel.foco
                        if (enFoco && !esIn && !esOut) return@forEach
                        val s = caja(rid) ?: return@forEach; val d = caja(t.id) ?: return@forEach
                        val x1 = s.right; val y1 = s.center.y; val x2 = d.left; val y2 = d.center.y
                        val dx = max(50f, abs(x2 - x1) * 0.45f)
                        if (enFoco) {
                            // Siempre desde la materia: hacia atrás a su requisito, hacia adelante a lo que abre (como la tarjeta flotante).
                            // Entre columnas vecinas el hueco es de 12 dp: la línea baja por el medio del hueco con codos redondeados
                            // (como un mapa de metro) en vez de una curva que se esconde detrás de las tarjetas.
                            val vecina = x2 > x1 && abs((colDe[if (esIn) rid else t.id] ?: fc) - fc) == 1
                            val path = when {
                                vecina && esIn -> codo(Offset(x2, y2), Offset(x1, y1), (x1 + x2) / 2f, 6.dp.toPx())
                                vecina -> codo(Offset(x1, y1), Offset(x2, y2), (x1 + x2) / 2f, 6.dp.toPx())
                                esIn -> Path().apply { moveTo(x2, y2); cubicTo(x2 - dx, y2, x1 + dx, y1, x1, y1) }
                                else -> Path().apply { moveTo(x1, y1); cubicTo(x1 + dx, y1, x2 - dx, y2, x2, y2) }
                            }
                            val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                            val otra = if (esIn) rid else t.id
                            val ret = min(((abs((colDe[otra] ?: fc) - fc)).coerceAtLeast(1) - 1) * 55f, 200f)
                            trazos += Trazo(path, pm, pm.length, if (esIn) pal.late else pal.text, rid in t.rv,
                                if (esIn) Offset(x2, y2) else Offset(x1, y1), if (esIn) Offset(x1, y1) else Offset(x2, y2), ret)
                        } else {
                            val path = Path().apply { moveTo(x1, y1); cubicTo(x1 + dx, y1, x2 - dx, y2, x2, y2) }
                            lineas += Linea(path, pal.dim.copy(alpha = 0.35f), rid in t.rv, Offset(x1, y1), Offset(x2, y2))
                        }
                    }
                }
            }
            val ancho = if (enFoco) 2.4.dp.toPx() else 1.4.dp.toPx()
            val lleno = Stroke(width = ancho, cap = StrokeCap.Round)
            val punteado = Stroke(width = ancho, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f)))
            val r1 = 3.5.dp.toPx(); val r2 = 4.dp.toPx()
            onDrawBehind {
                val la = lineasAlpha.value
                if (la <= 0f) return@onDrawBehind
                lineas.forEach { l ->
                    val c = l.col.copy(alpha = l.col.alpha * la)
                    drawPath(l.path, c, style = if (l.dash) punteado else lleno)
                    drawCircle(c, r1, l.a); drawCircle(c, r2, l.b)
                }
                if (trazos.isNotEmpty()) {
                    val ms = avanceA.value * TRAZO_MS
                    trazos.forEach { z ->
                        val p = tramo(ms, z.retraso, 380f)
                        if (p <= 0f) return@forEach
                        val c = z.col.copy(alpha = z.col.alpha * la)
                        val st = if (z.dash) punteado else lleno
                        if (p >= 0.999f) drawPath(z.path, c, style = st)
                        else { z.parcial.reset(); z.pm.getSegment(0f, z.len * p, z.parcial, true); drawPath(z.parcial, c, style = st) }
                        drawCircle(c, r1, z.desde)
                        val llega = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
                        if (llega > 0f) drawCircle(c, r2 * llega, z.hasta)
                    }
                }
            }
        }
        .padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        m.sems.forEach { s ->
            Column(Modifier.width(176.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TS(cursivaFinal(s.t), 25, pal.text, Modifier.weight(1f), max = 1)
                    if (s.cr.isNotBlank()) Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 7.dp, vertical = 5.dp)) { T(s.cr.uppercase(), ts(10, 500, pal.faint, 1f, true)) }
                }
                s.items.forEach { it ->
                    when (it) {
                        is Cat -> Eyebrow(it.n, pal.faint, Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp))
                        is MatItem -> key(it.m.id) {
                            val mt = it.m
                            androidx.compose.runtime.DisposableEffect(mt.id) { onDispose { coords.remove(mt.id); if (cajas.remove(mt.id) != null) tick++ } }
                            val estado = when { !enFoco -> 0; mt.id == rel.foco -> 1; mt.id in rel.req -> 2; mt.id in rel.abre -> 3; else -> -1 }
                            Tarjeta(mt, pal, estado, Modifier.onPlaced { c -> coords[mt.id] = c; if (medir(mt.id, c)) tick++ }.then(if (mt.id == guiaId) Modifier.guia("materia") else Modifier),
                                onTap = {
                                    // Modo A: tocar un requisito o lo que abre pasa a esa materia; tocar la misma u otra apagada sale
                                    if (enFoco) { if (mt.id != rel.foco && (mt.id in rel.req || mt.id in rel.abre)) { Tacto.tic(); Est.focoA = mt.id } else Est.focoA = null }
                                    else {
                                        // Una disponible se ve aprobada al instante; la página confirma enseguida. Se mira el estado que ves
                                        // (con lo adelantado), así dos toques rápidos aprueban y desmarcan sin rebotes ni dos vibraciones de aprobar
                                        val id = mt.id; val st = Est.opt[id] ?: mt.st
                                        fun adelantar(v: String) { Est.opt[id] = v; PRINCIPAL.postDelayed({ if (Est.opt[id] == v) Est.opt.remove(id) }, 1500) }
                                        if (st == "ready" && !mt.calc) { adelantar("ok")
                                            // Háptica ligera al aprobar (la de la vista respeta si la apagaste en el teléfono)
                                            Tacto.confirmar(); Frecuencia.pulso(vista, 500) }
                                        else if (st == "ok") { if (mt.st == "ready") adelantar("ready")
                                            Tacto.tic(); Frecuencia.pulso(vista, 400) }
                                        a.js("mallasNativo.tocar(${JSONObject.quote(mt.id)})")
                                    }
                                },
                                onLong = { Est.enfocar(mt.id); if (Est.pista) { Est.pista = false; a.pistaVista() } },
                                onMenu = { Est.focoA = null; a.js("mallasNativo.menu(${JSONObject.quote(mt.id)})") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Tarjeta(m0: Mat, pal: Pal, foco: Int, modifier: Modifier, onTap: () -> Unit, onLong: () -> Unit, onMenu: () -> Unit) {
    val m = Est.opt[m0.id]?.let { m0.copy(st = it) } ?: m0
    val k = when (m.k) { "Fundamentación" -> pal.F; "Disciplinar" -> pal.D; "Libre" -> pal.L; "Nivelación" -> pal.N; else -> pal.faint }
    val ok = m.st == "ok"
    // Fondo sin aprobar; el color de aprobada va encima como tinta que crece desde el dedo
    val fondo by animateColorAsState(if (m.st == "failed") pal.alert.copy(alpha = 0.12f) else pal.surface, tween(220), label = "fondo")
    val tinta = remember { Animatable(if (ok) 1f else 0f) }
    val dedo = remember { UltimoToque() }
    var origen by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(ok) {
        val meta = if (ok) 1f else 0f
        if (tinta.targetValue == meta && tinta.value == meta) return@LaunchedEffect
        // Sin animaciones, o un cambio que no viene de un toque mientras la página se arma: directo
        val reciente = dedo.p.isSpecified && android.os.SystemClock.uptimeMillis() - dedo.t < 2500
        if (Est.reducido || (!reciente && (!Est.listo || Est.recargando || android.os.SystemClock.uptimeMillis() < Est.quietoHasta))) { tinta.snapTo(meta); return@LaunchedEffect }
        origen = if (reciente) dedo.p else Offset.Unspecified
        // Se llena en 320 ms desde el toque; al desmarcar se retira hacia el mismo punto, más rápido
        if (ok) tinta.animateTo(1f, tween(320, easing = SALIDA)) else tinta.animateTo(0f, tween(200, easing = androidx.compose.animation.core.FastOutLinearInEasing))
    }
    // Solo cambian dos veces por animación (al empezar y al terminar): la tinta en sí se lee al dibujar, no recompone
    val lleno by remember { derivedStateOf { tinta.value >= 0.999f } }
    val animando by remember { derivedStateOf { tinta.value > 0.001f && tinta.value < 0.999f } }
    val borde = when { foco == 2 -> pal.late; foco == 3 -> pal.text; foco == 1 -> pal.text.copy(alpha = 0.6f); ok -> Color.Transparent
        m.st == "failed" -> pal.alert.copy(alpha = 0.6f); m.st == "ready" -> pal.text.copy(alpha = 0.24f); Est.dark -> Color.Transparent; else -> pal.border }
    val atenuada = foco == -1
    val alfa by animateFloatAsState(when { atenuada -> 0.18f; foco > 0 -> 1f; m.st == "locked" -> 0.65f; m.st == "partial" -> 0.85f; else -> 1f }, tween(300), label = "alfa")
    val esc by animateFloatAsState(if (foco == 1) 1.03f else 1f, resortePop, label = "foco")
    val forma = FORMA_TARJETA
    val corte = remember { Path() }
    Box(modifier.fillMaxWidth().graphicsLayer { alpha = alfa; scaleX = esc; scaleY = esc }
        .semantics { contentDescription = "${m.n}, ${m.c} créditos, " + when (m.st) { "ok" -> "aprobada"; "failed" -> "reprobada"; "ready" -> "disponible"; "partial" -> "parcial"; else -> "bloqueada" } }
        .pointerInput(Unit) {
            // Solo mira dónde cae el dedo (no consume nada): de ahí sale la tinta al aprobar
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                dedo.p = d.position; dedo.t = android.os.SystemClock.uptimeMillis()
            }
        }
        .toque(m.id to foco, onLong = onLong, onTap = onTap)
        .clip(forma).drawBehind {
            drawRect(fondo)
            if (tinta.value >= 0.999f) drawRect(pal.ink)
        }.then(if (borde == Color.Transparent && Est.dark && !lleno) Modifier.filo(forma, pal) else Modifier.border(if (foco > 0) 1.5.dp else 1.dp, borde, forma))) {
        CuerpoTarjeta(m, k, pal, lleno)
        // Mientras la tinta crece, encima va la tarjeta ya aprobada recortada al círculo: cada letra se lee sobre su propio fondo
        if (animando) Box(Modifier.matchParentSize().clearAndSetSemantics { }.drawWithContent {
            val t = tinta.value
            val o = if (origen.isSpecified) origen else center
            val r = maxOf(o.getDistance(), (o - Offset(size.width, 0f)).getDistance(), (o - Offset(0f, size.height)).getDistance(), (o - Offset(size.width, size.height)).getDistance())
            corte.reset(); corte.addOval(androidx.compose.ui.geometry.Rect(o, r * t))
            clipPath(corte) { drawRect(pal.ink); this@drawWithContent.drawContent() }
        }) {
            CuerpoTarjeta(m, k, pal, true)
            Box(Modifier.align(Alignment.TopEnd).size(44.dp), contentAlignment = Alignment.Center) { Puntos(pal.inkOn.copy(alpha = 0.6f)) }
        }
        if (foco == 2 || foco == 3) Box(Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-1).dp).clip(CircleShape).background(if (foco == 2) pal.late else pal.text)
            .padding(horizontal = 8.dp, vertical = 2.dp)) { T(if (foco == 2) "REQUISITO" else "ABRE", ts(9, 600, if (foco == 2) Color(0xFF1A1206) else pal.bg, 1f, true)) }
        Box(Modifier.align(Alignment.TopEnd).size(44.dp).clip(CircleShape).semantics { contentDescription = "Más opciones de ${m.n}"; role = Role.Button }
            .toque(onTap = onMenu), contentAlignment = Alignment.Center) {
            Puntos(if (lleno) pal.inkOn.copy(alpha = 0.6f) else pal.faint)
        }
    }
}

/** Lo de adentro de una tarjeta, en colores de aprobada ([okC]) o de su estado. */
@Composable
private fun CuerpoTarjeta(m: Mat, k: Color, pal: Pal, okC: Boolean) {
    val texto = if (okC) pal.inkOn else pal.text
    val punto = when { okC -> pal.inkOn; else -> when (m.st) { "ok", "ready" -> pal.live; "partial" -> pal.late; "failed" -> pal.alert; else -> pal.off } }
    Column(Modifier.padding(start = 12.dp, end = 38.dp, top = 12.dp, bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Marca(m.k, k, Modifier.padding(top = 4.dp))
            Spacer(Modifier.width(7.dp))
            T(m.n, ts(14, 600, texto, -0.2f, lh = 18f), max = 4)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(punto))
            Spacer(Modifier.width(6.dp))
            T("${m.c} CRÉDITOS" + if (m.st == "failed") " · REPROBADA" else "", ts(10, 500, if (okC) texto.copy(alpha = 0.72f) else if (m.st == "failed") pal.alert else pal.dim, 1.0f, true), max = 1)
        }
        if (m.lib.isNotBlank()) Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (okC) texto.copy(alpha = 0.14f) else pal.chip).padding(horizontal = 8.dp, vertical = 5.dp)) {
            T(m.lib, ts(11, 500, if (okC) texto else pal.dim), max = 2)
        }
    }
}

@Composable private fun Puntos(c: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { Box(Modifier.size(3.dp).clip(CircleShape).background(c)) } }
}

val FORMA_TARJETA = RoundedCornerShape(18.dp)
val FORMA_HOJA = RoundedCornerShape(30.dp)
val FORMA_GRUPO = RoundedCornerShape(20.dp)
/** Paneles de 22 dp: con 16 dp de margen, lo de adentro (chips de 13 dp de alto medio) queda concéntrico. */
val FORMA_PANEL = RoundedCornerShape(22.dp)
/** Dónde y cuándo cayó el último dedo en una tarjeta (no es estado: no recompone). */
class UltimoToque { var p = Offset.Unspecified; var t = 0L }
/** Un solo manejador del hilo principal para los pequeños retrasos (no uno nuevo en cada toque). */
val PRINCIPAL by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }

@Composable fun Marca(k: String, c: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(9.dp)) {
        val s = size.minDimension
        when (k) {
            "Disciplinar" -> drawRoundRect(c, Offset(s * 0.3f, -s * 0.1f), androidx.compose.ui.geometry.Size(s * 0.42f, s * 1.2f), androidx.compose.ui.geometry.CornerRadius(1.5f))
            "Libre" -> drawPath(Path().apply { moveTo(s / 2, 0f); lineTo(s, s / 2); lineTo(s / 2, s); lineTo(0f, s / 2); close() }, c)
            "Nivelación" -> drawCircle(c, s / 2 - 1.5f, style = Stroke(2.2f))
            else -> drawRoundRect(c, cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f))
        }
    }
}

fun fecha(): String {
    val c = Calendar.getInstance()
    val d = arrayOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")[c.get(Calendar.DAY_OF_WEEK) - 1]
    val mes = arrayOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")[c.get(Calendar.MONTH)]
    return "$d ${c.get(Calendar.DAY_OF_MONTH)} $mes"
}

// =================================================================================================
// Capa de arriba (va ENCIMA de la página): barra de pestañas, lupa, mini barra, hojas, Ajustes y avisos
// =================================================================================================
val TABS = listOf("malla" to "Malla", "calc" to "Promedio", "agrupaciones" to "Programa", "libre" to "Libre", "horario" to "Horario", "info" to "Info")
val TAB_ICON = mapOf("malla" to P.malla, "calc" to P.calc, "agrupaciones" to P.agrup, "libre" to P.libre, "horario" to P.horario, "info" to P.info)

@Composable
fun Capa(a: Acciones) {
    val pal = paleta()
    val m = Est.malla
    val oculto = m == null || !Est.listo || Est.respaldo || Est.anuncio || Est.picker != null || Est.horDet != null || Est.capa || Est.foco != null || Est.focoA != null || Est.kb || m?.landing == true || Est.menu != null || Est.bienvenida
    Box(Modifier.fillMaxSize()) {
        // Mini barra y barra de pestañas
        AnimatedVisibility(!oculto, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut()) {
            // La barra recibe la hoja que cae: al cerrarla con el dedo se hunde un pelo y rebota una vez (idea de Convx, reescrita)
            val caida = remember { Animatable(0f) }
            LaunchedEffect(Est.aterriza) { if (Est.aterriza > 0 && !Est.reducido) { kotlinx.coroutines.delay(150); caida.snapTo(0f); caida.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 140f), initialVelocity = 55f) } }
            val luz = if (Est.dark) Color.White else pal.text
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = Est.bottom + 12.dp).graphicsLayer {
                val c = caida.value.coerceAtLeast(0f); translationY = c * this.density; scaleY = 1f - 0.01f * c
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val px = m?.prox
                if (px != null && Est.tab != "horario") MiniBarra(px, pal) { a.ir("horario") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BarraTabs(pal, Modifier.weight(1f).guia("barra")) { a.ir(it) }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.guia("lupa").size(62.dp).sombra(CircleShape).clip(CircleShape).background(pal.dock).luzDedo(luz).filoDock(CircleShape, pal)
                        .semantics { contentDescription = "Buscar materia, pestaña o acción"; role = Role.Button }
                        .toque { Tacto.tic(); a.js("mallasNativo.buscar()") }, contentAlignment = Alignment.Center) { Ico(P.buscar, pal.text, 22.dp, 2f) }
                }
            }
        }
        BarraFocoA(pal)
        HojaFoco(pal, a)
        HojaMenu(pal, a)
        HojaMateriaCalc(pal, a)
        HojaClase(m?.hor, pal, a)
        HojaRespaldo(pal, a)
        VentanaRecompensa(pal, a)
        // Mientras cambia de malla: nada se toca y un aviso pequeño dice qué pasa
        if (Est.recargando) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
            var ver by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(250); ver = true }
            AnimatedVisibility(ver, Modifier.align(Alignment.Center), enter = fadeIn(tween(200)) + androidx.compose.animation.scaleIn(tween(220), initialScale = 0.94f)) {
                Row(Modifier.sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(pal.live)); Spacer(Modifier.width(10.dp))
                    T("Cambiando de malla…", ts(13, 600, pal.text))
                }
            }
        }
        Ajustes(pal, a)
        Aviso(pal, oculto)
        Recorrido(pal, a)
        Bienvenida(pal, a)
        Entrada(pal)
    }
}

@Composable
fun BarraTabs(pal: Pal, modifier: Modifier, ir: (String) -> Unit) {
    val actual = Est.tab
    val idx = TABS.indexOfFirst { it.first == actual }.coerceAtLeast(0)
    // La píldora se estira como una gota: el borde que va adelante corre (0,82/700) y el de atrás lo alcanza (0,82/320).
    // Mientras se estira se aplasta en alto, y al frenar se ensancha un poco: como una gota con masa (idea reescrita).
    val izq = remember { Animatable(idx.toFloat()) }
    val der = remember { Animatable(idx + 1f) }
    LaunchedEffect(idx) {
        if (Est.reducido) { izq.snapTo(idx.toFloat()); der.snapTo(idx + 1f); return@LaunchedEffect }
        val haciaDerecha = idx > izq.value
        val rapido = spring<Float>(dampingRatio = 0.82f, stiffness = 700f); val lento = spring<Float>(dampingRatio = 0.82f, stiffness = 320f)
        launch { der.animateTo(idx + 1f, if (haciaDerecha) rapido else lento) }
        launch { izq.animateTo(idx.toFloat(), if (haciaDerecha) lento else rapido) }
    }
    PideFrecuencia(idx, 700)
    // Con letra muy grande, las etiquetas no se cortan: la barra la limita a 1,15×
    val base = LocalDensity.current
    val dens = remember(base) { androidx.compose.ui.unit.Density(base.density, min(base.fontScale, 1.15f)) }
    val luz = if (Est.dark) Color.White else pal.text
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides dens) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.height(62.dp).sombra(CircleShape).clip(CircleShape).background(pal.dock).luzDedo(luz).filoDock(CircleShape, pal).padding(5.dp)) {
        // La píldora lleva un brillo de 1 px arriba, como un vidrio con luz (solo en oscuro: en claro sería una línea oscura)
        val brillo = remember(pal.text) { androidx.compose.ui.graphics.Brush.verticalGradient(listOf(pal.text.copy(alpha = 0.16f), pal.text.copy(alpha = 0.02f))) }
        val relleno = pal.text.copy(alpha = 0.1f)
        val oscuro = Est.dark
        Box(Modifier.fillMaxSize().drawBehind {
            val ancho = size.width / TABS.size
            val l = izq.value * ancho; val r = der.value * ancho
            // Cuánto se estira por segundo: positivo al arrancar (se aplasta), negativo al frenar (se ensancha)
            val ritmo = der.velocity - izq.velocity
            val d = (ritmo * 0.025f).coerceIn(-0.12f, 0.12f)
            val h = size.height * (1f - d).coerceAtMost(1.06f)
            val y = (size.height - h) / 2f
            val w = (r - l).coerceAtLeast(h * 0.5f)
            val rad = androidx.compose.ui.geometry.CornerRadius(h / 2f)
            drawRoundRect(relleno, Offset(l, y), androidx.compose.ui.geometry.Size(w, h), rad)
            if (oscuro) { val m = 0.5.dp.toPx()
                drawRoundRect(brillo, Offset(l + m, y + m), androidx.compose.ui.geometry.Size(w - 2 * m, h - 2 * m), androidx.compose.ui.geometry.CornerRadius(h / 2f - m), style = Stroke(1.dp.toPx())) }
        })
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            TABS.forEach { (id, nombre) ->
                val on = id == actual
                val col by animateColorAsState(if (on) pal.text else pal.faint, tween(180), label = "tabc")
                // El ícono da un saltito al activarse: 0,82 → 1,12 → 1 con resorte (de Shiori)
                val salto = remember { Animatable(1f) }
                val antes = remember { booleanArrayOf(on) }
                LaunchedEffect(on) {
                    if (on && !antes[0] && !Est.reducido) { salto.snapTo(0.82f); salto.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f)) }
                    antes[0] = on
                }
                Column(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                    .semantics { contentDescription = nombre; role = Role.Tab; selected = on }
                    .toque(id) { if (id != Est.tab) Tacto.tic(); ir(id) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.graphicsLayer { scaleX = salto.value; scaleY = salto.value }) { Ico(TAB_ICON[id] ?: P.malla, col, 20.dp, if (on) 2.1f else 1.8f) }
                    Spacer(Modifier.height(3.dp))
                    T(nombre, ts(9, if (on) 600 else 500, col, 0.1f), max = 1)
                }
            }
        }
    }
    }
}

@Composable
fun MiniBarra(p: Prox, pal: Pal, onTap: () -> Unit) {
    var pr by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(58.dp).sombra(FORMA_PANEL).clip(FORMA_PANEL).background(pal.dock).luzDedo(if (Est.dark) Color.White else pal.text).filoDock(FORMA_PANEL, pal)
        .semantics { contentDescription = "Próxima clase: ${p.nombre}, ${p.cuando}, ${p.hora}. Abre el horario"; role = Role.Button }
        .toque(alPresionar = { pr = it }, onTap = onTap).padding(start = 8.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(50.dp).height(42.dp).clip(RoundedCornerShape(14.dp)).background(pal.ink), contentAlignment = Alignment.Center) { T(p.hora, ts(12, 600, pal.inkOn, mono = true)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // En curso, el punto respira: un aro que crece y se apaga (de Rutas)
                Box(Modifier.size(6.dp).respira(pal.live, p.cls == "now").clip(CircleShape).background(when (p.cls) { "now" -> pal.live; "soon" -> pal.late; else -> pal.faint }))
                Spacer(Modifier.width(6.dp)); Eyebrow(p.cuando, pal.faint)
            }
            T(p.nombre, ts(14, 600, pal.text, -0.25f), max = 1)
        }
        FlechaQueAvanza(pr) { Ico(P.chev, pal.faint, 18.dp) }
    }
}

/** La flecha se corre 3 dp hacia adelante mientras presionas (como «Ver todo el catálogo →» en Semilleros); se lee al dibujar. */
@Composable fun FlechaQueAvanza(presionado: Boolean, content: @Composable () -> Unit) {
    val dx = animateFloatAsState(if (presionado && !Est.reducido) 1f else 0f, if (presionado) tween(130, easing = SALIDA) else SUELTA, label = "flecha")
    Box(Modifier.graphicsLayer { translationX = dx.value * 3.dp.toPx() }) { content() }
}

/** Hoja que se baja con el dedo (con impulso) y vuelve con resorte. */
@Composable
fun HojaBase(visible: Boolean, pal: Pal, onCerrar: () -> Unit, conFondo: Boolean = true, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val dy = remember { Animatable(0f) }
    // Gesto atrás predictivo: 0 = quieta, 1 = el dedo llegó al final del gesto
    val atras = remember { Animatable(0f) }
    val cerrando = remember { booleanArrayOf(false) }
    LaunchedEffect(visible) { if (visible) { cerrando[0] = false; dy.snapTo(0f); atras.snapTo(0f) } }
    PideFrecuencia(visible, 800)
    val cerrar by androidx.compose.runtime.rememberUpdatedState(onCerrar)
    val dens = LocalDensity.current.density
    val umbralPx = 120f
    // Al cerrar con el dedo, la hoja sale con la velocidad que traía (y la barra la «recibe»)
    fun soltarCerrando(v: Float) {
        cerrando[0] = true
        Est.aterriza++
        scope.launch { dy.animateTo(dy.value + 900f * dens, Mov.salida, initialVelocity = v.coerceAtLeast(0f)) }
        cerrar()
    }
    // Si adentro hay algo que se desplaza, al llegar arriba y seguir bajando el dedo, la hoja baja y se cierra
    val anidado = remember { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
            if (available.y < 0f && dy.value > 0f) { val c = max(available.y, -dy.value); scope.launch { dy.snapTo(dy.value + c) }; return Offset(0f, c) }
            return Offset.Zero
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
            if (available.y > 0f) { scope.launch { dy.snapTo(dy.value + available.y) }; return Offset(0f, available.y) }
            return Offset.Zero
        }
        override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
            if (dy.value > umbralPx || (dy.value > 0f && available.y > 1200f)) soltarCerrando(available.y) else if (dy.value != 0f) dy.animateTo(0f, resorte, initialVelocity = available.y)
            return available
        }
    } }
    // Atrás con el gesto del sistema: la hoja encoge un poco siguiendo el dedo; si sueltas se pliega, si te arrepientes vuelve
    androidx.activity.compose.PredictiveBackHandler(enabled = visible && !Est.recargando) { progreso: kotlinx.coroutines.flow.Flow<androidx.activity.BackEventCompat> ->
        try {
            progreso.collect { e -> atras.snapTo(CURVA_ATRAS.transform(e.progress)) }
            cerrar()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            scope.launch { atras.animateTo(0f, resorte) }
            throw e
        }
    }
    // El asa se dobla en «⌄» cuando ya se va a cerrar si sueltas, con una háptica al cruzar ese punto (idea de Mochy, reescrita)
    val pasado by remember { derivedStateOf { dy.value > umbralPx } }
    val doblez = animateFloatAsState(if (pasado && !Est.reducido) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 420f), label = "asa")
    val visibleAhora by androidx.compose.runtime.rememberUpdatedState(visible)
    LaunchedEffect(Unit) { androidx.compose.runtime.snapshotFlow { dy.value > umbralPx }.collect { if (it && visibleAhora && !cerrando[0]) Tacto.umbral() } }
    // La hoja nunca pasa del alto disponible: con letra grande o pantalla baja, lo de adentro se desplaza
    val altoMax = ((LocalView.current.height / LocalDensity.current.density).dp - Est.top - Est.bottom - 24.dp).coerceAtLeast(200.dp)
    Box(Modifier.fillMaxSize()) {
        if (conFondo) AnimatedVisibility(visible, enter = fadeIn(tween(240, easing = SALIDA)), exit = fadeOut(tween(180))) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - 0.35f * atras.value }.background(pal.scrim).pointerInput(Unit) { detectTapGestures { onCerrar() } })
        }
        AnimatedVisibility(visible, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) { it } ,
            exit = slideOutVertically(tween(200, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { it } + fadeOut(tween(200, delayMillis = 60))) {
            Box(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = Est.bottom + 8.dp).offset { IntOffset(0, dy.value.roundToInt()) }
                .graphicsLayer {
                    // Encoge 48 dp de ancho y 24 de alto, anclada abajo, como las hojas del sistema con el gesto atrás
                    val p = atras.value
                    if (p > 0f) { scaleX = 1f - p * (48.dp.toPx() / size.width); scaleY = 1f - p * (24.dp.toPx() / size.height)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }
                }
                .nestedScroll(anidado)
                .pointerInput(Unit) {
                    val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    var crudo = 0f
                    detectVerticalDragGestures(
                        onDragStart = { vt.resetTracking(); crudo = dy.value.coerceAtLeast(0f) },
                        onDragEnd = { val v = vt.calculateVelocity().y
                            if (dy.value > umbralPx || v > 1200f) soltarCerrando(v) else scope.launch { dy.animateTo(0f, resorte, initialVelocity = v) } },
                        onDragCancel = { scope.launch { dy.animateTo(0f, resorte) } }) { ch: androidx.compose.ui.input.pointer.PointerInputChange, d: Float ->
                        crudo += d
                        vt.addPosition(ch.uptimeMillis, Offset(0f, crudo))
                        // Hacia arriba resiste como el rebote de iOS (más tiras, menos sube)
                        val nuevo = if (crudo < 0f) -banda(-crudo, size.height.toFloat(), density) else crudo
                        scope.launch { dy.snapTo(nuevo) }
                    }
                }
                .heightIn(max = altoMax)
                .sombra(FORMA_HOJA).clip(FORMA_HOJA).background(pal.sheet).filoDock(FORMA_HOJA, pal)) {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    val asa = pal.border
                    Box(Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(5.dp).drawBehind {
                        val g = size.height; val k = doblez.value * 4.dp.toPx()
                        val camino = Path().apply { moveTo(g / 2f, g / 2f); lineTo(size.width / 2f, g / 2f + k); lineTo(size.width - g / 2f, g / 2f) }
                        drawPath(camino, asa, style = Stroke(g, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    })
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 16.dp, bottom = 18.dp)) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun HojaFoco(pal: Pal, a: Acciones) {
    val m = Est.malla; val id = Est.foco
    val mt = if (m != null && id != null) m.mats[id] else null
    var relGuardada by remember { mutableStateOf<Rel?>(null) }
    if (m != null && mt != null) relGuardada = relaciones(m, id)
    val rel = relGuardada   // al cerrarse, la hoja sigue mostrando lo de la materia que tenía
    var ultimo by remember { mutableStateOf<Mat?>(null) }
    if (mt != null) ultimo = mt
    val mostrar = ultimo
    // Como la tarjeta de vista previa del iPhone al abrir los AirPods: flota abajo, con la vista de conexiones dentro
    HojaBase(mt != null, pal, { Est.foco = null }) {
        if (mostrar != null && m != null && rel != null) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Eyebrow("Conexiones", pal.faint)
                    Spacer(Modifier.height(4.dp))
                    TS(mostrar.n, 27, pal.text, max = 2, align = TextAlign.Center, md = false)
                }
                Box(Modifier.align(Alignment.TopEnd)) { Redondo(P.cerrar, pal, 44.dp, "Cerrar") { Est.foco = null } }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                val nq = rel.req.size; val na = rel.abre.size
                Pastilla(if (nq > 0) "Necesitas $nq" else "Sin requisitos", pal.late, pal)
                Pastilla(if (na > 0) "Abre $na" else "No abre otras", pal.text, pal)
            }
            Spacer(Modifier.height(14.dp))
            VistaConexiones(m, rel, pal, a)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(pal.ink).toque("listo") { Est.foco = null },
                contentAlignment = Alignment.Center) { T("Listo", ts(16, 600, pal.inkOn)) }
        }
    }
}

/** La vista de la presión larga en pequeño: solo los requisitos, la materia y lo que abre, por semestre y con sus líneas. */
@Composable
fun VistaConexiones(m: Malla, rel: Rel, pal: Pal, a: Acciones) {
    // Al tocar otra materia dentro de la tarjeta, la vista se arma de cero (medidas y desplazamiento nuevos)
    key(rel.foco) { VistaConexiones0(m, rel, pal, a) }
}

@Composable
private fun VistaConexiones0(m: Malla, rel: Rel, pal: Pal, a: Acciones) {
    val ids = remember(rel) { rel.req + rel.abre + listOfNotNull(rel.foco) }
    val cols = remember(m, ids) { m.sems.mapNotNull { s -> val ms = s.items.mapNotNull { (it as? MatItem)?.m }.filter { it.id in ids }; if (ms.isEmpty()) null else s.t to ms } }
    val cajas = remember(rel) { HashMap<String, Rect>() }
    var raiz by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val hs = rememberScrollState()
    val alto = (LocalView.current.height / LocalDensity.current.density * 0.42f).dp
    // Al abrir, la columna de la materia queda a la vista
    LaunchedEffect(rel.foco, tick > 0) { val b = rel.foco?.let { cajas[it] } ?: return@LaunchedEffect; hs.animateScrollTo((b.center.x - hs.viewportSize / 2f).roundToInt().coerceIn(0, hs.maxValue), spring(dampingRatio = 0.9f, stiffness = 220f)) }
    // Columna de cada materia: la línea hacia un semestre más lejano sale un poco después (escalonado)
    val colDe = remember(cols) { HashMap<String, Int>().apply { cols.forEachIndexed { i, (_, ms) -> ms.forEach { put(it.id, i) } } } }
    val fc = colDe[rel.foco] ?: 0
    fun retraso(id: String): Float = min(((abs((colDe[id] ?: fc) - fc)).coerceAtLeast(1) - 1) * 55f, 200f)
    // Línea de tiempo única (0→1 en 600 ms): se lee solo al dibujar, así trazar no recompone nada
    val avance = remember { Animatable(if (Est.reducido) 1f else 0f) }
    LaunchedEffect(tick > 0) {
        if (tick == 0 || avance.value >= 1f) return@LaunchedEffect
        if (Est.reducido) avance.snapTo(1f) else avance.animateTo(1f, tween(TRAZO_MS.toInt(), easing = androidx.compose.animation.core.LinearEasing))
    }
    Box(Modifier.fillMaxWidth().heightIn(max = alto).clip(RoundedCornerShape(22.dp)).background(pal.bg)) {
        Row(Modifier.verticalScroll(rememberScrollState()).horizontalScroll(hs).onPlaced { raiz = it }
            .drawWithCache {
                tick
                // Los trazos se arman una vez por medida; cada cuadro solo recorta el tramo ya trazado
                val trazos = ArrayList<Trazo>()
                m.mats.values.forEach { t ->
                    t.rq.forEach { rid ->
                        val esIn = t.id == rel.foco && rid in rel.req
                        val esOut = rid == rel.foco && t.id in rel.abre
                        if (!esIn && !esOut) return@forEach
                        val s = cajas[rid] ?: return@forEach; val d = cajas[t.id] ?: return@forEach
                        val x1 = s.right; val y1 = s.center.y; val x2 = d.left; val y2 = d.center.y
                        val dx = max(36f, abs(x2 - x1) * 0.45f)
                        // Siempre desde la materia: hacia atrás a su requisito, hacia adelante a lo que abre
                        val path = if (esIn) Path().apply { moveTo(x2, y2); cubicTo(x2 - dx, y2, x1 + dx, y1, x1, y1) }
                                   else Path().apply { moveTo(x1, y1); cubicTo(x1 + dx, y1, x2 - dx, y2, x2, y2) }
                        val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                        trazos += Trazo(path, pm, pm.length, if (esIn) pal.late else pal.text, rid in t.rv,
                            if (esIn) Offset(x2, y2) else Offset(x1, y1), if (esIn) Offset(x1, y1) else Offset(x2, y2), retraso(if (esIn) rid else t.id))
                    }
                }
                val ancho = 2.2.dp.toPx()
                val lleno = Stroke(width = ancho, cap = StrokeCap.Round)
                val punteado = Stroke(width = ancho, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f)))
                val r = 4.dp.toPx()
                onDrawBehind {
                    val ms = avance.value * TRAZO_MS
                    trazos.forEach { z ->
                        val p = tramo(ms, z.retraso, 380f)
                        if (p <= 0f) return@forEach
                        val st = if (z.dash) punteado else lleno
                        if (p >= 0.999f) drawPath(z.path, z.col, style = st)
                        else { z.parcial.reset(); z.pm.getSegment(0f, z.len * p, z.parcial, true); drawPath(z.parcial, z.col, style = st) }
                        drawCircle(z.col, r, z.desde)
                        val llega = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
                        if (llega > 0f) drawCircle(z.col, r * llega, z.hasta)
                    }
                }
            }.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            cols.forEach { (titulo, ms) ->
                Column(Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Eyebrow(titulo, pal.faint, Modifier.padding(start = 4.dp, bottom = 2.dp))
                    ms.forEach { mt ->
                        key(mt.id) {
                            val estado = when (mt.id) { rel.foco -> 1; in rel.req -> 2; else -> 3 }
                            // Las otras tarjetas aparecen cuando la línea va llegando (fundido y 0.96 → 1)
                            val ret = if (estado == 1) -1f else retraso(mt.id) + 120f
                            // Se mide por fuera de la escala de aparición: las líneas apuntan a la tarjeta ya asentada
                            Tarjeta(mt, pal, estado, Modifier.onPlaced { c ->
                                    val r = raiz ?: return@onPlaced
                                    if (c.isAttached && r.isAttached) { val b = r.localBoundingBoxOf(c); if (cajas[mt.id] != b) { cajas[mt.id] = b; tick++ } } }
                                .graphicsLayer {
                                    if (ret >= 0f) { val q = tramo(avance.value * TRAZO_MS, ret, 260f); alpha = q; scaleX = 0.96f + 0.04f * q; scaleY = scaleX }
                                },
                                onTap = { if (mt.id != rel.foco) Est.foco = mt.id },   // tocar otra muestra sus conexiones
                                onLong = {}, onMenu = { Est.foco = null; a.js("mallasNativo.menu(${JSONObject.quote(mt.id)})") })
                        }
                    }
                }
            }
        }
    }
}

/** Una línea de la hoja de conexiones: su trazo entero, cómo medirlo, el tramo visible y desde dónde sale. */
class Trazo(val path: Path, val pm: androidx.compose.ui.graphics.PathMeasure, val len: Float, val col: Color, val dash: Boolean,
            val desde: Offset, val hasta: Offset, val retraso: Float) { val parcial = Path() }

@Composable fun Pastilla(t: String, punto: Color, pal: Pal) {
    Row(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(punto)); Spacer(Modifier.width(7.dp)); T(t.uppercase(), ts(11, 500, pal.dim, 0.8f, true))
    }
}

@Composable
fun HojaMenu(pal: Pal, a: Acciones) {
    val mn = Est.menu
    var ultimo by remember { mutableStateOf<Menu?>(null) }
    if (mn != null) ultimo = mn
    val mostrar = ultimo
    HojaBase(mn != null, pal, { Est.menu = null; a.js("mallasNativo.cerrarMenu()") }) {
        if (mostrar != null) {
            Eyebrow("Materia", pal.faint)
            Spacer(Modifier.height(6.dp))
            TS(mostrar.n, 28, pal.text, max = 3, md = false)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.surface2)) {
                mostrar.items.forEach { it ->
                    when (it.t) {
                        "sep" -> Box(Modifier.fillMaxWidth().height(6.dp).background(pal.sheet))
                        "note" -> T(it.l, ts(13, 400, pal.dim, lh = 18f), Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                        else -> Row(Modifier.fillMaxWidth().height(52.dp).alpha(if (it.off) 0.5f else 1f).toque(it.i) {
                            Est.menu = null; a.js("mallasNativo.elegir(${it.i})") }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(it.l, ts(15, 500, pal.text, -0.15f), Modifier.weight(1f), max = 1)
                            if (it.on) CheckTrazado(pal.text, 18.dp, 2.2f, retraso = 160L)   // se dibuja mientras sube la hoja
                        }
                    }
                }
            }
        }
    }
}

// ---------- Ajustes: panel lateral que entra por la derecha y sigue el dedo ----------
@Composable
fun Ajustes(pal: Pal, a: Acciones) {
    val abierto = Est.drawer
    val scope = rememberCoroutineScope()
    val dx = remember { Animatable(0f) }
    val atras = remember { Animatable(0f) }
    LaunchedEffect(abierto) { if (abierto) { dx.snapTo(0f); atras.snapTo(0f) } }
    PideFrecuencia(abierto, 700)
    // Gesto atrás: el panel encoge hacia su borde (0,92), se corre 16 dp y se apaga un 15 % siguiendo el dedo (idea de PixelPlayer, reescrita)
    androidx.activity.compose.PredictiveBackHandler(enabled = abierto && !Est.recargando) { progreso: kotlinx.coroutines.flow.Flow<androidx.activity.BackEventCompat> ->
        try {
            progreso.collect { e -> atras.snapTo(CURVA_ATRAS.transform(e.progress)) }
            Est.drawer = false
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            scope.launch { atras.animateTo(0f, resorte) }
            throw e
        }
    }
    val rebote = rememberRebote()
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(abierto, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - 0.3f * atras.value }.background(pal.scrim).pointerInput(Unit) { detectTapGestures { Est.drawer = false } })
        }
        AnimatedVisibility(abierto, Modifier.align(Alignment.CenterEnd),
            enter = androidx.compose.animation.slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 380f)) { it },
            exit = androidx.compose.animation.slideOutHorizontally(tween(220)) { it }) {
            BoxWithConstraints {
                val anchoPanel = minOf(maxWidth * 0.88f, 380.dp)
                val fondoPanel = pal.sheet
                Column(Modifier.fillMaxHeight().width(anchoPanel).offset { IntOffset(dx.value.roundToInt(), 0) }
                    .graphicsLayer {
                        val p = atras.value
                        if (p > 0f) { val s = 1f - 0.08f * p; scaleX = s; scaleY = s; translationX = 16.dp.toPx() * p; alpha = 1f - 0.15f * p
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f) }
                    }
                    .pointerInput(Unit) {
                        // La velocidad sale de un VelocityTracker (como en JetLagged) y el panel se va con ella
                        val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                        var crudo = 0f
                        detectHorizontalDragGestures(onDragStart = { vt.resetTracking(); crudo = dx.value },
                            onDragEnd = { val v = vt.calculateVelocity().x
                                if (dx.value > 110f || v > 1000f) { Est.drawer = false; scope.launch { dx.animateTo(size.width.toFloat() * 1.1f, Mov.salida, initialVelocity = v.coerceAtLeast(0f)) } }
                                else scope.launch { dx.animateTo(0f, resorte, initialVelocity = v) } },
                            onDragCancel = { scope.launch { dx.animateTo(0f, resorte) } }) { ch: androidx.compose.ui.input.pointer.PointerInputChange, d: Float ->
                            crudo += d
                            vt.addPosition(ch.uptimeMillis, Offset(crudo, 0f))
                            scope.launch { dx.snapTo(crudo.coerceAtLeast(0f)) }
                        }
                    }
                    // Se pinta 60 dp más allá del borde: si el resorte se pasa al volver, no asoma un hueco
                    .drawBehind { drawRect(fondoPanel, Offset(size.width - 30.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(90.dp.toPx(), size.height)) }
                    .clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)).background(pal.sheet).veloTema(pal.sheet)
                    .nestedScroll(rebote).onSizeChanged { rebote.alto = it.height.toFloat() }
                    .verticalScroll(rememberScrollState()).graphicsLayer { translationY = rebote.desplazamiento }
                    .padding(start = 18.dp, end = 18.dp, top = Est.top + 18.dp, bottom = Est.bottom + 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(pal.ink), contentAlignment = Alignment.Center) { Logo(pal.inkOn, 30.dp) }
                        Spacer(Modifier.width(12.dp))
                        Column { Eyebrow("Mallas ${Est.version} · no oficial", pal.faint); Spacer(Modifier.height(5.dp)); TS("Ajustes", 36, pal.text) }
                    }
                    Grupo("Apariencia", pal) { Apariencia(pal, a) }
                    Grupo("Tu carrera", pal) {
                        Fila(P.carrera, "Cambiar de carrera", null, pal) { Est.drawer = false; a.js("mallasNativo.ajuste('carrera')") }
                        Fila(P.respaldo, "Respaldo de tu avance", null, pal) { Est.drawer = false; Est.respaldo = true }
                        Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(1.dp).background(pal.border))
                        PresionAjuste(pal, a)
                        Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(1.dp).background(pal.border))
                        Fila(P.recorrido, "Ver recorrido otra vez", null, pal) { Est.drawer = false; a.ir("malla"); Est.recorrido = 0 }
                    }
                    Grupo("Mallas", pal) {
                        Fila(P.novedades, "Novedades", null, pal) { Est.drawer = false; a.js("mallasNativo.ajuste('novedades')") }
                        Fila(P.comentarios, "Comentarios", null, pal) { Est.drawer = false; a.js("mallasNativo.ajuste('comentarios')") }
                        Fila(P.cafe, "Invítame un café", null, pal) { Est.drawer = false; a.js("mallasNativo.ajuste('cafe')") }
                        // La versión va como valor de esta fila (ya no tiene fila propia)
                        Fila(P.upd, "Buscar actualizaciones", Est.upd.ifBlank { Est.version.ifBlank { null } }, pal, false) { a.buscarActualizacion() }
                    }
                    Spacer(Modifier.height(18.dp))
                    T("Mallas no es oficial: la hace un estudiante para estudiantes. Es gratis e independiente e incluye un video opcional a cambio de un tema. No es un sitio de la Universidad Nacional de Colombia. Tu avance se guarda en este teléfono.",
                        ts(12, 400, pal.dim, lh = 18f), Modifier.padding(horizontal = 6.dp))
                }
            }
        }
    }
}

/** Paletas de la página que tienen sentido en la app (la de modo noche y la de modo día). «Original» era igual a Blanco y negro. */
val COLORES = listOf(
    Triple("Blanco y negro", Color(0xFFF2F2F2), Color(0xFF141414)),
    Triple("Azul", Color(0xFF6EA8FF), Color(0xFF2F6FED)),
    Triple("Esmeralda", Color(0xFF5FD3A6), Color(0xFF2F8F6A)),
    Triple("Coral", Color(0xFFFF8A7A), Color(0xFFE0533F)),
    Triple("Ámbar", Color(0xFFF5B544), Color(0xFFB7791F)),
    Triple("Cian", Color(0xFF5CCFE6), Color(0xFF0E8FA8)),
    Triple("Grafito", Color(0xFFC7CCD6), Color(0xFF4B5563)),
    Triple("Nord", Color(0xFF88C0D0), Color(0xFF5E81AC)))

/** Apariencia en Ajustes: modo (noche, día o automático), color y restablecer. Reemplaza al Personalizar de la página. */
@Composable
fun Apariencia(pal: Pal, a: Acciones) {
    val ap = Est.malla?.apar
    val modo = ap?.modo?.takeIf { it in setOf("noche", "dia", "auto") } ?: if (Est.dark) "noche" else "dia"
    val color = if (Est.nord) "Nord" else (ap?.color?.ifBlank { null } ?: "Blanco y negro")
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(pal.chip), contentAlignment = Alignment.Center) { Ico(P.tema, pal.text, 17.dp, 1.9f) }
            Spacer(Modifier.width(12.dp))
            T("Modo", ts(15, 500, pal.text, -0.15f))
        }
        Spacer(Modifier.height(10.dp))
        // Se guarda dónde tocaste: Noche o Día se abren en círculo desde ahí (Automático sigue con el fundido)
        val origen = remember { floatArrayOf(0f, 0f, 0f, 0f) }
        Box(Modifier.onGloballyPositioned { val q = it.positionInWindow(); origen[0] = q.x; origen[1] = q.y }
            .pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial); origen[2] = d.position.x; origen[3] = d.position.y } }) {
            Segmentos(listOf("noche" to "Noche", "dia" to "Día", "auto" to "Automático"), modo, pal) { m ->
                if (m != "auto") { OrigenTema.p = Offset(origen[0] + origen[2], origen[1] + origen[3]); OrigenTema.t = android.os.SystemClock.uptimeMillis() } else OrigenTema.t = 0L
                a.modo(m)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(pal.chip), contentAlignment = Alignment.Center) { Ico(P.estilo, pal.text, 17.dp, 1.9f) }
            Spacer(Modifier.width(12.dp))
            T("Color", ts(15, 500, pal.text, -0.15f), Modifier.weight(1f))
            if (!Est.nordOk) T("NORD CON UN VIDEO", ts(10, 500, pal.faint, 0.8f, true), max = 1)
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        COLORES.forEach { (n, noche, dia) -> Muestra(if (Est.dark) noche else dia, n, n == color, pal, bloqueada = n == "Nord" && !Est.nordOk) { Tacto.tic(); a.color(n) } }
    }
    Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(1.dp).background(pal.border))
    Fila(P.respaldo, "Restablecer colores", null, pal, false) { a.color("Blanco y negro") }
}

@Composable fun Segmentos(ops: List<Pair<String, String>>, sel: String, pal: Pal, onSel: (String) -> Unit) {
    // Una sola píldora que se desliza a la opción elegida (se dibuja, no recompone); el texto cambia de color con ella
    val i = ops.indexOfFirst { it.first == sel }.coerceAtLeast(0)
    val pos = animateFloatAsState(i.toFloat(), Mov.seleccionar, label = "seg")
    val tinta = pal.ink
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(pal.chip).drawBehind {
        val m = 4.dp.toPx(); val w = (size.width - 2 * m) / ops.size; val h = size.height - 2 * m
        drawRoundRect(tinta, Offset(m + w * pos.value, m), androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
    }.padding(4.dp)) {
        ops.forEach { (id, t) ->
            val on = id == sel
            val col by animateColorAsState(if (on) pal.inkOn else pal.dim, tween(200, easing = SALIDA), label = "segt")
            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape)
                .semantics { role = Role.RadioButton; selected = on }.toque(id) { if (id != sel) Tacto.tic(); onSel(id) }, contentAlignment = Alignment.Center) {
                T(t, ts(13, if (on) 600 else 500, col), max = 1)
            }
        }
    }
}

@Composable fun Muestra(c: Color, nombre: String, on: Boolean, pal: Pal, bloqueada: Boolean, onTap: () -> Unit) {
    Column(Modifier.width(62.dp).semantics { contentDescription = nombre + if (bloqueada) ", se obtiene con un video" else ""; role = Role.RadioButton; selected = on }
        .toque(nombre, onTap = onTap).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val aro by animateColorAsState(if (on) pal.text else pal.border, tween(220, easing = SALIDA), label = "aro")
        val dentro by animateFloatAsState(if (on) 0.92f else 1f, SUELTA2, label = "dentro")
        // La palomita se traza solo al marcarla (no cada vez que abres Ajustes)
        val estaba = remember { booleanArrayOf(on) }
        androidx.compose.runtime.SideEffect { estaba[0] = on }
        Box(Modifier.size(44.dp).clip(CircleShape).border(if (on) 2.dp else 1.dp, aro, CircleShape).padding(5.dp).graphicsLayer { scaleX = dentro; scaleY = dentro }.clip(CircleShape).background(c),
            contentAlignment = Alignment.Center) {
            val marca = if (c.luminance() > 0.5f) Color(0xFF111111) else Color.White
            if (on) CheckTrazado(marca, 18.dp, 2.4f, animar = !estaba[0]) else if (bloqueada) Ico("M9 7.5v9l7.5-4.5z", marca, 16.dp, 2f)
        }
        Spacer(Modifier.height(5.dp))
        T(nombre, ts(10, if (on) 600 else 500, if (on) pal.text else pal.dim), max = 1, align = TextAlign.Center)
    }
}

@Composable fun Grupo(t: String, pal: Pal, content: @Composable () -> Unit) {
    Spacer(Modifier.height(22.dp))
    Eyebrow(t, pal.faint, Modifier.padding(start = 6.dp))
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth().clip(FORMA_GRUPO).background(pal.surface2).filo(FORMA_GRUPO, pal)) { content() }
}

@Composable fun Fila(ic: String, t: String, valor: String?, pal: Pal, flecha: Boolean = true, activa: Boolean = true, onTap: () -> Unit) {
    // Una fila de lado a lado apenas baja (0,985): se siente el toque sin que la lista entera parezca moverse
    var pr by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(52.dp).then(if (activa) Modifier.semantics { role = Role.Button }.toque(t, escala = 0.985f, alPresionar = { pr = it }, onTap = onTap) else Modifier).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(pal.chip), contentAlignment = Alignment.Center) { Ico(ic, pal.text, 17.dp, 1.9f) }
        Spacer(Modifier.width(12.dp))
        T(t, ts(15, 500, pal.text, -0.15f), Modifier.weight(1f), max = 1)
        if (!valor.isNullOrBlank()) T(valor, ts(12, 500, pal.dim, 0.4f, true), max = 1)
        if (flecha) { Spacer(Modifier.width(6.dp)); FlechaQueAvanza(pr) { Ico(P.chev, pal.faint, 16.dp) } }
    }
}

// ---------- Avisos cortos ----------
@Composable
fun Aviso(pal: Pal, sinBarra: Boolean = false) {
    val av = Est.aviso
    val n = Est.avisoN
    LaunchedEffect(n) { if (av != null) { kotlinx.coroutines.delay(2600); if (Est.avisoN == n) Est.aviso = null } }
    var ultimo by remember { mutableStateOf<Pair<String, String>?>(null) }
    if (av != null) ultimo = av
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(av != null, Modifier.align(Alignment.BottomCenter).padding(bottom = Est.bottom + if (sinBarra) 28.dp else 150.dp),
            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 500f)) { it / 2 } + fadeIn(),
            exit = fadeOut(tween(180))) {
            val u = ultimo
            if (u != null) Column(Modifier.widthIn(max = 340.dp).clip(RoundedCornerShape(22.dp)).background(pal.ink).padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                T(u.first, ts(14, 600, pal.inkOn, -0.1f), align = TextAlign.Center)
                if (u.second.isNotBlank()) { Spacer(Modifier.height(3.dp)); T(u.second, ts(12, 400, pal.inkOn.copy(alpha = 0.75f)), max = 3, align = TextAlign.Center) }
            }
        }
    }
}

/** Hoja de respaldo: exportar o importar tu avance (archivo .json). */
@Composable
fun HojaRespaldo(pal: Pal, a: Acciones) {
    HojaBase(Est.respaldo, pal, { Est.respaldo = false }) {
        Eyebrow("Tu avance", pal.faint)
        TS("Tu *respaldo*", 30, pal.text)
        Spacer(Modifier.height(6.dp))
        T("Guarda un archivo con tu avance, notas y horarios para pasarlo a otro teléfono, o recupéralo desde uno que ya tengas.", ts(13, 400, pal.dim, lh = 19f))
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface2)) {
            Fila(P.upd, "Exportar respaldo", null, pal) { Est.respaldo = false; a.js("respaldoExportar()") }
            Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(1.dp).background(pal.border))
            Fila(P.respaldo, "Importar un respaldo", null, pal) { Est.respaldo = false; a.importarRespaldo() }
        }
        Spacer(Modifier.height(8.dp))
        T("Importar reemplaza el avance que tienes ahora en este teléfono.", ts(11, 400, pal.faint))
    }
}

/** Geometría del ícono «dos aprobadas abren una» (lienzo de 108, todo dentro de r33 desde el centro 54,54). */
object Icono {
    val A = Offset(38f, 38f); val B = Offset(70f, 38f); val C = Offset(54f, 68f)
    val LA = Offset(49.29f, 59.18f); val LB = Offset(58.71f, 59.18f)
}

/** El ícono de la app dibujado (Ajustes): dos puntos llenos que se unen en un anillo. */
@Composable fun Logo(c: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.minDimension / 66f
        fun pt(o: Offset) = Offset(center.x + (o.x - 54f) * u, center.y + (o.y - 54f) * u)
        drawLine(c, pt(Icono.A), pt(Icono.LA), 5f * u, StrokeCap.Round); drawLine(c, pt(Icono.B), pt(Icono.LB), 5f * u, StrokeCap.Round)
        drawCircle(c, 8f * u, pt(Icono.A)); drawCircle(c, 8f * u, pt(Icono.B))
        drawCircle(c, 7.5f * u, pt(Icono.C), style = Stroke(5f * u))
    }
}

/**
 * Entrada al abrir la app, continua desde el ícono: el primer cuadro es idéntico a la pantalla de inicio del sistema
 * (fondo negro y el ícono a 288 dp en el centro). Las dos materias aprobadas toman impulso, mandan una bolita por su
 * línea, el anillo se llena (la materia queda aprobada, con un toque háptico), aparece «Mallas» y un círculo se abre
 * desde el anillo para descubrir la Malla. Con «quitar animaciones» del sistema: solo un fundido corto.
 */
@Composable
fun Entrada(pal: Pal) {
    var visible by remember { mutableStateOf(true) }
    val listo = Est.listo
    val reducido = Est.reducido
    val vista = LocalView.current
    LaunchedEffect(Unit) { Frecuencia.pulso(vista, 3200) }   // la entrada corre a la frecuencia más alta de la pantalla
    val ab = remember { Animatable(1f) }        // escala de los dos puntos (A y B)
    val bola = remember { Animatable(0f) }      // recorrido de las bolitas por las líneas
    val hueco = remember { Animatable(5f) }     // radio interior del anillo (5 = vacío, 0 = lleno)
    val cEsc = remember { Animatable(1f) }      // escala del anillo
    val txt = remember { Animatable(0f) }       // «Mallas»
    val lema = remember { Animatable(0f) }
    val sal = remember { Animatable(0f) }       // el texto se va
    val abre = remember { Animatable(0f) }      // círculo que se abre (o fundido, sin animaciones)
    var introLista by remember { mutableStateOf(false) }
    LaunchedEffect(Est.cargas) {
        introLista = false
        ab.snapTo(1f); bola.snapTo(0f); cEsc.snapTo(1f); sal.snapTo(0f); abre.snapTo(0f)
        if (reducido) { hueco.snapTo(0f); txt.snapTo(1f); lema.snapTo(1f); introLista = true; return@LaunchedEffect }
        hueco.snapTo(5f); txt.snapTo(0f); lema.snapTo(0f)
        launch { kotlinx.coroutines.delay(60); ab.animateTo(0.90f, tween(130, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.6f, 1f))); ab.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 600f)) }
        launch { kotlinx.coroutines.delay(200); bola.animateTo(1f, tween(240, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) }
        launch {
            kotlinx.coroutines.delay(440)
            runCatching { vista.performHapticFeedback(if (android.os.Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.CONFIRM else android.view.HapticFeedbackConstants.CONTEXT_CLICK) }
            launch { hueco.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 700f)) }
            cEsc.animateTo(1.10f, tween(90, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            cEsc.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
        launch { kotlinx.coroutines.delay(380); txt.animateTo(1f, tween(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }
        launch { kotlinx.coroutines.delay(480); lema.animateTo(1f, tween(280)) }
        kotlinx.coroutines.delay(760)
        introLista = true
    }
    // Si la página aún no responde, el anillo respira hasta que esté lista
    LaunchedEffect(introLista, listo) {
        if (introLista && !listo && !reducido) while (true) {
            cEsc.animateTo(1.05f, tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            cEsc.animateTo(1f, tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    LaunchedEffect(listo, introLista) {
        if (listo && introLista) {
            if (reducido) { Est.entradaFin = true; abre.animateTo(1f, tween(200)) }
            else {
                if (cEsc.value != 1f) launch { cEsc.animateTo(1f, tween(120)) }
                sal.animateTo(1f, tween(120))
                Est.entradaFin = true
                abre.animateTo(1f, tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.65f, 0f, 0.35f, 1f)))
            }
            visible = false
        } else if (!listo) { visible = true; Est.entradaFin = false }
    }
    if (visible) {
        Box(Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen; alpha = if (reducido) 1f - abre.value else 1f }
            .drawWithContent {
                drawContent()
                // El círculo que se abre desde el anillo borra la entrada y deja ver la Malla
                val r = abre.value
                if (!reducido && r > 0f) {
                    val u = 288.dp.toPx() / 108f
                    val cc = Offset(center.x + (Icono.C.x - 54f) * u, center.y + (Icono.C.y - 54f) * u)
                    val lejos = listOf(Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)).maxOf { (it - cc).getDistance() }
                    drawCircle(Color.Black, lejos * r, cc, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                }
            }
            .background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) {
            Canvas(Modifier.fillMaxSize()) {
                // Geometría del ícono en la pantalla de inicio del sistema: el lienzo de 108 a 288 dp, en el centro
                val u = 288.dp.toPx() / 108f
                fun pt(o: Offset) = Offset(center.x + (o.x - 54f) * u, center.y + (o.y - 54f) * u)
                val a = pt(Icono.A); val b = pt(Icono.B); val c = pt(Icono.C); val la = pt(Icono.LA); val lb = pt(Icono.LB)
                val blanco = Color.White
                drawLine(blanco, a, la, 5f * u, StrokeCap.Round)
                drawLine(blanco, b, lb, 5f * u, StrokeCap.Round)
                val e = ab.value
                drawCircle(blanco, 8f * u * e, a)
                drawCircle(blanco, 8f * u * e, b)
                // Bolitas que bajan por cada línea hasta el anillo
                val t = bola.value
                if (t > 0f && t < 1f) {
                    drawCircle(blanco, 3.5f * u, a + (la - a) * t)
                    drawCircle(blanco, 3.5f * u, b + (lb - b) * t)
                }
                // Anillo que se llena: el hueco se cierra (materia aprobada)
                val h = hueco.value.coerceIn(0f, 5f); val k = cEsc.value
                drawCircle(blanco, (10f + h) / 2f * u * k, c, style = Stroke((10f - h) * u * k))
            }
            Column(Modifier.align(Alignment.Center).padding(top = 300.dp).graphicsLayer { alpha = txt.value * (1f - sal.value); translationY = (1f - txt.value) * 12.dp.toPx() },
                horizontalAlignment = Alignment.CenterHorizontally) {
                TS("*Mallas*", 40, Color.White, acento = false)
                Spacer(Modifier.height(6.dp))
                T("NO OFICIAL · DE ESTUDIANTES PARA ESTUDIANTES", ts(9, 500, Color.White, 1.4f, true), Modifier.graphicsLayer { alpha = 0.55f * lema.value })
            }
        }
    }
}

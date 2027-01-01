@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.saerling.mallas

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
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
/** La tinta que más contrasta sobre un color. */
fun sobre(c: Color): Color { val l = c.luminance() + 0.05f; return if (l / (Color(0xFF0B1020).luminance() + 0.05f) > 1.05f / l) Color(0xFF0B1020) else Color.White }
fun paleta(): Pal = Fondo.pal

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
    var filtro by mutableStateOf<String?>(null)          // leyenda de la Malla: ver solo las de ese estado
    var irSem by mutableIntStateOf(0)                      // «la carrera en pequeño»: a qué semestre llevar la malla
    var irSemN by mutableIntStateOf(0)
    var dice by mutableStateOf<Pair<String, String>?>(null)      // lo que dice el signo (se cierra, abre los ojos y lo cuenta)
    var diceN by mutableIntStateOf(0)
    fun decir(t: String, s: String) { dice = t to s; diceN++ }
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
    var colorUltimo = ""                                  // el color elegido la última vez, para abrir ya con él
    var reducido = false                                   // el sistema tiene las animaciones quitadas
    var presionModo by mutableStateOf("B")                 // al mantener presionado: "A" = en la malla, "B" = hoja que sube desde abajo
    var focoA by mutableStateOf<String?>(null)             // materia enfocada en la propia malla (modo A)
    var bienvenida by mutableStateOf(false)                // «¿Qué estudias?» de la primera vez
    var recorrido by mutableIntStateOf(-1)                 // paso del recorrido (-1 = no se muestra)
    var pista by mutableStateOf(true)                      // mostrar la pista de la Malla (hasta el primer toque largo)                    // cuántas veces empezó a cargar la página   // estado que se muestra antes de que la página confirme   // elegir materia en Promedio: (semestre, fila)
    /** Al recrear la pantalla no quedan hojas ni paneles abiertos de antes. */
    fun reiniciar() { Elegir.reiniciar(); drawer = false; menu = null; foco = null; capa = false; malla = null; upd = ""; picker = null; horDet = null; listo = false; respaldo = false; ancla = null; opt.clear(); anuncio = false; anuncioEstado = ""; recargando = false; focoA = null; filtro = null; irSemN = 0; recorrido = -1 }
    /** Enfoca una materia como lo elegiste: en la malla (A) o en la hoja (B). */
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
    /** La portada es oscura: mientras se ve, los íconos del sistema van en claro. */
    fun barrasSistema(portada: Boolean)
    /** Apariencia: modo "noche", "dia" o "auto" (sigue al teléfono). */
    fun modo(m: String)
    /** Apariencia: una de las paletas de COLORES ("Nord" pide el video si aún no lo tienes). */
    fun color(c: String)
    /** Ya dejaste presionada una materia: la pista de la Malla no hace falta más. */
    fun pistaVista()
    /** Bienvenida: carga la carrera elegida (y la segunda, si es doble titulación). */
    fun elegirCarrera(k: String, segunda: String?)
    /** Cómo se ve la presión larga: "A" en la malla, "B" en una hoja. */
    fun presion(m: String)
    /** El recorrido terminó o se saltó. */
    fun recorridoListo()
}

// ---------- Diseño «Andén» ----------
@androidx.compose.runtime.Immutable data class Pal(val bg: Color, val surface: Color, val surface2: Color, val chip: Color, val border: Color, val text: Color, val dim: Color,
               val faint: Color, val ink: Color, val inkOn: Color, val live: Color, val late: Color, val alert: Color, val off: Color,
               val F: Color, val D: Color, val L: Color, val N: Color, val dock: Color, val dockEdge: Color, val scrim: Color, val sheet: Color,
               /** Acento de la cursiva de los títulos y del puntito de las etiquetas (como el verde de Semilleros UNAL). Sin definir = ink. */
               val acc: Color = Color.Unspecified,
               /** Lo encendido (materia aprobada, avance): un color liso o, si [luz], la luz verde de Mallas. */
               val apr: Color = ink, val aprOn: Color = inkOn, val luz: Boolean = false)
/** El acento que se usa de verdad: el propio de la paleta o, en Nord, su ink (azul escarcha). */
val Pal.acento: Color get() = if (acc != Color.Unspecified) acc else ink

/** El naranja cuando es letra: de día va hondo, para que se lea. */
val Pal.lateT: Color get() = if (Est.dark) late else Color(0xFF8F560D)
/** El verde cuando es letra: de día va hondo, para que se lea. */
val Pal.liveT: Color get() = if (Est.dark) live else Color(0xFF127044)
/** El fondo de una materia reprobada. */
val Pal.falla: Color get() = androidx.compose.ui.graphics.lerp(surface, alert, .13f)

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

/** Noche: casi negro con un hilo de verde; tarjetas un paso más claras. */
val Oscuro = Pal(bg = Color(0xFF070908), surface = Color(0xFF141715), surface2 = Color(0xFF222623), chip = Color(0xFF222623), border = Color(0x16FFFFFF), text = Color(0xFFF1F4EE), dim = Color(0xFFA5ADA5),
    faint = Color(0xFF8F978F), ink = Color(0xFFF1F4EE), inkOn = Color(0xFF070908), live = Color(0xFF4CCF7D), late = Color(0xFFF0A24A), alert = Color(0xFFFF8F84), off = Color(0xFF838B84),
    F = Color(0xFF8099F2), D = Color(0xFFEF7079), L = Color(0xFFE0AE45), N = Color(0xFF5CC0B6), dock = Color(0xF51B1F1C), dockEdge = Color(0x24FFFFFF), scrim = Color(0x99000000), sheet = Color(0xFF070908),
    acc = Verde.C, apr = Color(0xFF0F7A50), aprOn = Color.White)
/** Día: papel claro con puntos y tarjetas blancas. */
val Claro = Pal(bg = Color(0xFFF5F6F2), surface = Color.White, surface2 = Color(0xFFE8EBE4), chip = Color(0xFFE8EBE4), border = Color(0x13121512), text = Color(0xFF121512), dim = Color(0xFF565D56),
    faint = Color(0xFF606761), ink = Color(0xFF121512), inkOn = Color.White, live = Color(0xFF2FA65A), late = Color(0xFFD9821F), alert = Color(0xFFB0392F), off = Color(0xFF727972),
    F = Color(0xFF4767D6), D = Color(0xFFD44D57), L = Color(0xFFC98C14), N = Color(0xFF2C8C84), dock = Color(0xF7FFFFFF), dockEdge = Color(0x14121512), scrim = Color(0x6B0C0F0C), sheet = Color(0xFFF5F6F2),
    acc = Color(0xFF0B6E46), apr = Color(0xFF0F7F54), aprOn = Color.White)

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

@Composable fun Eyebrow(text: String, c: Color, modifier: Modifier = Modifier) = T(text.uppercase(), ts(12, 500, c, 0.6f, mono = true), modifier, 1)

// Resortes con un poco de rebote, como en iOS
val resorte = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
val resortePop = spring<Float>(dampingRatio = 0.7f, stiffness = 700f)

private val SUELTA = Mov.presionar   // fase 21: un resorte por intención
private val SUELTA2 = spring<Float>(dampingRatio = 0.75f, stiffness = 500f)

// ---------- Iconos (trazos de 24×24) ----------
private val iconCache = HashMap<String, ImageVector>()
fun icono(d: String, w: Float = 1.8f, lleno: Boolean = false): ImageVector = iconCache.getOrPut("$d|$w|$lleno") {
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).addPath(
        pathData = PathParser().parsePathString(d).toNodes(), fill = if (lleno) SolidColor(Color.Black) else null, stroke = SolidColor(Color.Black),
        strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
}
@Composable fun Ico(d: String, c: Color, size: Dp = 22.dp, w: Float = 1.8f, lleno: Boolean = false) =
    Image(rememberVectorPainter(icono(d, w, lleno)), null, Modifier.size(size), colorFilter = ColorFilter.tint(c))

object P {
    const val malla = "M4 6h4v4H4zM10 14h4v4h-4zM16 6h4v4h-4zM8 8h8M12 10v4"
    const val calc = "M8 3h8a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3zM8 7h8M8 12h2M14 12h2M8 16h2M14 16h2"
    const val agrup = "M6 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM15 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM6 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2zM15 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z"
    const val libre = "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM15.500 8.500l-2 5-5 2 2-5z"
    const val horario = "M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM4 10h16M9 3v4M15 3v4"
    const val info = "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM12 11v5M12 8h.01"
    const val buscar = "M18 11a7 7 0 1 1-14 0a7 7 0 1 1 14 0zM20 20l-3.5-3.5"
    const val reloj = "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM12 7v5l3 2"
    const val enlace = "M10 14a4 4 0 0 0 6 .4l3-3a4 4 0 0 0-5.700-5.700l-1.500 1.500M14 10a4 4 0 0 0-6-.4l-3 3a4 4 0 0 0 5.700 5.700l1.500-1.500"
    const val volver = "M4 5v5h5M4.600 10a8 8 0 1 1-.6 4"
    const val lapiz = "M4 20h4L19 9a2.100 2.100 0 0 0-4-4L4 16zM13.500 6.500l4 4"
    const val borrar = "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"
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
    const val lineas = "M21 5a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM9 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM21 19a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM8.6 13.5l6.800 4M15.400 6.500l-6.800 4"
    const val tres = "M6 12a.6 .6 0 1 1-1.200 0a.6 .6 0 1 1 1.200 0zM12.600 12a.6 .6 0 1 1-1.200 0a.6 .6 0 1 1 1.200 0zM19.200 12a.6 .6 0 1 1-1.200 0a.6 .6 0 1 1 1.200 0z"
    const val mas = "M12 5v14M5 12h14"
    const val maletin = "M6 7h12a2.500 2.500 0 0 1 2.500 2.500v7a2.500 2.500 0 0 1-2.500 2.500H6a2.500 2.500 0 0 1-2.500-2.500v-7A2.500 2.500 0 0 1 6 7zM9 7V5.500A1.500 1.500 0 0 1 10.500 4h3A1.500 1.500 0 0 1 15 5.500V7M3.500 12.500h17"
    const val libros = "M5 4v16M9 4v16M13 5l5 15"
    const val libro = "M12 6.500C10 5 7 4.500 3.500 4.700v13.500C7 18 10 18.500 12 20c2-1.500 5-2 8.500-1.800V4.700C17 4.500 14 5 12 6.500zM12 6.500V20"
    const val barras = "M5 20V11M12 20V4M19 20v-6"
    const val copiar = "M11 9h7a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM5 15a1.500 1.500 0 0 1-1-1.500V6a2 2 0 0 1 2-2h7.500A1.500 1.500 0 0 1 15 5"
    const val comparar = "M8 4v16M8 4L4.500 7.500M8 4l3.500 3.500M16 20V4M16 20l-3.500-3.500M16 20l3.500-3.500"
    const val persona = "M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0zM4.500 20.500a7.500 7.500 0 0 1 15 0"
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
    // Cambio de pestaña con fundido de paso: la anterior se va rápido y la nueva entra con un leve ascenso (sin doble imagen)
    // Fondo del tema detrás del cambio de pestaña: sin destello de otro color (p. ej. con Nord)
    val fondo = paleta().bg
    // Con la portada a la vista, la malla espera debajo, en su sitio: aparece mientras la luz se encoge
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (Portada.visible) ((Portada.p.floatValue - .12f) / .5f).coerceIn(0f, 1f) else 1f }.then(if (Est.legible) Modifier else Modifier.clearAndSetSemantics { }).veloTema(fondo)) {
    androidx.compose.animation.AnimatedContent(tab, Modifier.fillMaxSize(), transitionSpec = {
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

/** Lo que va en cursiva al lado del título de cada pestaña. */
private fun detalle(m: Malla, titulo: String): String = when (titulo) {
    "Mallas" -> creditosDe(m)
    "Promedio" -> "PAPA y PAPI"
    "Programa" -> "por agrupaciones"
    "Libre" -> m.lib?.items?.size?.takeIf { it > 0 }?.let { "$it asignaturas" } ?: "elección"
    "Horario" -> m.hor?.items?.sumOf { it.cred }?.let { "$it créditos" } ?: ""
    "Info" -> "y calendario"
    else -> ""
}

/** Lo que dice el signo: «Aprobada» y la materia. Se va solo a los 2,4 s. */
@Composable private fun Dicho(pal: Pal, modifier: Modifier = Modifier) {
    val d = Est.dice; var u by remember { mutableStateOf<Pair<String, String>?>(null) }
    if (d != null) u = d
    Column(modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }) { u?.let { TS(it.first, 20, pal.text, max = 1, md = false); T(it.second, ts(14, 400, pal.dim), max = 1) } }
}

/** El ícono de Mallas con la luz de la portada adentro: es lo que queda de ella al entrar. */
fun Modifier.icono(l: Fondo.Luces): Modifier = drawBehind {
    drawRect(l.a)
    drawRect(androidx.compose.ui.graphics.Brush.radialGradient(0f to l.c, .46f to androidx.compose.ui.graphics.lerp(l.b, l.c, .2f), 1f to l.b.copy(alpha = 0f), center = Offset(size.width / 2f, size.height * 1.16f), radius = size.height * .82f))
}

/** Marco común: el signo y el engranaje, la fecha, el título con su detalle y la carrera; al bajar queda una barra compacta. */
@Composable
fun Marco(m: Malla, a: Acciones, titulo: String, scroll: ScrollState = remember(titulo) { DESPLAZAMIENTOS.getOrPut(titulo) { ScrollState(0) } }, escalonar: Boolean = true, content: @Composable (ScrollState) -> Unit) {
    val pal = paleta()
    val density = LocalDensity.current
    val yf = { scroll.value / density.density }
    val nombre = if (titulo == "Mallas") "Tu malla" else titulo
    val compactaOn by remember(density) { derivedStateOf { (scroll.value / density.density - 56f) / 30f > 0.5f } }
    val hablando = Est.dice != null
    LaunchedEffect(Est.diceN) { if (Est.dice != null) { kotlinx.coroutines.delay(2400); Est.dice = null } }
    // Rebote de iOS al llegar arriba o abajo (en lugar del estirón de Android)
    val rebote = rememberRebote()
    Box(Modifier.fillMaxSize().nestedScroll(rebote).onSizeChanged { rebote.alto = it.height.toFloat() }) {
        androidx.compose.runtime.CompositionLocalProvider(LocalRebote provides rebote) {
        Column(Modifier.fillMaxSize().graphicsLayer { translationY = rebote.desplazamiento }.verticalScroll(scroll)) {
            Spacer(Modifier.height(Est.top + 12.dp))
            Column(Modifier.padding(horizontal = 20.dp).aparece(titulo, 0)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    // El signo vive aquí: en reposo está cortado; cuando pasa algo se cierra, abre los ojos y lo dice
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).icono(Fondo.luces),
                        contentAlignment = Alignment.Center) { SignoVivo(Color.White, 27.dp, hablando) }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        androidx.compose.animation.AnimatedVisibility(!hablando, enter = fadeIn(tween(200, delayMillis = 60)), exit = fadeOut(tween(110))) {
                            Row(Modifier.height(48.dp).clip(CircleShape).semantics { contentDescription = "Carrera: ${m.prog}. Cambiar de carrera o doble titulación"; role = Role.Button }.toque { a.js("openProgramas()") }.padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                T(m.prog, ts(16, 500, pal.text, -0.1f), Modifier.weight(1f, fill = false), max = 1)
                                Spacer(Modifier.width(4.dp)); Ico("M6 9l6 6 6-6", pal.dim, 16.dp, 2f)
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(hablando, enter = fadeIn(tween(200, delayMillis = 90)) + slideInVertically(SUELTA_I) { it / 3 }, exit = fadeOut(tween(110))) { Dicho(pal) }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.then(if (titulo == "Mallas") Modifier.guia("ajustes") else Modifier)) { Redondo(P.gear, pal, 48.dp, "Ajustes") { Est.drawer = true } }
                }
                Spacer(Modifier.height(14.dp))
                Eyebrow(fecha() + " · no oficial", pal.faint)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.then(if (titulo == "Mallas") Modifier.guia("frase") else Modifier).graphicsLayer { val sc = rebote.crece(this.density); scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }, verticalAlignment = Alignment.Bottom) {
                    TS(nombre, 46, pal.text, Modifier.alignByBaseline(), max = 1)
                    val det = detalle(m, titulo)
                    if (det.isNotBlank()) { Spacer(Modifier.width(9.dp))
                        if (titulo == "Mallas") Rueda(det, TextStyle(fontFamily = Serif, fontSize = 25.sp, color = pal.dim), Modifier.alignByBaseline())
                        else TS(det, 25, pal.dim, Modifier.weight(1f, fill = false).alignByBaseline(), max = 1, md = false) }
                }
                if (m.dt.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Segmentos(m.dt.map { it.i.toString() to it.t }, (m.dt.firstOrNull { it.on } ?: m.dt[0]).i.toString(), pal) { a.js("mallasNativo.dt($it)") }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (escalonar) Column(Modifier.fillMaxWidth().aparece(titulo, 1)) { content(scroll) } else content(scroll)
            Spacer(Modifier.height(Est.bottom + 150.dp))
        }
        }
        // Barra compacta: aparece al bajar y lo que pasa por debajo se desvanece
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = ((yf() - 56f) / 30f).coerceIn(0f, 1f) }) {
            Box(Modifier.fillMaxWidth().height(Est.top + 52.dp).background(pal.bg.copy(alpha = 0.97f)).padding(top = Est.top)) {
                if (compactaOn) {
                    Row(Modifier.align(Alignment.Center).padding(horizontal = 72.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hablando) { SignoVivo(pal.text, 24.dp, true); Spacer(Modifier.width(9.dp)); TS(Est.dice?.let { it.first + ", " + it.second } ?: "", 19, pal.text, max = 1, md = false) }
                        else TS(nombre, 22, pal.text, max = 1)
                    }
                    Box(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) { Redondo(P.gear, pal, 48.dp, "Ajustes") { Est.drawer = true } }
                }
            }
            Box(Modifier.fillMaxWidth().desvanece(pal.bg.copy(alpha = 0.97f), 18.dp))
        }
        if (!compactaOn) Column(Modifier.fillMaxWidth().graphicsLayer { alpha = (yf() / 12f).coerceIn(0f, 1f) }) {
            Box(Modifier.fillMaxWidth().height(Est.top).background(pal.bg))
            Box(Modifier.fillMaxWidth().desvanece(pal.bg, 14.dp))
        }
    }
}
private val SUELTA_I = spring(dampingRatio = 0.7f, stiffness = 420f, visibilityThreshold = IntOffset(1, 1))

@Composable
fun PantallaMalla(m: Malla, a: Acciones) {
    val pal = paleta()
    // El filtro de la leyenda dura mientras miras la Malla; el recorrido la muestra entera
    LaunchedEffect(Est.recorrido >= 0) { if (Est.recorrido >= 0) Est.filtro = null }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Est.filtro = null; Est.irSemN = 0 } }
    // La malla de fondo no se oscurece: la vista de conexiones va en la tarjeta que sube desde abajo
    val sinFoco = remember(m) { relaciones(m, null) }
    // Modo A (como antes): la presión larga resalta requisitos y lo que abre en la propia malla, que se atenúa
    val focoA = Est.focoA
    val relA = remember(m, focoA) { if (focoA != null && m.mats.containsKey(focoA)) relaciones(m, focoA) else sinFoco }
    Marco(m, a, "Mallas", escalonar = false) { scroll ->
        Column(Modifier.padding(horizontal = 20.dp).aparece("Mallas", 1)) { Avance(m, pal, a) }
        if (m.hint.isNotBlank() && Est.pista) T("Toca para aprobar. Mantén presionado para ver qué necesita y qué abre.", ts(14, 400, pal.faint, lh = 20f), Modifier.aparece("Mallas", 2).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp))
        Spacer(Modifier.height(18.dp))
        Box(Modifier.aparece("Mallas", 2)) { Cuadricula(m, pal, relA, a, scroll, irA = Est.foco ?: focoA) }
    }
}

@Composable fun Redondo(d: String, pal: Pal, size: Dp, desc: String, onTap: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(pal.surface).border(1.dp, pal.border, CircleShape).semantics { contentDescription = desc; role = Role.Button }.toque(onTap = onTap),
        contentAlignment = Alignment.Center) { Ico(d, pal.text, size * 0.48f) }
}

/** Barra con luz: lo avanzado va encendido y lo que falta queda en gris, separados por un respiro. */
@Composable fun BarraLuz(p: Float, pal: Pal, alto: Dp = 14.dp, color: Color? = null) {
    val v by animateFloatAsState(p.coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = 120f), label = "barra")
    Canvas(Modifier.fillMaxWidth().height(alto)) {
        val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2f); val sep = 5.dp.toPx()
        val lleno = if (v <= 0f) 0f else max(size.height * 0.9f, size.width * v)
        if (size.width - lleno - sep > size.height * 0.5f) drawRoundRect(pal.surface2, Offset(if (lleno > 0f) lleno + sep else 0f, 0f), androidx.compose.ui.geometry.Size(size.width - lleno - (if (lleno > 0f) sep else 0f), size.height), r)
        if (lleno > 0f) {
            drawRoundRect(color ?: pal.apr, Offset.Zero, androidx.compose.ui.geometry.Size(lleno, size.height), r)
        }
    }
}

/** El avance: la carrera en pequeño, los botones, las cuatro cifras y la leyenda que filtra, sin tarjetas alrededor. */
@Composable fun Avance(m: Malla, pal: Pal, a: Acciones) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val falta = Regex("(\\d+)\\s*/\\s*(\\d+)").find(m.total)?.let { (it.groupValues[2].toIntOrNull() ?: 0) - (it.groupValues[1].toIntOrNull() ?: 0) }
        if (m.pct > 0f && falta != null) T("Llevas ${pctTexto(m.pct)} de tu carrera. " + if (falta > 0) "Te faltan $falta créditos." else "Completaste los créditos del plan.", ts(15, 400, pal.dim, lh = 21f))
        CarreraEnPequeno(m, pal)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val corto = maxWidth < 352.dp
            val reinicia = m.acc.firstOrNull { sinEmoji(it.t).second.startsWith("Reiniciar") }
            val bot: List<@Composable () -> Unit> = m.acc.filter { it !== reinicia }.map { ac -> @Composable {
                val (ic0, t0) = sinEmoji(ac.t); val lineas = t0.startsWith("Líneas")
                val ic = if (lineas) P.lineas else if (t0 == "Planificar") P.libre else ic0
                // Planificar es lo principal: va lleno; las líneas se tiñen cuando están puestas
                val pri = t0 == "Planificar" || ac.on && !lineas; val c = if (pri) pal.inkOn else if (lineas && ac.on) pal.acento else pal.text
                Row(Modifier.height(48.dp).clip(CircleShape).background(if (pri) pal.ink else if (lineas && ac.on) androidx.compose.ui.graphics.lerp(pal.surface, pal.acento, .13f) else pal.surface)
                    .then(if (pri) Modifier else Modifier.border(1.dp, pal.border, CircleShape)).semantics { role = Role.Button; if (lineas) { selected = ac.on } }
                    .toque(ac.id) { Tacto.tic(); a.js("mallasNativo.accion('${ac.id}')") }.padding(start = 13.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (ic != null) { Ico(ic, c, 19.dp, 1.9f); Spacer(Modifier.width(7.dp)) }
                    T(if (lineas) (if (corto) "Líneas" else "Líneas entre materias") else t0, ts(15, 600, c, -0.2f), max = 1) } } }
            val mas: List<@Composable () -> Unit> = listOf({ MasOpciones(reinicia, pal, a) })
            FlujoFilas(bot + mas)
        }
        if (m.kpis.isNotEmpty()) Row(Modifier.fillMaxWidth().guia("kpis").padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            m.kpis.forEach { k -> Column(Modifier.weight(1f, fill = false).semantics(mergeDescendants = true) { contentDescription = "${k.l}: ${k.v}. ${k.s.replace("Calculadora", "Promedio")}" }) {
                Rueda(k.v, TextStyle(fontFamily = Serif, fontSize = 34.sp, color = pal.text, letterSpacing = (-0.6).sp))
                T(corta(k.l), ts(13, 600, pal.text, -0.1f), max = 1)
                T(pie(k), ts(12, 400, pal.dim), max = 1)
            } }
        }
        Row(Modifier.sangra(20.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 9.dp)) {
            listOf("locked" to ("Bloqueada" to pal.off), "partial" to ("Parcial" to pal.late), "ready" to ("Disponible" to pal.live), "failed" to ("Reprobada" to pal.alert), "ok" to ("Aprobada" to pal.apr)).forEach { (st, x) ->
                val on = Est.filtro == st
                Row(Modifier.height(44.dp).clip(CircleShape).background(if (on) pal.surface else Color.Transparent).border(1.dp, if (on) pal.border else Color.Transparent, CircleShape)
                    .semantics { role = Role.Button; selected = on; contentDescription = "Ver solo ${x.first.lowercase()}s" }.toque(st) { Tacto.tic(); Est.filtro = if (on) null else st }.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(x.second)); Spacer(Modifier.width(7.dp)); T(x.first, ts(14, if (on) 600 else 400, if (on) pal.text else pal.dim), max = 1)
                }
            }
        }
    }
}
/** Sale del margen de la página por los dos lados: lo que se desplaza de lado llega al borde de la pantalla. */
fun Modifier.sangra(margen: Dp): Modifier = layout { me, c -> val e = margen.roundToPx(); val p = me.measure(c.copy(minWidth = c.maxWidth + 2 * e, maxWidth = c.maxWidth + 2 * e)); layout(c.maxWidth, p.height) { p.place(-e, 0) } }

/** La carrera en pequeño: una columna por semestre y una rayita por materia, con el color de su estado. Tocar una lleva la malla a ese semestre. */
@Composable private fun CarreraEnPequeno(m: Malla, pal: Pal) {
    val de = Est.opt
    val alto = (m.sems.maxOfOrNull { s -> s.items.count { it is MatItem } } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth()) {
        m.sems.forEachIndexed { i, s ->
            val ms = s.items.mapNotNull { (it as? MatItem)?.m }; if (ms.isEmpty()) return@forEachIndexed
            val ap = ms.count { (de[it.id] ?: it.st) == "ok" }
            Canvas(Modifier.weight(1f).height((alto * 8 + 7).dp).clip(RoundedCornerShape(8.dp)).semantics { role = Role.Button; contentDescription = "Ir al ${s.t.lowercase()}: $ap de ${ms.size} aprobadas" }
                .toque(i) { Tacto.tic(); Est.focoA = null; Est.irSem = i; Est.irSemN++ }) {
                val h = 5.dp.toPx(); val x = 2.5f.dp.toPx(); val r = androidx.compose.ui.geometry.CornerRadius(h / 2f)
                ms.forEachIndexed { k, mt -> val c = when (de[mt.id] ?: mt.st) { "ok" -> pal.apr; "failed" -> pal.alert; "ready" -> androidx.compose.ui.graphics.lerp(pal.bg, pal.live, .48f); "partial" -> androidx.compose.ui.graphics.lerp(pal.bg, pal.late, .48f); else -> pal.chip }
                    drawRoundRect(c, Offset(x, 4.dp.toPx() + k * 8.dp.toPx()), androidx.compose.ui.geometry.Size(size.width - 2 * x, h), r) }
            }
        }
    }
}

/** «···»: lo que se usa poco. */
@Composable private fun MasOpciones(reinicia: Acc?, pal: Pal, a: Acciones) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(48.dp).clip(CircleShape).background(pal.surface).border(1.dp, pal.border, CircleShape).semantics { contentDescription = "Más opciones de la malla"; role = Role.Button }.toque { Tacto.tic(); abierto = true }, contentAlignment = Alignment.Center) { Ico(P.tres, pal.text, 22.dp, 2f) }
        if (abierto) androidx.compose.ui.window.Popup(Alignment.TopEnd, with(LocalDensity.current) { IntOffset(0, 56.dp.roundToPx()) }, { abierto = false }, androidx.compose.ui.window.PopupProperties(focusable = true)) {
            Column(Modifier.padding(6.dp).width(androidx.compose.foundation.layout.IntrinsicSize.Max).sombra(RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(pal.surface).border(1.dp, pal.border, RoundedCornerShape(24.dp)).padding(vertical = 6.dp)) {
                @Composable fun fila(ic: String, t: String, f: () -> Unit) = Row(Modifier.fillMaxWidth().height(50.dp).semantics { role = Role.Button }.toque(t) { abierto = false; f() }.padding(start = 18.dp, end = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico(ic, pal.text, 20.dp); Spacer(Modifier.width(12.dp)); T(t, ts(15, 500, pal.text, -0.1f), max = 1) }
                if (reinicia != null) fila(P.volver, "Reiniciar estado manual") { a.js("mallasNativo.accion('${reinicia.id}')") }
                val enHoja = Est.presionModo != "A"
                fila(P.lineas, if (enHoja) "Ver conexiones en la malla" else "Ver conexiones en una hoja") { Tacto.confirmar(); a.presion(if (enHoja) "A" else "B"); Est.pista = true }
                fila(P.recorrido, "Ver recorrido otra vez") { Est.recorrido = 0 }
            }
        }
    }
}
private fun pie(k: Kpi) = Regex("^de \\d+").find(k.s)?.value ?: when { k.l.startsWith("Disponibles") -> "para inscribir"; k.l.contains("PAP") -> "tus notas"; else -> k.s.substringBefore(" en ").substringBefore(" del ") }
private fun corta(l: String) = when { l.startsWith("Materias") -> "Aprobadas"; l.startsWith("Disponibles") -> "Disponibles"; l.contains("isciplinar") -> "Disciplinares"; else -> l }

/** Quita el emoji del principio de un texto de la página y dice qué ícono de trazo le corresponde. */
fun sinEmoji(t: String): Pair<String?, String> {
    val s = t.trim(); val i = s.indexOfFirst { it.isLetterOrDigit() || it == '¿' || it == '¡' || it == '«' || it == '(' || it == '+' }
    if (i <= 0) return null to s
    val e = s.substring(0, i)
    val ic = when {
        "✅" in e || "✔" in e || "✓" in e -> P.check; "❌" in e || "✖" in e || "✕" in e -> P.cerrar; "⏳" in e || "⌛" in e -> P.reloj
        "\uD83D\uDD17" in e -> P.enlace; "\uD83D\uDCCC" in e -> P.novedades; "\uD83E\uDDED" in e -> P.recorrido; "\uD83D\uDD04" in e || "↺" in e || "♻" in e -> P.volver
        "\uD83D\uDCCA" in e || "\uD83D\uDC65" in e || "\uD83C\uDFAB" in e -> P.agrup; "✏" in e || "\uD83D\uDCDD" in e -> P.lapiz; "\uD83D\uDDD1" in e -> P.borrar; "\uD83D\uDCC5" in e || "\uD83D\uDCC6" in e -> P.horario
        "\uD83D\uDCAC" in e || "⭐" in e -> P.comentarios; "\uD83D\uDD0D" in e || "\uD83D\uDD0E" in e -> P.buscar; "\uD83C\uDFAF" in e -> P.libre; "ℹ" in e || "\uD83D\uDCD6" in e -> P.info
        else -> null }
    return ic to s.substring(i)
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

val ANCHO_SEM = 168.dp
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
    var deQuien by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(m.prog) }     // otra carrera empieza en su primer semestre
    LaunchedEffect(m.prog) { if (deQuien != m.prog) { deQuien = m.prog; Est.filtro = null; hs.scrollTo(0) } }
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
    // «La carrera en pequeño» lleva la malla a su semestre
    LaunchedEffect(Est.irSemN) {
        if (Est.irSemN == 0) return@LaunchedEffect
        // Si la malla quedó abajo, también se sube a la vista
        raiz?.takeIf { it.isAttached }?.let { val y = it.boundsInWindow().top; val h = vista.height; if (y > h * .5f) launch { vs.animateScrollBy(y - h * .2f, spring(dampingRatio = 0.92f, stiffness = 240f)) } }
        hs.animateScrollTo((Est.irSem * (ANCHO_SEM.value + 12f) * vista.resources.displayMetrics.density).roundToInt().coerceIn(0, hs.maxValue), spring(dampingRatio = 0.92f, stiffness = 240f))
        Est.irSemN = 0   // cumplido: al volver a la Malla no se repite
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
                            // Siempre desde la materia: hacia atrás a su requisito, hacia adelante a lo que abre (como en la hoja).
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
        .padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        m.sems.forEach { s ->
            Column(Modifier.width(ANCHO_SEM), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TS(cursivaFinal(s.t), 25, pal.text, Modifier.weight(1f), max = 1)
                    if (s.cr.isNotBlank()) Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 7.dp, vertical = 5.dp)) { T(s.cr.uppercase(), ts(12, 500, pal.dim, 0.4f, true), max = 1) }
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
                                            Tacto.confirmar(); Frecuencia.pulso(vista, 500); Est.decir("Aprobada", mt.n) }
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
    val fondo by animateColorAsState(when (m.st) { "failed" -> pal.falla; "locked" -> pal.surface.copy(alpha = if (foco > 0) 1f else .4f); else -> pal.surface }, tween(220), label = "fondo")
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
    val borde = when { foco == 2 -> pal.late; foco == 3 -> pal.text; foco == 1 -> pal.text.copy(alpha = 0.6f); ok -> Color.White.copy(alpha = 0.10f)
        m.st == "failed" -> pal.alert.copy(alpha = 0.55f); else -> pal.border }
    val atenuada = foco == -1
    val alfa by animateFloatAsState(when { atenuada -> 0.18f; foco > 0 -> 1f; Est.filtro != null && Est.filtro != m.st -> 0.24f; else -> 1f }, tween(300), label = "alfa")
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
            if (tinta.value >= 0.999f) encendido(pal)
        }.border(if (foco > 0) 1.5.dp else 1.dp, borde, forma)) {
        CuerpoTarjeta(m, k, pal, lleno)
        // Mientras la tinta crece, encima va la tarjeta ya aprobada recortada al círculo: cada letra se lee sobre su propio fondo
        if (animando) Box(Modifier.matchParentSize().clearAndSetSemantics { }.drawWithContent {
            val t = tinta.value
            val o = if (origen.isSpecified) origen else center
            val r = maxOf(o.getDistance(), (o - Offset(size.width, 0f)).getDistance(), (o - Offset(0f, size.height)).getDistance(), (o - Offset(size.width, size.height)).getDistance())
            corte.reset(); corte.addOval(androidx.compose.ui.geometry.Rect(o, r * t))
            clipPath(corte) { encendido(pal); this@drawWithContent.drawContent() }
        }) {
            CuerpoTarjeta(m, k, pal, true)
            Box(Modifier.align(Alignment.TopEnd).size(48.dp), contentAlignment = Alignment.Center) { Puntos(pal.aprOn.copy(alpha = 0.7f)) }
        }
        if (foco == 2 || foco == 3) Box(Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-1).dp).clip(CircleShape).background(if (foco == 2) pal.late else pal.text)
            .padding(horizontal = 8.dp, vertical = 2.dp)) { T(if (foco == 2) "REQUISITO" else "ABRE", ts(12, 600, if (foco == 2) Color(0xFF1A1206) else pal.bg, 0.2f, true)) }
        Box(Modifier.align(Alignment.TopEnd).size(48.dp).clip(CircleShape).semantics { contentDescription = "Más opciones de ${m.n}"; role = Role.Button }
            .toque(onTap = onMenu), contentAlignment = Alignment.Center) {
            Puntos(if (lleno) pal.aprOn.copy(alpha = 0.7f) else pal.faint)
        }
    }
}

/** Lo de adentro de una tarjeta, en colores de aprobada ([okC]) o de su estado. */
@Composable
private fun CuerpoTarjeta(m: Mat, k: Color, pal: Pal, okC: Boolean) {
    val texto = when { okC -> pal.aprOn; m.st == "locked" -> pal.faint; m.st == "partial" -> pal.dim; else -> pal.text }
    val punto = when { okC -> pal.aprOn; else -> when (m.st) { "ok", "ready" -> pal.live; "partial" -> pal.late; "failed" -> pal.alert; else -> pal.off } }
    Column(Modifier.heightIn(min = 84.dp).padding(start = 13.dp, end = 36.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.Top) {
            Marca(m.k, if (okC) pal.aprOn else if (m.st == "locked") k.copy(alpha = .55f) else k, Modifier.padding(top = 4.dp))
            Spacer(Modifier.width(7.dp))
            T(m.n, ts(15, 600, texto, -0.2f, lh = 19f).silabas(), max = 4)
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(punto))
            Spacer(Modifier.width(6.dp))
            T(if (m.c == 1) "1 CRÉDITO" else "${m.c} CRÉDITOS", ts(12, 500, if (okC) texto else if (m.st == "failed") pal.alert else pal.dim, 0.5f, true), max = 1)
        }
        if (m.st == "failed" && !okC) T("REPROBADA", ts(12, 600, pal.alert, 0.5f, true), Modifier.padding(top = 3.dp), max = 1)
        if (m.lib.isNotBlank()) Box(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(if (okC) texto.copy(alpha = 0.14f) else pal.chip).padding(horizontal = 8.dp, vertical = 5.dp)) {
            T(m.lib, ts(14, 500, if (okC) texto else pal.dim), max = 2)
        }
    }
}

@Composable private fun Puntos(c: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { Box(Modifier.size(3.dp).clip(CircleShape).background(c)) } }
}

val FORMA_TARJETA = RoundedCornerShape(20.dp)
val FORMA_HOJA = RoundedCornerShape(28.dp)
val FORMA_GRUPO = RoundedCornerShape(26.dp)
/** Paneles de 22 dp: con 16 dp de margen, lo de adentro (chips de 13 dp de alto medio) queda concéntrico. */
val FORMA_PANEL = RoundedCornerShape(26.dp)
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
    val oculto = m == null || !Est.listo || Est.drawer || Est.respaldo || Est.anuncio || Est.picker != null || Est.horDet != null || Est.capa || Est.foco != null || Est.focoA != null || Est.kb || m?.landing == true || Est.menu != null || Est.bienvenida || Elegir.tapa
    val enPortada = Portada.visible
    // La portada se retira cuando algo pide la pantalla (una ventana de la página, el recorrido, una pestaña)
    LaunchedEffect(Est.capa, Est.recorrido, Est.tab, Est.bienvenida, Est.focoA) { if (Portada.visible && Est.listo && (Est.capa || Est.recorrido >= 0 || Est.tab != "malla" || Est.focoA != null)) Portada.entrar() }
    LaunchedEffect(enPortada) { a.barrasSistema(enPortada) }
    // Sobre la portada, que siempre es oscura, la barra va en su versión oscura
    val palB = if (enPortada) Oscuro.copy(dock = Color(0xE61B2A23)) else pal
    Box(Modifier.fillMaxSize()) {
        PortadaVista(m)
        // Mini barra y barra de pestañas
        AnimatedVisibility(!oculto, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut()) {
            // La barra recibe la hoja que cae: al cerrarla con el dedo se hunde un pelo y rebota una vez (idea de Convx, reescrita)
            val caida = remember { Animatable(0f) }
            LaunchedEffect(Est.aterriza) { if (Est.aterriza > 0 && !Est.reducido) { kotlinx.coroutines.delay(150); caida.snapTo(0f); caida.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 140f), initialVelocity = 55f) } }
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = Est.bottom + 12.dp).graphicsLayer {
                val c = caida.value.coerceAtLeast(0f); translationY = c * this.density; scaleY = 1f - 0.01f * c
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val px = m?.prox
                if (px != null && Est.tab != "horario") MiniBarra(px, palB) { Portada.entrar(); a.ir("horario") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BarraTabs(palB, Modifier.weight(1f).guia("barra")) { Portada.entrar(); a.ir(it) }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.guia("lupa").size(ALTO_BARRA).sombra(CircleShape).clip(CircleShape).background(palB.dock).filoDock(CircleShape, palB)
                        .semantics { contentDescription = "Buscar materia, pestaña o acción"; role = Role.Button }
                        .toque { Tacto.tic(); a.js("mallasNativo.buscar()") }, contentAlignment = Alignment.Center) { Ico(P.buscar, palB.text, 23.dp, 2f) }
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
        ElegirCapa(pal, a)
        if (Est.recargando) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
            var ver by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(if (Elegir.elegida != null) 1600 else 250); ver = true }
            AnimatedVisibility(ver, Modifier.align(Alignment.Center), enter = fadeIn(tween(200)) + androidx.compose.animation.scaleIn(tween(220), initialScale = 0.94f)) {
                Row(Modifier.sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Orbita(pal.text, Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                    T("Cambiando de malla…", ts(15, 600, pal.text))
                }
            }
        }
        Ajustes(pal, a)
        Aviso(pal, oculto)
        Recorrido(pal, a)
        Bienvenida(pal, a)
    }
}

/**
 * La barra: una píldora de vidrio donde la pestaña elegida muestra su palabra y las demás solo su ícono. Al cambiar,
 * la píldora viaja y se estira hasta la palabra nueva. Solo se vuelve a medir la barra; nada más se recompone.
 */
@Composable
fun BarraTabs(pal: Pal, modifier: Modifier, ir: (String) -> Unit) {
    val actual = Est.tab
    val idx = TABS.indexOfFirst { it.first == actual }.coerceAtLeast(0)
    val pesos = remember { List(TABS.size) { Animatable(if (it == idx) 1f else 0f) } }
    LaunchedEffect(idx) { pesos.forEachIndexed { i, p -> val meta = if (i == idx) 1f else 0f
        if (p.targetValue != meta || p.value != meta) launch { if (Est.reducido) p.snapTo(meta) else p.animateTo(meta, if (meta == 1f) spring(dampingRatio = 0.74f, stiffness = 430f) else spring(dampingRatio = 1f, stiffness = 520f)) } } }
    PideFrecuencia(idx, 600)
    // Con letra muy grande, la palabra no se corta: la barra la limita a 1,15×
    val base = LocalDensity.current
    val dens = remember(base) { androidx.compose.ui.unit.Density(base.density, min(base.fontScale, 1.15f)) }
    val pildora = remember { floatArrayOf(0f, 0f) }
    val relleno = pal.ink; val anchos = remember { FloatArray(TABS.size) }
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides dens) {
    androidx.compose.ui.layout.Layout(modifier = modifier.height(ALTO_BARRA).sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal).padding(5.dp).drawBehind {
        pesos.forEach { it.value }   // la píldora sigue a los anchos mientras cambian
        drawRoundRect(relleno, Offset(pildora[0], 0f), androidx.compose.ui.geometry.Size(pildora[1], size.height), androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
    }, content = {
        TABS.forEachIndexed { i, (id, nombre) ->
            val on = id == actual
            Box(Modifier.fillMaxHeight().clip(CircleShape).semantics { contentDescription = nombre; role = Role.Tab; selected = on }.toque(id) { if (id != Est.tab) Tacto.tic(); ir(id) }, contentAlignment = Alignment.Center) {
                // El ícono se corre a la izquierda y la palabra sale a su lado, en la píldora de tinta
                val corre = 27.dp
                Box(Modifier.graphicsLayer { translationX = -anchos[i] / 2f * pesos[i].value.coerceIn(0f, 1f) - 3.5f.dp.toPx() * pesos[i].value.coerceIn(0f, 1f) }) {
                    Box(Modifier.graphicsLayer { alpha = 1f - pesos[i].value.coerceIn(0f, 1f) }) { Ico(TAB_ICON[id] ?: P.malla, pal.text, 22.dp, 1.8f) }
                    Box(Modifier.graphicsLayer { alpha = pesos[i].value.coerceIn(0f, 1f) }) { Ico(TAB_ICON[id] ?: P.malla, pal.inkOn, 22.dp, 1.8f) }
                }
                BasicText(nombre, Modifier.graphicsLayer { val v = pesos[i].value.coerceIn(0f, 1f); alpha = ((v - 0.35f) / 0.65f).coerceIn(0f, 1f); translationX = (corre.toPx() / 2f) * v - 10.dp.toPx() * (1f - v) }.layout { me, _ -> val p = me.measure(androidx.compose.ui.unit.Constraints()); anchos[i] = p.width.toFloat(); layout(p.width, p.height) { p.place(0, 0) } },
                    ts(14, 600, pal.inkOn, -0.2f), maxLines = 1, softWrap = false)
            }
        }
    }) { ms, c ->
        val h = c.maxHeight; val n = ms.size
        // La elegida mide su ícono, su palabra y el aire de los lados; las otras se reparten lo que queda
        val palabra = 54.dp.roundToPx()
        val w = IntArray(n); var libre = c.maxWidth.toFloat(); val v = FloatArray(n) { pesos[it].value.coerceIn(0f, 1.15f) }
        val anchoTxt = FloatArray(n) { ms[it].maxIntrinsicWidth(h) + palabra.toFloat() }
        val chico = ((c.maxWidth - anchoTxt[idx]) / (n - 1)).coerceAtLeast(30.dp.toPx())
        var suma = 0f; val f = FloatArray(n) { val x = chico + (max(anchoTxt[it], chico) - chico) * v[it]; suma += x; x }
        val k = libre / suma; var x = 0f
        for (i in 0 until n) { w[i] = (f[i] * k).roundToInt() }
        val ps = ms.mapIndexed { i, m -> m.measure(androidx.compose.ui.unit.Constraints.fixed(w[i], h)) }
        // La píldora va en el centro de masa de los pesos: se desliza de una a otra
        var sx = 0f; var sw = 0f; var sv = 0f; var ac = 0f
        for (i in 0 until n) { val q = v[i].coerceIn(0f, 1f); sx += ac * q; sw += w[i] * q; sv += q; ac += w[i] }
        if (sv > 0f) { pildora[0] = sx / sv; pildora[1] = sw / sv }
        layout(c.maxWidth, h) { x = 0f; ps.forEachIndexed { i, p -> p.place(x.roundToInt(), 0); x += w[i] } }
    }
    }
}
val ALTO_BARRA = 56.dp

/** Mini barra: lo que sigue, en una frase («Cálculo Diferencial, mañana a las 7»). Abre el horario. */
@Composable
fun MiniBarra(p: Prox, pal: Pal, onTap: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp).sombra(CircleShape).clip(CircleShape).background(pal.dock).filoDock(CircleShape, pal)
        .semantics { contentDescription = "Próxima clase: ${p.nombre}, ${p.cuando}, ${p.hora}. Abre el horario"; role = Role.Button }
        .toque(onTap = onTap).padding(start = 20.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (p.cls == "now" || p.cls == "soon") { Box(Modifier.size(9.dp).clip(CircleShape).background(if (p.cls == "now") pal.live else pal.late)); Spacer(Modifier.width(9.dp)) }
        // Si no cabe, se recorta el nombre: la hora y el salón siempre se leen
        BoxWithConstraints(Modifier.weight(1f)) { val tope = maxWidth * 0.68f; Row(verticalAlignment = Alignment.CenterVertically) {
            TS(p.nombre, 19, pal.text, Modifier.weight(1f), max = 1, md = false); Spacer(Modifier.width(10.dp))
            T(fraseClase(p).replaceFirstChar { it.uppercase() }, ts(14, 400, pal.dim, -0.1f), Modifier.widthIn(max = tope), max = 1)
        } }
        Spacer(Modifier.width(10.dp)); Ico(P.horario, pal.text, 22.dp)
    }
}
/** «Mañana · 404» y «07:00» → «mañana a las 7». */
fun fraseClase(p: Prox): String {
    val c = p.cuando.substringBefore(" · ").trim().replaceFirstChar { it.lowercase() }
    val salon = p.cuando.substringAfterLast(" · ", "").trim().substringBefore(", ").let { if (it.isBlank() || it.startsWith("hasta")) "" else if (it[0].isDigit()) ", salón $it" else ", $it" }
    val h = p.hora.substringBefore(':').toIntOrNull(); val mm = p.hora.substringAfter(':', "00")
    val h12 = h?.let { ((it + 11) % 12 + 1).toString() + if (mm != "00") ":$mm" else "" }
    return when { p.cls == "now" -> "ahora" + (Regex("hasta [0-9:]+").find(p.cuando)?.value?.let { " $it" } ?: "") + salon; p.cls == "soon" -> c + salon; h12 == null -> c + salon; else -> "$c a la${if ((h + 11) % 12 + 1 == 1) "" else "s"} $h12$salon" }
}

/** La flecha se corre 3 dp hacia adelante mientras presionas (como «Ver todo el catálogo →» en Semilleros); se lee al dibujar. */
@Composable fun FlechaQueAvanza(presionado: Boolean, content: @Composable () -> Unit) {
    val dx = animateFloatAsState(if (presionado && !Est.reducido) 1f else 0f, if (presionado) tween(130, easing = SALIDA) else SUELTA, label = "flecha")
    Box(Modifier.graphicsLayer { translationX = dx.value * 3.dp.toPx() }) { content() }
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
    // Sube desde abajo, de borde a borde, y se baja con el dedo
    HojaAbajo(mt != null, pal, { Est.foco = null }) {
        if (mostrar != null && m != null && rel != null) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(end = 56.dp)) {
                    Eyebrow("Conexiones", pal.faint)
                    Spacer(Modifier.height(4.dp))
                    TS(mostrar.n, 28, pal.text, max = 2, md = false)
                }
                Box(Modifier.align(Alignment.TopEnd)) { Redondo(P.cerrar, pal, 48.dp, "Cerrar") { Est.foco = null } }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val nq = rel.req.size; val na = rel.abre.size
                Pastilla(if (nq > 0) "Necesita $nq" else "Sin requisitos", pal.late, pal)
                Pastilla(if (na > 0) "Abre $na" else "No abre otras", pal.text, pal)
                Row(Modifier.clip(CircleShape).background(pal.chip).semantics { role = Role.Button }.toque("mas") { Est.foco = null; a.js("mallasNativo.menu(${JSONObject.quote(mostrar.id)})") }.padding(horizontal = 12.dp, vertical = 7.dp)) { T("Cupos y más", ts(14, 500, pal.text), max = 1) }
            }
            Spacer(Modifier.height(14.dp))
            VistaConexiones(m, rel, pal, a)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(pal.ink).toque("listo") { Est.foco = null },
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
    val alto = (LocalView.current.height / LocalDensity.current.density * 0.42f).dp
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
    Box(Modifier.fillMaxWidth().heightIn(max = alto).clip(RoundedCornerShape(22.dp))) {
        Row(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).onPlaced { raiz = it }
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
            }.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            // Tres columnas que siempre caben: lo que necesita, la materia y lo que abre
            val sem = remember(cols) { HashMap<String, String>().apply { cols.forEach { (t, ms) -> ms.forEach { put(it.id, t) } } } }
            listOf(rel.req.toList(), listOfNotNull(rel.foco), rel.abre.toList()).map { g -> g.sortedBy { colDe[it] ?: 0 }.mapNotNull { m.mats[it] } }.filter { it.isNotEmpty() }.forEach { ms ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ms.forEach { mt ->
                        key(mt.id) {
                            val estado = when (mt.id) { rel.foco -> 1; in rel.req -> 2; else -> 3 }
                            // Las otras tarjetas aparecen cuando la línea va llegando (fundido y 0.96 → 1)
                            val ret = if (estado == 1) -1f else retraso(mt.id) + 120f
                            // Se mide por fuera de la escala de aparición: las líneas apuntan a la tarjeta ya asentada
                            TarjetaMini(mt, sem[mt.id] ?: "", pal, estado, Modifier.onPlaced { c ->
                                    val r = raiz ?: return@onPlaced
                                    if (c.isAttached && r.isAttached) { val b = r.localBoundingBoxOf(c); if (cajas[mt.id] != b) { cajas[mt.id] = b; tick++ } } }
                                .graphicsLayer {
                                    if (ret >= 0f) { val q = tramo(avance.value * TRAZO_MS, ret, 260f); alpha = q; scaleX = 0.96f + 0.04f * q; scaleY = scaleX }
                                },
                                onTap = { if (mt.id != rel.foco) Est.foco = mt.id },   // tocar otra muestra sus conexiones
                                onLong = { Est.foco = null; a.js("mallasNativo.menu(${JSONObject.quote(mt.id)})") })
                        }
                    }
                }
            }
        }
    }
}

/** Si una palabra no cabe, se parte por sílabas y con guion. */
fun TextStyle.silabas() = copy(hyphens = androidx.compose.ui.text.style.Hyphens.Auto, lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph, localeList = androidx.compose.ui.text.intl.LocaleList("es"))

/** Una materia en la hoja de conexiones: nombre, semestre y qué es para la que tocaste. Mantenerla presionada abre su menú. */
@Composable
private fun TarjetaMini(m0: Mat, sem: String, pal: Pal, que: Int, modifier: Modifier, onTap: () -> Unit, onLong: () -> Unit) {
    val st = Est.opt[m0.id] ?: m0.st; val ok = st == "ok"; val forma = RoundedCornerShape(17.dp)
    val texto = if (ok) pal.aprOn else pal.text
    Box(modifier.fillMaxWidth().padding(top = 10.dp).semantics { contentDescription = "${m0.n}, $sem, " + when (que) { 1 -> "la que tocaste"; 2 -> "la necesita"; else -> "la abre" } + if (ok) ", aprobada" else "" }) {
        Column(Modifier.fillMaxWidth().toque(m0.id, onLong = onLong, onTap = onTap).clip(forma).background(if (ok) pal.apr else if (st == "failed") pal.falla else pal.surface)
            .border(1.5.dp, when (que) { 1 -> pal.text; 2 -> pal.late; else -> pal.text.copy(alpha = .45f) }, forma).padding(start = 11.dp, end = 8.dp, top = 15.dp, bottom = 10.dp)) {
            BasicText(m0.n, Modifier, ts(13, 600, texto, -0.2f, lh = 16.5f).silabas(), maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(7.dp))
            T(sem.uppercase(), ts(11, 500, if (ok) texto else pal.dim, 0f, true), max = 1)
        }
        if (que != 1) Box(Modifier.offset(x = 9.dp, y = (-10).dp).clip(CircleShape).background(if (que == 2) pal.late else pal.text).padding(horizontal = 8.dp, vertical = 2.dp)) { T(if (que == 2) "Necesita" else "Abre", ts(11, 600, if (que == 2) Color(0xFF1A0D00) else pal.bg), max = 1) }
    }
}

/** Una línea de la hoja de conexiones: su trazo entero, cómo medirlo, el tramo visible y desde dónde sale. */
class Trazo(val path: Path, val pm: androidx.compose.ui.graphics.PathMeasure, val len: Float, val col: Color, val dash: Boolean,
            val desde: Offset, val hasta: Offset, val retraso: Float) { val parcial = Path() }

@Composable fun Pastilla(t: String, punto: Color, pal: Pal) {
    Row(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(punto)); Spacer(Modifier.width(7.dp)); T(t, ts(14, 500, pal.dim), max = 1)
    }
}

@Composable
fun HojaMenu(pal: Pal, a: Acciones) {
    val mn = Est.menu
    var ultimo by remember { mutableStateOf<Menu?>(null) }
    if (mn != null) ultimo = mn
    val mostrar = ultimo
    HojaBase(mn != null, pal, { Est.menu = null; a.js("mallasNativo.cerrarMenu()") }, ancho = 308.dp) {
        if (mostrar != null) {
            Eyebrow("Materia", pal.faint)
            Spacer(Modifier.height(4.dp))
            TS(mostrar.n, 26, pal.text, max = 3, md = false)
            Spacer(Modifier.height(10.dp))
            // Las filas llegan casi al borde del panel, como en un menú: 8 dp de margen y esquinas de 12
            Column(Modifier.layout { me, c -> val x = 12.dp.roundToPx(); val p = me.measure(c.copy(minWidth = c.maxWidth + 2 * x, maxWidth = c.maxWidth + 2 * x)); layout(c.maxWidth, p.height) { p.place(-x, 0) } }) {
                mostrar.items.forEach { it ->
                    when (it.t) {
                        "sep" -> Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(1.dp).background(pal.border))
                        "note" -> T(sinEmoji(it.l).second, ts(14, 400, pal.dim, lh = 19f), Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        else -> { val (ic, t) = sinEmoji(it.l)
                            Row(Modifier.fillMaxWidth().height(48.dp).alpha(if (it.off) 0.5f else 1f).clip(RoundedCornerShape(12.dp)).background(if (it.on) pal.chip else Color.Transparent)
                                .semantics { role = Role.Button; selected = it.on; if (it.off) stateDescription = "Aún no disponible" }.toque(it.i) { Tacto.tic(); Est.menu = null; a.js("mallasNativo.elegir(${it.i})") }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { if (ic != null) Ico(ic, pal.text, 19.dp, 1.9f) }
                                Spacer(Modifier.width(12.dp))
                                T(t, ts(16, 500, pal.text, -0.15f), Modifier.weight(1f), max = 1)
                                if (it.on) CheckTrazado(pal.text, 18.dp, 2.2f, retraso = 160L)
                            } }
                    }
                }
            }
        }
    }
}

// ---------- Ajustes: pantalla completa que nace del engranaje y vuelve a él ----------
@Composable
fun Ajustes(pal: Pal, a: Acciones) {
    PantallaDe(Est.drawer, pal, { Est.drawer = false }) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = Est.top + 12.dp, bottom = Est.bottom + 28.dp)) {
                Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Mallas ${Est.version} · no oficial", pal.faint, Modifier.weight(1f))
                    Redondo(P.cerrar, pal, 48.dp, "Cerrar ajustes") { Est.drawer = false }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { TS("Ajustes", 46, pal.text, Modifier.weight(1f)); Signo(pal.text, 38.dp) }
                Grupo("Apariencia", pal) { Apariencia(pal, a) }
                Grupo("Tu carrera", pal) {
                    Fila(P.carrera, "Cambiar de carrera", null, pal, sub = Est.malla?.prog) { Est.drawer = false; a.js("mallasNativo.ajuste('carrera')") }
                    Raya(pal); Fila(P.respaldo, "Respaldo de tu avance", null, pal, sub = "Guárdalo o recupéralo") { Est.drawer = false; Est.respaldo = true }
                    Raya(pal); PresionAjuste(pal, a); Raya(pal)
                    Fila(P.recorrido, "Ver recorrido otra vez", null, pal, sub = "Los pasos cortos del principio") { Est.drawer = false; a.ir("malla"); Est.recorrido = 0 }
                }
                Grupo("Mallas", pal) {
                    Fila(P.novedades, "Novedades", null, pal, sub = "Lo que cambió en cada versión") { Est.drawer = false; a.js("mallasNativo.ajuste('novedades')") }
                    Raya(pal); Fila(P.comentarios, "Comentarios", null, pal, sub = "Me llegan solo a mí") { Est.drawer = false; a.js("mallasNativo.ajuste('comentarios')") }
                    Raya(pal); Fila(P.cafe, "Invítame un café", null, pal) { Est.drawer = false; a.js("mallasNativo.ajuste('cafe')") }
                    // La versión va como valor de esta fila (ya no tiene fila propia)
                    Raya(pal)
                    Fila(P.upd, "Buscar actualizaciones", Est.upd.ifBlank { Est.version.ifBlank { null } }, pal, false) { a.buscarActualizacion() }
                }
                Spacer(Modifier.height(20.dp))
                T("Mallas no es oficial: la hace un estudiante para estudiantes. Es gratis e independiente e incluye un video opcional a cambio de un tema. No es un sitio de la Universidad Nacional de Colombia. Tu avance se guarda en este teléfono.",
                    ts(14, 400, pal.dim, lh = 20f), Modifier.padding(horizontal = 4.dp))
            }
            Column(Modifier.fillMaxWidth()) { Box(Modifier.fillMaxWidth().height(Est.top).background(pal.bg)); Box(Modifier.fillMaxWidth().desvanece(pal.bg, 12.dp)) }
        }
    }
}
@Composable fun Raya(pal: Pal) { Box(Modifier.fillMaxWidth().padding(start = 70.dp).height(1.dp).background(pal.border)) }

/** Paletas de la página que tienen sentido en la app (la de modo noche y la de modo día). «Original» era igual a Blanco y negro. */
val COLORES = listOf(
    Triple("Luz verde", Color(0xFF0F8558), Color(0xFF0C7D52)),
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
    val color = if (Est.nord) "Nord" else (ap?.color?.ifBlank { null } ?: "Luz verde")
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icono(P.tema, pal)
            Spacer(Modifier.width(14.dp))
            T("Modo", ts(16, 600, pal.text, -0.2f))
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
            Icono(P.estilo, pal)
            Spacer(Modifier.width(14.dp))
            T("Color", ts(16, 600, pal.text, -0.2f), Modifier.weight(1f))
            if (!Est.nordOk) T("Nord con un video", ts(14, 400, pal.faint), max = 1)
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        COLORES.forEach { (n, noche, dia) -> Muestra(if (Est.dark) noche else dia, n, n == color, pal, bloqueada = n == "Nord" && !Est.nordOk) { Tacto.tic(); a.color(n) } }
    }
    Box(Modifier.fillMaxWidth().padding(start = 70.dp).height(1.dp).background(pal.border))
    Fila(P.volver, "Restablecer colores", null, pal, false) { a.color("Luz verde") }
}

@Composable fun Segmentos(ops: List<Pair<String, String>>, sel: String, pal: Pal, serif: Boolean = false, onSel: (String) -> Unit) {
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
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                .semantics { role = Role.RadioButton; selected = on }.toque(id) { if (id != sel) Tacto.tic(); onSel(id) }, contentAlignment = Alignment.Center) {
                if (serif) TS(t, 20, col, max = 1) else T(t, ts(14, if (on) 600 else 500, col), max = 1)
            }
        }
    }
}

@Composable fun Muestra(c: Color, nombre: String, on: Boolean, pal: Pal, bloqueada: Boolean, onTap: () -> Unit) {
    Column(Modifier.width(76.dp).semantics { contentDescription = nombre + if (bloqueada) ", se obtiene con un video" else ""; role = Role.RadioButton; selected = on }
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
        T(nombre, ts(12, if (on) 600 else 500, if (on) pal.text else pal.dim), max = 1, align = TextAlign.Center)
    }
}

@Composable fun Grupo(t: String, pal: Pal, content: @Composable () -> Unit) {
    Spacer(Modifier.height(22.dp))
    Eyebrow(t, pal.faint, Modifier.padding(start = 6.dp))
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth().clip(FORMA_GRUPO).background(pal.surface).filo(FORMA_GRUPO, pal)) { content() }
}

/** El ícono de una fila, en su cuadro. */
@Composable fun Icono(d: String, pal: Pal) { Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(pal.chip), contentAlignment = Alignment.Center) { Ico(d, pal.text, 21.dp, 1.8f) } }

@Composable fun Fila(ic: String, t: String, valor: String?, pal: Pal, flecha: Boolean = true, activa: Boolean = true, sub: String? = null, onTap: () -> Unit) {
    // Una fila de lado a lado apenas baja (0,985): se siente el toque sin que la lista entera parezca moverse
    var pr by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).then(if (activa) Modifier.semantics { role = Role.Button }.toque(t, escala = 0.985f, alPresionar = { pr = it }, onTap = onTap) else Modifier).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icono(ic, pal)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { T(t, ts(16, 600, pal.text, -0.2f), max = 2); if (!sub.isNullOrBlank()) T(sub, ts(14, 400, pal.dim, lh = 19f), max = 2) }
        if (!valor.isNullOrBlank()) T(valor, ts(14, 400, pal.dim), max = 1)
        if (flecha) { Spacer(Modifier.width(6.dp)); FlechaQueAvanza(pr) { Ico(P.chev, pal.faint, 18.dp) } }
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
                T(u.first, ts(15, 600, pal.inkOn, -0.1f), align = TextAlign.Center)
                if (u.second.isNotBlank()) { Spacer(Modifier.height(3.dp)); T(u.second, ts(14, 400, pal.inkOn.copy(alpha = 0.8f)), max = 3, align = TextAlign.Center) }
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
        T("Guarda un archivo con tu avance, notas y horarios para pasarlo a otro teléfono, o recupéralo desde uno que ya tengas.", ts(14, 400, pal.dim, lh = 20f))
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().clip(FORMA_GRUPO).background(pal.surface).filo(FORMA_GRUPO, pal)) {
            Fila(P.upd, "Exportar respaldo", null, pal) { Est.respaldo = false; a.js("respaldoExportar()") }
            Raya(pal)
            Fila(P.volver, "Importar un respaldo", null, pal) { Est.respaldo = false; a.importarRespaldo() }
        }
        Spacer(Modifier.height(8.dp))
        T("Importar reemplaza el avance que tienes ahora en este teléfono.", ts(14, 400, pal.faint, lh = 19f))
    }
}

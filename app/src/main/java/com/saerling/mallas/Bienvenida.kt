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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.drawscope.translate

/* ============================================================================
   Primera vez: «¿Qué estudias?» (bienvenida nativa en lugar de la portada web) y el recorrido por la app
   con foco recortado sobre lo real. En el paso de la presión larga se elige cómo verla: A (en la malla, como
   antes) o B (tarjeta flotante, como ahora). Y el modo A de verdad: la barra «Listo» y la fila de Ajustes.
   ============================================================================ */

// ---------- Dónde está cada cosa que el recorrido señala ----------
/** Rectángulos en la ventana de lo que el recorrido señala. Se guardan siempre (sin estado) y solo avisan durante el recorrido. */
object Guia {
    val r = HashMap<String, Rect>()
    var n by mutableIntStateOf(0)
}
/** Marca un elemento para el recorrido (posición sin recortar: sirve aunque esté fuera de la pantalla). */
fun Modifier.guia(k: String): Modifier = onGloballyPositioned { c ->
    if (!c.isAttached) return@onGloballyPositioned
    val b = Rect(c.positionInWindow(), c.size.toSize())
    if (Guia.r[k] != b) { Guia.r[k] = b; if (Est.recorrido >= 0) Guia.n++ }
}
/** La materia que el recorrido usa de ejemplo: la primera disponible (o la primera de todas). */
fun materiaGuia(m: Malla): String? {
    val todas = m.sems.flatMap { s -> s.items.mapNotNull { (it as? MatItem)?.m } }
    return (todas.firstOrNull { it.st == "ready" && !it.calc } ?: todas.firstOrNull())?.id
}

// =================================================================================================
// «¿Qué estudias?»
// =================================================================================================
@Composable
fun Bienvenida(pal: Pal, a: Acciones) {
    var lista by remember { mutableStateOf<List<Carrera>>(emptyList()) }
    Est.malla?.carreras?.takeIf { it.isNotEmpty() }?.let { lista = it }
    // Aparece de una (la entrada animada la destapa) y se va con un fundido que deja ver la Malla
    AnimatedVisibility(Est.bienvenida && lista.isNotEmpty(), enter = fadeIn(tween(1)), exit = fadeOut(tween(420, easing = SALIDA))) {
        CuerpoBienvenida(pal, a, lista)
    }
}


@Composable
private fun CuerpoBienvenida(pal: Pal, a: Acciones, lista: List<Carrera>) {
    var modo by remember { mutableStateOf("una") }
    var principal by remember { mutableStateOf<String?>(null) }
    var segunda by remember { mutableStateOf<String?>(null) }
    var eligiendo by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    val doble = modo == "doble"
    // Si la carga tardara mucho, se puede volver a elegir
    LaunchedEffect(eligiendo) { if (eligiendo != null) { delay(9000); eligiendo = null } }
    val filtradas = remember(lista, q) { val t = sinTildes(q.trim()); if (t.isEmpty()) lista else lista.filter { sinTildes(it.n).contains(t) } }
    val nombre = { k: String? -> lista.firstOrNull { it.k == k }?.corto ?: "" }
    // Atrás deshace lo último (la búsqueda, la segunda, la principal, el modo doble); sin nada que deshacer, cierra como siempre.
    // Con el teclado abierto no se mete: el primer atrás solo lo esconde, como en cualquier app
    androidx.activity.compose.BackHandler(enabled = eligiendo == null && !Est.kb && (q.isNotEmpty() || doble)) {
        when { q.isNotEmpty() -> q = ""; segunda != null -> segunda = null; principal != null -> principal = null; else -> modo = "una" }
    }
    Box(Modifier.fillMaxSize().background(pal.bg).grano(Est.dark).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).reticula(pal).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(Est.top + 26.dp))
            Row(Modifier.aparece("Bienvenida", 0).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Facultad de Ingeniería · UNAL Bogotá", pal.faint, Modifier.weight(1f, fill = false).puntoColgado(pal.acento))
                Spacer(Modifier.width(9.dp))
                Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 8.dp, vertical = 5.dp)) { T("NO OFICIAL", ts(9, 500, pal.dim, 1.2f, true), max = 1) }
            }
            Spacer(Modifier.height(12.dp))
            TS("¿Qué *estudias*?", 46, pal.text, Modifier.revela("Bienvenida"))
            Spacer(Modifier.height(8.dp))
            T("Elige tu carrera y te armo la malla con sus requisitos, tu avance, el horario y el promedio. Puedes cambiarla cuando quieras desde Ajustes.",
                ts(15, 400, pal.dim, lh = 22f), Modifier.aparece("Bienvenida", 1))
            Spacer(Modifier.height(18.dp))
            Box(Modifier.aparece("Bienvenida", 2)) {
                Segmentos(listOf("una" to "Una carrera", "doble" to "Doble titulación"), modo, pal) { modo = it; principal = null; segunda = null }
            }
            if (doble) {
                Spacer(Modifier.height(12.dp))
                T(when { principal == null -> "Toca primero tu carrera principal, la que estudias hoy."
                        segunda == null -> "Ahora toca la segunda carrera."
                        else -> "Listo: ${nombre(principal)} + ${nombre(segunda)}. Podrás pasar de una malla a la otra con un toque." },
                    ts(13, 500, pal.acento, lh = 19f), Modifier.padding(horizontal = 4.dp))
            }
            if (lista.size > 6) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.aparece("Bienvenida", 3).fillMaxWidth().height(50.dp).clip(CircleShape).background(pal.chip).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico(P.buscar, pal.faint, 18.dp, 2f)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) T("Buscar carrera", ts(15, 400, pal.faint), max = 1)
                        BasicTextField(q, { q = it.take(40) }, Modifier.fillMaxWidth().semantics { contentDescription = "Buscar carrera" }, singleLine = true,
                            textStyle = ts(15, 400, pal.text), cursorBrush = SolidColor(pal.text), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search))
                    }
                    if (q.isNotEmpty()) Box(Modifier.size(32.dp).clip(CircleShape).toque { q = "" }, contentAlignment = Alignment.Center) { Ico(P.cerrar, pal.faint, 14.dp, 2f) }
                }
            }
            Spacer(Modifier.height(14.dp))
            filtradas.forEachIndexed { i, c ->
                val rol = when (c.k) { principal -> "Principal"; segunda -> "Segunda"; else -> null }
                TarjetaCarrera(c, pal, rol, eligiendo, eligiendo != null && eligiendo != c.k, Modifier.aparece("Bienvenida", 4 + min(i, 8))) {
                    if (eligiendo != null) return@TarjetaCarrera
                    if (!doble) { eligiendo = c.k; Tacto.confirmar(); a.elegirCarrera(c.k, null) }
                    else {
                        Tacto.tic()
                        when { principal == null -> principal = c.k
                               c.k == principal -> { principal = null; segunda = null }
                               c.k == segunda -> segunda = null
                               else -> segunda = c.k }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (filtradas.isEmpty()) T("Ninguna carrera coincide con «${q.trim()}».", ts(14, 400, pal.dim), Modifier.padding(vertical = 18.dp, horizontal = 4.dp))
            Spacer(Modifier.height(8.dp))
            // Aviso de que no es oficial, siempre a la vista
            Row(Modifier.fillMaxWidth().clip(FORMA_PANEL).background(pal.surface2).filo(FORMA_PANEL, pal).padding(16.dp)) {
                Box(Modifier.padding(top = 6.dp).size(7.dp).clip(CircleShape).background(pal.late))
                Spacer(Modifier.width(10.dp))
                T("Mallas no es oficial: la hacen estudiantes, gratis e independiente. No es un sitio de la Universidad Nacional de Colombia; confirma siempre tu información en el SIA y con tu coordinación curricular.",
                    ts(12, 400, pal.dim, lh = 18f))
            }
            Spacer(Modifier.height(Est.bottom + if (doble) 104.dp else 28.dp))
        }
        // La barra de estado no se monta sobre el texto al bajar
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(Est.top).background(pal.bg))
            Box(Modifier.fillMaxWidth().desvanece(pal.bg, 14.dp))
        }
        // Doble titulación: entrar con las dos
        AnimatedVisibility(doble && principal != null && segunda != null, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it } + fadeIn(), exit = slideOutVertically(tween(200)) { it } + fadeOut()) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = Est.bottom + 14.dp).fillMaxWidth().height(56.dp).sombra(CircleShape).clip(CircleShape).background(pal.ink)
                .semantics { role = Role.Button }.toque("dt") {
                    val p0 = principal; val s0 = segunda
                    if (eligiendo == null && p0 != null && s0 != null) { eligiendo = p0; Tacto.confirmar(); a.elegirCarrera(p0, s0) }
                }, contentAlignment = Alignment.Center) {
                if (eligiendo != null) Cargador12(pal.inkOn) else T("Entrar con las dos", ts(16, 600, pal.inkOn))
            }
        }
    }
}

@Composable
private fun TarjetaCarrera(c: Carrera, pal: Pal, rol: String?, eligiendo: String?, apagada: Boolean, modifier: Modifier, onTap: () -> Unit) {
    var pr by remember { mutableStateOf(false) }
    val alfa by animateFloatAsState(if (apagada) 0.4f else 1f, tween(260), label = "carrera")
    val aro by animateColorAsState(if (rol != null) pal.acento else Color.Transparent, tween(220, easing = SALIDA), label = "aro")
    Column(modifier.fillMaxWidth().graphicsLayer { alpha = alfa }.clip(FORMA_PANEL).background(pal.surface).filo(FORMA_PANEL, pal).border(2.dp, aro, FORMA_PANEL)
        .semantics { contentDescription = "${c.n}, ${c.cr} créditos, ${c.mats} materias" + (if (rol != null) ", $rol" else ""); role = Role.Button }
        .toque(c.k, escala = 0.98f, alPresionar = { pr = it }, onTap = onTap).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (rol != null) { Eyebrow(rol, pal.acento); Spacer(Modifier.height(4.dp)) }
                T(c.n, ts(17, 600, pal.text, -0.3f, lh = 22f), max = 2)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 8.dp, vertical = 5.dp)) {
                T((if (c.pct > 0) "${c.pct} %" else c.sello).uppercase(), ts(9, 500, pal.dim, 1f, true), max = 1)
            }
        }
        Spacer(Modifier.height(12.dp))
        // Créditos por semestre en barritas (la forma de la carrera de un vistazo)
        val mx = (c.sems.maxOrNull() ?: 1).coerceAtLeast(1); val mn = c.sems.minOrNull() ?: 0
        val barra = pal.text.copy(alpha = if (Est.dark) 0.2f else 0.16f)
        Row(Modifier.fillMaxWidth().height(24.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            c.sems.forEach { cr -> val f = if (mx > mn) 0.25f + (cr - mn).toFloat() / (mx - mn) * 0.75f else 0.7f
                Box(Modifier.weight(1f).fillMaxHeight(f).clip(RoundedCornerShape(2.dp)).background(barra)) }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("${c.cr} créditos · ${c.mats} materias · ${c.sems.size} semestres".uppercase(), ts(10, 500, pal.faint, 0.8f, true), Modifier.weight(1f), max = 1)
            if (eligiendo == c.k) Cargador12(pal.text) else FlechaQueAvanza(pr) { Ico(P.chev, pal.faint, 16.dp) }
        }
    }
}

// =================================================================================================
// Recorrido (coach marks) sobre las pantallas reales
// =================================================================================================
private class Paso(val claves: List<String>, val etiqueta: String, val titulo: String, val texto: String, val ab: Boolean = false,
                   val radio: Dp = 22.dp, val margen: Dp = 8.dp, val bajar: Float? = null)

private val PASOS = listOf(
    Paso(listOf("materia"), "Tocar", "Toca una *materia*", "Un toque la marca como aprobada: se llena de tinta desde tu dedo. Otro toque la desmarca.", radio = 24.dp, bajar = 0.34f),
    Paso(listOf("materia"), "Mantener presionado", "Mantén *presionado*", "Ves qué necesita y qué abre. ¿Cómo prefieres verlo?", ab = true, radio = 24.dp, bajar = 0.15f),
    Paso(listOf("frase", "kpis"), "Tu avance", "Todo se pone *al día*", "La frase y las cifras cambian cada vez que apruebas: porcentaje, créditos y materias."),
    Paso(listOf("barra"), "Pestañas", "Cada pestaña, *lo suyo*", "Promedio, Programa, Libre, Horario e Info. Malla siempre te trae de vuelta aquí.", radio = 34.dp, margen = 6.dp),
    Paso(listOf("lupa"), "Buscar", "Busca *lo que sea*", "Una materia, una pestaña o una acción: escribe y salta directo.", radio = 38.dp, margen = 6.dp),
    Paso(listOf("ajustes"), "Ajustes", "Hazla *tuya*", "Noche o Día, el color, tu carrera y cómo se ve la presión larga. Aquí también repites este recorrido.", radio = 30.dp))

@Composable
fun Recorrido(pal: Pal, a: Acciones) {
    val paso = Est.recorrido
    val visible = paso >= 0 && !Est.bienvenida && Est.malla?.landing == false
    var ultimo by remember { mutableIntStateOf(0) }
    if (paso >= 0) ultimo = paso.coerceIn(0, PASOS.lastIndex)
    // Atrás salta el recorrido (la elección de la presión larga queda como esté: B si no elegiste)
    androidx.activity.compose.BackHandler(enabled = visible) { Est.recorrido = -1; a.recorridoListo() }
    AnimatedVisibility(visible, enter = fadeIn(tween(320)), exit = fadeOut(tween(240))) { CuerpoRecorrido(pal, a, ultimo) }
}

@Composable
private fun CuerpoRecorrido(pal: Pal, a: Acciones, i: Int) {
    val p = PASOS[i]
    val dens = LocalDensity.current
    val scope = rememberCoroutineScope()
    var origen by remember { mutableStateOf(Offset.Zero) }
    var tam by remember { mutableStateOf(IntSize.Zero) }
    var altoTarjeta by remember { mutableIntStateOf(0) }
    Guia.n   // se vuelve a leer cuando algo señalado se mueve
    val objetivo = p.claves.mapNotNull { Guia.r[it] }.reduceOrNull { x, y -> Rect(min(x.left, y.left), min(x.top, y.top), max(x.right, y.right), max(x.bottom, y.bottom)) }
    val mg = with(dens) { p.margen.toPx() }
    val meta = objetivo?.let { Rect(it.left - mg - origen.x, it.top - mg - origen.y, it.right + mg - origen.x, it.bottom + mg - origen.y) }
    val hueco = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    var hayHueco by remember { mutableStateOf(false) }
    // El hueco viaja con resorte de un objetivo al siguiente (y sigue a la materia mientras la malla se desplaza)
    LaunchedEffect(meta) {
        val t = meta ?: return@LaunchedEffect
        if (!hayHueco || Est.reducido) { hueco.snapTo(t); hayHueco = true } else hueco.animateTo(t, spring(dampingRatio = 0.86f, stiffness = 340f))
    }
    val radio by animateDpAsState(p.radio, spring(dampingRatio = 0.9f, stiffness = 400f), label = "radio")
    // Cada paso deja a la vista lo que señala: la materia a la altura justa, lo demás con la Malla arriba
    LaunchedEffect(i) {
        if (Est.tab != "malla") a.ir("malla")
        val sc = DESPLAZAMIENTOS["Mallas"] ?: return@LaunchedEffect
        val b = p.bajar
        if (b == null) { if (sc.value != 0) sc.animateScrollTo(0, spring(dampingRatio = 0.92f, stiffness = 240f)); return@LaunchedEffect }
        var r: Rect? = null
        // Espera a que la materia de ejemplo esté medida y a que el velo sepa su propio tamaño (si no, bajaría de más)
        for (k in 0 until 30) { r = Guia.r["materia"]; if (r != null && tam.height > 0) break; delay(60) }
        if (tam.height <= 0) return@LaunchedEffect
        val rr = r ?: return@LaunchedEffect
        val d = rr.top - origen.y - tam.height * b
        if (abs(d) > 4f) sc.animateScrollBy(d, spring(dampingRatio = 0.92f, stiffness = 240f))
    }
    var elegida by remember { mutableStateOf<String?>(null) }
    var avanzando by remember { mutableStateOf(false) }
    fun avanzar() {
        if (i >= PASOS.lastIndex) { Tacto.confirmar(); Est.recorrido = -1; a.recorridoListo() }
        else { Tacto.tic(); Est.recorrido = i + 1 }
    }
    val velo = if (Est.dark) Color.Black.copy(alpha = 0.74f) else Color(0xFF151714).copy(alpha = 0.56f)
    val aro = pal.acento.copy(alpha = 0.6f)
    Box(Modifier.fillMaxSize().onGloballyPositioned { origen = it.positionInWindow(); tam = it.size }.pointerInput(Unit) { detectTapGestures { } }
        .semantics { contentDescription = "Recorrido, paso ${i + 1} de ${PASOS.size}" }) {
        // Velo con el hueco redondeado (se recorta en una capa aparte)
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(velo)
            if (hayHueco) {
                val h = hueco.value; val rr = radio.toPx()
                drawRoundRect(Color.Black, h.topLeft, h.size, CornerRadius(rr), blendMode = BlendMode.Clear)
                drawRoundRect(aro, h.topLeft, h.size, CornerRadius(rr), style = Stroke(1.5.dp.toPx()))
            }
        }
        // La tarjetita: debajo del hueco si está arriba, encima si está abajo
        Column(Modifier.fillMaxWidth().offset {
                val h = hueco.value; val alto = tam.height.toFloat(); val sep = 14.dp.toPx()
                val y = when { !hayHueco -> (alto - altoTarjeta) / 2f
                    h.center.y < alto * 0.5f -> h.bottom + sep
                    else -> h.top - sep - altoTarjeta }
                val lo = Est.top.toPx() + 8.dp.toPx(); val hi = alto - Est.bottom.toPx() - 8.dp.toPx() - altoTarjeta
                IntOffset(0, y.coerceIn(lo, max(lo, hi)).roundToInt())
            }.onSizeChanged { altoTarjeta = it.height }.padding(horizontal = 14.dp)) {
            Column(Modifier.fillMaxWidth().sombra(FORMA_HOJA).clip(FORMA_HOJA).background(pal.sheet).filoDock(FORMA_HOJA, pal).padding(18.dp)) {
                AnimatedContent(i, transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(220, delayMillis = 60)) + androidx.compose.animation.slideInHorizontally(tween(280, delayMillis = 60, easing = SALIDA)) { dir * it / 10 })
                        .togetherWith(fadeOut(tween(110)))
                }, label = "paso") { k ->
                    val q = PASOS[k]
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Eyebrow(q.etiqueta, pal.faint, Modifier.weight(1f).padding(start = 12.dp).puntoColgado(pal.acento))
                            T("${k + 1} / ${PASOS.size}", ts(11, 500, pal.faint, 0.6f, true))
                        }
                        Spacer(Modifier.height(6.dp))
                        TS(q.titulo, 28, pal.text)
                        Spacer(Modifier.height(4.dp))
                        T(q.texto, ts(14, 400, pal.dim, lh = 20f))
                        if (q.ab) {
                            Spacer(Modifier.height(14.dp))
                            CajasAB(pal, elegida) { x ->
                                if (avanzando) return@CajasAB
                                avanzando = true; elegida = x; Tacto.confirmar(); a.presion(x)
                                // La palomita alcanza a trazarse y el recorrido sigue solo
                                scope.launch { delay(if (Est.reducido) 250 else 750); avanzando = false; if (Est.recorrido == k) avanzar() }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.height(44.dp).clip(CircleShape).semantics { role = Role.Button }.toque("saltar") { Est.recorrido = -1; a.recorridoListo() }.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center) { T(if (i >= PASOS.lastIndex) "" else "Saltar", ts(14, 500, pal.dim)) }
                    Spacer(Modifier.weight(1f))
                    // Puntos de paso: el actual se alarga
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        PASOS.indices.forEach { j ->
                            val w by animateDpAsState(if (j == i) 18.dp else 6.dp, spring(dampingRatio = 0.8f, stiffness = 500f), label = "punto")
                            Box(Modifier.width(w).height(6.dp).clip(CircleShape).background(if (j == i) pal.text else pal.faint.copy(alpha = 0.45f)))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.height(44.dp).clip(CircleShape).background(pal.ink).semantics { role = Role.Button }.toque("sig$i") { if (!avanzando) avanzar() }.padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center) { T(if (i >= PASOS.lastIndex) "Empezar" else "Siguiente", ts(14, 600, pal.inkOn)) }
                }
            }
        }
    }
}

// ---------- A / B: dos cajitas con la presión larga en miniatura ----------
@Composable
fun CajasAB(pal: Pal, sel: String?, onSel: (String) -> Unit) {
    // Las dos del mismo alto aunque una línea se parta en dos
    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CajaAB("A", "Como antes: en la malla", sel == "A", pal, Modifier.weight(1f).fillMaxHeight()) { onSel("A") }
        CajaAB("B", "Como ahora: tarjeta flotante", sel == "B", pal, Modifier.weight(1f).fillMaxHeight()) { onSel("B") }
    }
}

@Composable
private fun CajaAB(letra: String, linea: String, on: Boolean, pal: Pal, modifier: Modifier, onTap: () -> Unit) {
    val borde by animateColorAsState(if (on) pal.acento else pal.border, tween(220, easing = SALIDA), label = "borde")
    val grosor by animateDpAsState(if (on) 2.dp else 1.dp, tween(220, easing = SALIDA), label = "grosor")
    Column(modifier.clip(FORMA_PANEL).background(pal.surface).border(grosor, borde, FORMA_PANEL)
        .semantics { contentDescription = "Opción $letra: $linea"; role = Role.RadioButton; selected = on }
        .toque("ab$letra", escala = 0.97f, onTap = onTap).padding(8.dp)) {
        // En pantallas bajas o con letra grande las miniaturas encogen, para que la tarjeta no tape la materia señalada
        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
        val altoMini = if (cfg.screenHeightDp < 720 || cfg.fontScale > 1.15f) 92.dp else 120.dp
        Box(Modifier.fillMaxWidth().height(altoMini).clip(RoundedCornerShape(15.dp)).background(pal.bg)) { if (letra == "A") MiniA(pal) else MiniB(pal) }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TS("*$letra*", 26, pal.text)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (on) pal.acento else Color.Transparent).border(if (on) 0.dp else 1.dp, pal.border, CircleShape), contentAlignment = Alignment.Center) {
                if (on) CheckTrazado(if (pal.acento.luminance() > 0.5f) Color(0xFF111111) else Color.White, 18.dp, 2.6f)
            }
        }
        T(linea, ts(12, 500, pal.dim, lh = 16f), Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp), max = 2)
    }
}

/** De 0 a 1 entre [a] y [b] con la curva de salida. */
private fun rampa(t: Float, a: Float, b: Float) = SALIDA.transform(((t - a) / (b - a)).coerceIn(0f, 1f))

/** Una línea curva entre dos puntos, lista para trazarse en parte. */
private class Curva(val path: Path, val pm: PathMeasure, val len: Float, val col: Color) { val parcial = Path() }
private fun curva(a: Offset, b: Offset, col: Color): Curva {
    val dx = max(10f, abs(b.x - a.x) * 0.45f) * (if (b.x >= a.x) 1f else -1f)
    val path = Path().apply { moveTo(a.x, a.y); cubicTo(a.x + dx, a.y, b.x - dx, b.y, b.x, b.y) }
    val pm = PathMeasure().apply { setPath(path, false) }
    return Curva(path, pm, pm.length, col)
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.trazar(c: Curva, p: Float, ancho: Float, alfa: Float = 1f) {
    if (p <= 0f) return
    val col = c.col.copy(alpha = c.col.alpha * alfa)
    if (p >= 0.999f) drawPath(c.path, col, style = Stroke(ancho, cap = StrokeCap.Round))
    else { c.parcial.reset(); c.pm.getSegment(0f, c.len * p, c.parcial, true); drawPath(c.parcial, col, style = Stroke(ancho, cap = StrokeCap.Round)) }
}

/** A, como antes: la malla misma se atenúa y la materia presionada, sus requisitos y lo que abre se resaltan en su sitio con líneas. */
@Composable
private fun MiniA(pal: Pal) {
    val t = bucle(!Est.reducido, 3600)
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val pad = 10.dp.toPx(); val gap = 6.dp.toPx()
        val w = (size.width - 2 * pad - 3 * gap) / 4f; val h = (size.height - 2 * pad - 2 * gap) / 3f
        fun caja(c: Int, f: Int) = Rect(Offset(pad + c * (w + gap), pad + f * (h + gap)), Size(w, h))
        val foco = 1 to 1; val req = listOf(0 to 0, 0 to 2); val abre = listOf(2 to 0, 2 to 2)
        val fc = caja(foco.first, foco.second)
        val curvas = req.map { curva(Offset(fc.left, fc.center.y), Offset(caja(it.first, it.second).right, caja(it.first, it.second).center.y), pal.late) } +
            abre.map { curva(Offset(fc.right, fc.center.y), Offset(caja(it.first, it.second).left, caja(it.first, it.second).center.y), pal.text) }
        val rr = CornerRadius(5.dp.toPx()); val ancho = 1.6.dp.toPx(); val borde = Stroke(1.2.dp.toPx())
        onDrawBehind {
            val u = if (Est.reducido) 0.7f else t.floatValue
            val suelta = rampa(u, 0.86f, 0.97f)
            val pres = rampa(u, 0.12f, 0.22f) * (1f - suelta)
            val hund = if (u in 0.12f..0.2f) kotlin.math.sin((u - 0.12f) / 0.08f * Math.PI.toFloat()) else 0f
            val lineas = rampa(u, 0.24f, 0.52f) * (1f - suelta)
            for (c in 0 until 4) for (f in 0 until 3) {
                val k = c to f; val r = caja(c, f)
                val esFoco = k == foco; val esReq = k in req; val esAbre = k in abre
                val alfa = if (esFoco || esReq || esAbre) 1f else 1f - 0.8f * pres
                val esc = if (esFoco) 1f - 0.06f * hund + 0.05f * pres else 1f
                val rs = Rect(r.center - Offset(r.width * esc / 2, r.height * esc / 2), Size(r.width * esc, r.height * esc))
                drawRoundRect(if (esFoco) pal.surface2 else pal.surface, rs.topLeft, rs.size, rr, alpha = alfa)
                // En Día (y Nord claro) la tarjeta casi se confunde con el fondo: un filo tenue la dibuja
                if (pal.bg.luminance() > 0.5f) drawRoundRect(pal.text.copy(alpha = 0.13f), rs.topLeft, rs.size, rr, style = Stroke(1.dp.toPx()), alpha = alfa)
                val bc = when { esReq -> pal.late; esAbre -> pal.text; esFoco -> pal.text.copy(alpha = 0.6f); else -> null }
                if (bc != null) drawRoundRect(bc, rs.topLeft, rs.size, rr, style = borde, alpha = pres)
                // Rayita de texto dentro de cada tarjeta
                drawRoundRect(pal.text.copy(alpha = 0.22f), Offset(rs.left + 5.dp.toPx(), rs.center.y - 1.5.dp.toPx()), Size(rs.width * 0.55f, 3.dp.toPx()), CornerRadius(2f), alpha = alfa)
            }
            curvas.forEach { trazar(it, lineas, ancho) }
            // El dedo que presiona
            val dedo = rampa(u, 0.1f, 0.16f) * (1f - rampa(u, 0.3f, 0.42f))
            if (dedo > 0f) drawCircle(pal.text.copy(alpha = 0.28f * dedo), 11.dp.toPx() * (0.8f + 0.2f * dedo), fc.center)
        }
    })
}

/** B, como ahora: la malla queda igual y sube una tarjeta flotante con los requisitos, la materia y lo que abre. */
@Composable
private fun MiniB(pal: Pal) {
    val t = bucle(!Est.reducido, 3600)
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val pad = 10.dp.toPx(); val gap = 6.dp.toPx()
        val w = (size.width - 2 * pad - 3 * gap) / 4f; val h = (size.height - 2 * pad - 2 * gap) / 3f
        fun caja(c: Int, f: Int) = Rect(Offset(pad + c * (w + gap), pad + f * (h + gap)), Size(w, h))
        val fc = caja(1, 0)
        val altoT = size.height * 0.62f; val mT = 6.dp.toPx()
        // Dentro de la tarjeta: requisito · materia · lo que abre, en fila
        val iw = (size.width - 2 * mT - 2 * 12.dp.toPx() - 2 * 10.dp.toPx()) / 3f; val ih = altoT * 0.34f
        val iy = altoT * 0.5f
        val cajasT = (0 until 3).map { j -> Rect(Offset(mT + 12.dp.toPx() + j * (iw + 10.dp.toPx()), iy - ih / 2f), Size(iw, ih)) }
        val c1 = curva(Offset(cajasT[1].left, cajasT[1].center.y), Offset(cajasT[0].right, cajasT[0].center.y), pal.late)
        val c2 = curva(Offset(cajasT[1].right, cajasT[1].center.y), Offset(cajasT[2].left, cajasT[2].center.y), pal.text)
        val rr = CornerRadius(5.dp.toPx()); val ancho = 1.6.dp.toPx(); val borde = Stroke(1.2.dp.toPx())
        val forma = CornerRadius(14.dp.toPx())
        onDrawBehind {
            val u = if (Est.reducido) 0.7f else t.floatValue
            val hund = if (u in 0.12f..0.2f) kotlin.math.sin((u - 0.12f) / 0.08f * Math.PI.toFloat()) else 0f
            val sube = rampa(u, 0.2f, 0.42f) * (1f - rampa(u, 0.86f, 0.97f))
            val lineas = rampa(u, 0.4f, 0.62f) * (1f - rampa(u, 0.86f, 0.92f))
            for (c in 0 until 4) for (f in 0 until 3) {
                val r = caja(c, f); val esFoco = c == 1 && f == 0
                val esc = if (esFoco) 1f - 0.06f * hund else 1f
                val rs = Rect(r.center - Offset(r.width * esc / 2, r.height * esc / 2), Size(r.width * esc, r.height * esc))
                drawRoundRect(pal.surface, rs.topLeft, rs.size, rr)
                if (pal.bg.luminance() > 0.5f) drawRoundRect(pal.text.copy(alpha = 0.13f), rs.topLeft, rs.size, rr, style = Stroke(1.dp.toPx()))
                drawRoundRect(pal.text.copy(alpha = 0.22f), Offset(rs.left + 5.dp.toPx(), rs.center.y - 1.5.dp.toPx()), Size(rs.width * 0.55f, 3.dp.toPx()), CornerRadius(2f))
            }
            val dedo = rampa(u, 0.1f, 0.16f) * (1f - rampa(u, 0.26f, 0.36f))
            if (dedo > 0f) drawCircle(pal.text.copy(alpha = 0.28f * dedo), 11.dp.toPx() * (0.8f + 0.2f * dedo), fc.center)
            if (sube > 0f) {
                val top = size.height + 2f - (altoT + mT + 2f) * sube
                translate(0f, top) {
                    drawRoundRect(pal.sheet, Offset(mT, 0f), Size(size.width - 2 * mT, altoT), forma)
                    drawRoundRect(pal.text.copy(alpha = 0.14f), Offset(mT, 0f), Size(size.width - 2 * mT, altoT), forma, style = Stroke(1.dp.toPx()))
                    // Asa y título de la tarjeta
                    drawRoundRect(pal.text.copy(alpha = 0.25f), Offset(size.width / 2f - 9.dp.toPx(), 5.dp.toPx()), Size(18.dp.toPx(), 3.dp.toPx()), CornerRadius(2f))
                    drawRoundRect(pal.text.copy(alpha = 0.5f), Offset(size.width / 2f - 22.dp.toPx(), 12.dp.toPx()), Size(44.dp.toPx(), 4.dp.toPx()), CornerRadius(2f))
                    cajasT.forEachIndexed { j, r ->
                        drawRoundRect(if (j == 1) pal.surface2 else pal.surface, r.topLeft, r.size, rr)
                        drawRoundRect(when (j) { 0 -> pal.late; 2 -> pal.text; else -> pal.text.copy(alpha = 0.6f) }, r.topLeft, r.size, rr, style = borde)
                    }
                    trazar(c1, lineas, ancho); trazar(c2, lineas, ancho)
                }
            }
        }
    })
}

// =================================================================================================
// Modo A en la app: la barra «Listo» y la fila de Ajustes
// =================================================================================================
/** Con una materia enfocada en la malla (modo A): abajo flota su nombre, cuántos requisitos tiene y cuántas abre, y «Listo». */
@Composable
fun BarraFocoA(pal: Pal) {
    val m = Est.malla; val id = Est.focoA
    val mt = if (m != null && id != null) m.mats[id] else null
    var ultimo by remember { mutableStateOf<Mat?>(null) }
    var relU by remember { mutableStateOf<Rel?>(null) }
    if (mt != null && m != null) { ultimo = mt; relU = relaciones(m, mt.id) }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(mt != null && Est.tab == "malla", Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut()) {
            val u = ultimo; val r = relU
            if (u != null && r != null) {
                Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = Est.bottom + 12.dp).fillMaxWidth().height(68.dp).sombra(FORMA_PANEL).clip(FORMA_PANEL)
                    .background(pal.dock).filoDock(FORMA_PANEL, pal).pointerInput(Unit) { detectTapGestures { } }.padding(start = 16.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(pal.late)); Spacer(Modifier.width(5.dp))
                            T((if (r.req.isNotEmpty()) "Necesitas ${r.req.size}" else "Sin requisitos").uppercase(), ts(10, 500, pal.faint, 0.8f, true), max = 1)
                            Spacer(Modifier.width(10.dp))
                            Box(Modifier.size(6.dp).clip(CircleShape).background(pal.text)); Spacer(Modifier.width(5.dp))
                            T((if (r.abre.isNotEmpty()) "Abre ${r.abre.size}" else "No abre otras").uppercase(), ts(10, 500, pal.faint, 0.8f, true), max = 1)
                        }
                        T(u.n, ts(15, 600, pal.text, -0.25f), max = 1)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.height(48.dp).clip(CircleShape).background(pal.ink).semantics { role = Role.Button }.toque("listoA") { Tacto.tic(); Est.focoA = null }.padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center) { T("Listo", ts(15, 600, pal.inkOn)) }
                }
            }
        }
    }
}

/** Ajustes › Tu carrera: cómo se ve la presión larga. */
@Composable
fun PresionAjuste(pal: Pal, a: Acciones) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(pal.chip), contentAlignment = Alignment.Center) { Ico(P.presion, pal.text, 17.dp, 1.9f) }
            Spacer(Modifier.width(12.dp))
            T("Al mantener presionado", ts(15, 500, pal.text, -0.15f))
        }
        Spacer(Modifier.height(10.dp))
        Segmentos(listOf("A" to "A · En la malla", "B" to "B · Tarjeta flotante"), Est.presionModo, pal) { a.presion(it) }
    }
}

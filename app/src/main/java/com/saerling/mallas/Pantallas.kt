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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

// =================================================================================================
// Promedio (calculadora histórica) y Programa (agrupaciones), nativos. La página sigue haciendo las cuentas.
// =================================================================================================

@androidx.compose.runtime.Immutable data class NivItem(val id: String, val n: String, val c: String, val nota: String, val ing: Boolean)
@androidx.compose.runtime.Immutable data class CalcMat(val mid: String, val nombre: String, val nota: String, val creds: String, val custom: Boolean, val fijo: Boolean)
@androidx.compose.runtime.Immutable data class CalcSem(val id: Long, val papi: String, val mats: List<CalcMat>)
@androidx.compose.runtime.Immutable data class OpMat(val id: String, val n: String, val c: String)
@androidx.compose.runtime.Immutable data class OpSem(val sem: String, val mats: List<OpMat>)
@androidx.compose.runtime.Immutable data class Calc(val papa: String, val creds: String, val nivHay: Boolean, val nivOn: Boolean, val niv: List<NivItem>, val sems: List<CalcSem>, val ops: List<OpSem>)
@androidx.compose.runtime.Immutable data class AgrMat(val id: String, val n: String, val c: String, val ob: Boolean, val nosia: Boolean, val ok: Boolean)
@androidx.compose.runtime.Immutable data class Agr(val t: String, val tipo: String, val texto: String, val nota: String, val req: String, val obl: String, val opt: String, val mats: List<AgrMat>)

private fun <T> JSONArray?.lista(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it)?.let(f) }

fun parseCalc(o: JSONObject) = Calc(o.optString("papa", "0.00"), o.optString("creds", "0"), o.optBoolean("nivHay"), o.optBoolean("nivOn"),
    o.optJSONArray("niv").lista { NivItem(it.optString("id"), it.optString("n"), it.optString("c"), it.optString("nota"), it.optBoolean("ing")) },
    o.optJSONArray("sems").lista { s -> CalcSem(s.optLong("id"), s.optString("papi", "0.00"),
        s.optJSONArray("mats").lista { CalcMat(it.optString("mid"), it.optString("nombre"), it.optString("nota"), it.optString("creds"), it.optBoolean("custom"), it.optBoolean("fijo")) }) },
    o.optJSONArray("ops").lista { s -> OpSem(s.optString("sem"), s.optJSONArray("mats").lista { OpMat(it.optString("id"), it.optString("n"), it.optString("c")) }) })

fun parseAgr(a: JSONArray) = a.lista { g -> Agr(g.optString("t"), g.optString("tipo"), g.optString("texto"), g.optString("nota"), g.optString("req"), g.optString("obl"), g.optString("opt"),
    g.optJSONArray("mats").lista { AgrMat(it.optString("id"), it.optString("n"), it.optString("c"), it.optBoolean("ob"), it.optBoolean("nosia"), it.optBoolean("ok")) }) }

private fun coma(s: String) = s.replace('.', ',')
/** Para buscar sin importar tildes ni mayúsculas. */
fun sinTildes(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
/** «MATEMÁTICAS Y ESTADÍSTICA» → «Matemáticas y estadística». */
private fun oracion(t: String) = if (t == t.uppercase()) t.lowercase().replaceFirstChar { it.uppercase() } else t
private const val BORRAR = P.borrar

@Composable fun Tarjeta2(pal: Pal, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(FORMA_PANEL).background(pal.surface).filo(FORMA_PANEL, pal).padding(16.dp)) { content() }
}

/** Campo de texto con el estilo de la app; mientras escribes no lo pisa lo que vuelve de la página. */
@Composable fun Campo(valor: String, pal: Pal, ph: String, modifier: Modifier = Modifier, num: Boolean = false, soloLectura: Boolean = false, max: Int = 60, centro: Boolean = false, papel: Boolean = false, ic: String? = null, onCambio: (String) -> Unit) {
    var txt by remember { mutableStateOf(valor) }
    var foco by remember { mutableStateOf(false) }
    var enviado by remember { mutableStateOf(valor) }
    // El destino se guarda al escribir: si la fila cambia de lugar antes de enviar, va a la materia correcta
    var destino by remember { mutableStateOf<((String) -> Unit)?>(null) }
    fun enviar() { val d = destino; if (txt != enviado && d != null) { enviado = txt; d(txt) } }
    // Un valor nuevo de la página se muestra si no estás escribiendo; al salir del campo no vuelve el valor viejo
    LaunchedEffect(valor) { if (!foco) { txt = valor; enviado = valor } }
    val valorAct by androidx.compose.runtime.rememberUpdatedState(valor)
    // Al salir, si la página corrigió el valor (p. ej. «4.» → «4»), se muestra el suyo
    LaunchedEffect(foco) { if (!foco) { kotlinx.coroutines.delay(600); if (txt == enviado && txt != valorAct) { txt = valorAct; enviado = valorAct } } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { enviar() } }
    // Se manda a la página cuando dejas de escribir un momento (no en cada letra): menos trabajo, sin trabas
    LaunchedEffect(txt) { if (txt != enviado) { kotlinx.coroutines.delay(280); enviar() } }
    BasicTextField(txt, { v ->
            txt = if (num) v.replace(',', '.').filter { it.isDigit() || it == '.' }.take(5) else v.take(max); destino = onCambio
        },
        modifier.clip(RoundedCornerShape(if (papel) 26.dp else 13.dp)).background(if (soloLectura) Color.Transparent else if (papel) pal.surface else pal.chip)
            .border(1.dp, if (soloLectura || papel) pal.border else Color.Transparent, RoundedCornerShape(if (papel) 26.dp else 13.dp))
            .onFocusChanged { if (!it.isFocused && foco) enviar(); foco = it.isFocused }.padding(horizontal = if (centro) 6.dp else if (papel) 18.dp else 12.dp, vertical = if (papel) 15.dp else 13.dp),
        readOnly = soloLectura, singleLine = true, textStyle = ts(16, if (num) 600 else 500, if (soloLectura) pal.dim else pal.text).let { if (centro) it.copy(textAlign = TextAlign.Center) else it },
        keyboardOptions = KeyboardOptions(keyboardType = if (num) KeyboardType.Decimal else KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { enviar(); defaultKeyboardAction(ImeAction.Done) }),
        cursorBrush = SolidColor(pal.text),
        decorationBox = { inner -> Row(verticalAlignment = Alignment.CenterVertically) { if (ic != null) { Ico(ic, pal.dim, 20.dp); Spacer(Modifier.width(12.dp)) }; Box(Modifier.weight(1f), contentAlignment = if (centro) Alignment.Center else Alignment.CenterStart) { if (txt.isEmpty()) T(ph, ts(15, 400, pal.faint), max = 1); inner() } } })
}

@Composable fun Interruptor(on: Boolean, pal: Pal, desc: String, onTap: () -> Unit) {
    val x = animateFloatAsState(if (on) 1f else 0f, Mov.seleccionar, label = "int")
    // Al poner el dedo, la bolita se estira 1,25× hacia el lado al que va (como en iOS) y al soltar se desliza y recupera su forma
    var pr by remember { mutableStateOf(false) }
    val estira = animateFloatAsState(if (pr && !Est.reducido) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 700f), label = "intest")
    val bg by animateColorAsState(if (on) pal.ink else pal.surface2, tween(180), label = "intbg")
    // Zona de toque de 48 dp alrededor del interruptor de 50 × 30
    Box(Modifier.size(width = 56.dp, height = 48.dp).semantics { contentDescription = desc; role = Role.Switch }
        .toque(alPresionar = { pr = it }) { Tacto.alternar(!on); onTap() }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = 50.dp, height = 30.dp).clip(CircleShape).background(bg).drawBehind {
            val m = 2.dp.toPx(); val d = 26.dp.toPx(); val extra = d * 0.25f * estira.value
            val v = x.value; val viaje = size.width - 2 * m - d
            val izq = m + viaje * v - extra * v
            drawRoundRect(androidx.compose.ui.graphics.lerp(Color.White, pal.inkOn, v.coerceIn(0f, 1f)), androidx.compose.ui.geometry.Offset(izq, m), androidx.compose.ui.geometry.Size(d + extra, d), androidx.compose.ui.geometry.CornerRadius(d / 2f))
        })
    }
}

@Composable fun Chip(t: String, pal: Pal, on: Boolean = false, modifier: Modifier = Modifier, onTap: () -> Unit) {
    Box(modifier.heightIn(min = 46.dp).clip(CircleShape).background(if (on) pal.ink else pal.chip).toque(t) { Tacto.tic(); onTap() }.padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center) { T(t, ts(14, 500, if (on) pal.inkOn else pal.text), max = 1) }
}

// ---------- Promedio ----------
@Composable
fun PantallaPromedio(m: Malla, a: Acciones) {
    val pal = paleta(); val c = m.calc
    Marco(m, a, "Promedio") {
        if (c == null) T("Cargando tus notas…", ts(14, 400, pal.dim), Modifier.padding(24.dp))
        else Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Resumen
            Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp).layout { me, c -> val y = 18.dp.roundToPx(); val p = me.measure(c); layout(p.width, p.height - y) { p.place(0, -y) } }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column {
                        Rueda(coma(c.papa), TextStyle(fontFamily = Serif, fontSize = 104.sp, color = pal.text, letterSpacing = (-3).sp, lineHeight = 100.sp))
                        T("PAPA de la carrera", ts(15, 400, pal.dim), max = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Rueda(c.creds, TextStyle(fontFamily = Serif, fontSize = 36.sp, color = pal.text))
                        T("créditos", ts(15, 400, pal.dim), max = 1)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Regla(c.papa.toFloatOrNull() ?: 0f, pal)
            }
            // Nivelación
            if (c.nivHay) Tarjeta2(pal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("¿Hiciste nivelación?", ts(16, 600, pal.text, -0.3f))
                        T("Cuenta como Semestre 0 en la malla", ts(14, 400, pal.dim))
                    }
                    Interruptor(c.nivOn, pal, "Cursé nivelación") { a.js("mallasNativo.calc.niv(${!c.nivOn})") }
                }
                AnimatedVisibility(c.nivOn) {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        c.niv.forEach { n ->
                            key(n.id) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        T(n.n, ts(14, 500, pal.text), max = 2)
                                        T("${n.c} créditos", ts(12, 400, pal.dim))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (n.ing) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Chip("Aprobé", pal, n.nota == "AP") { a.js("mallasNativo.calc.nivNota(${JSONObject.quote(n.id)}, ${JSONObject.quote(if (n.nota == "AP") "" else "AP")})") }
                                        Chip("Perdí", pal, n.nota == "RE") { a.js("mallasNativo.calc.nivNota(${JSONObject.quote(n.id)}, ${JSONObject.quote(if (n.nota == "RE") "" else "RE")})") }
                                    } else Campo(n.nota, pal, "Nota", Modifier.width(84.dp), num = true) { v -> a.js("mallasNativo.calc.nivNota(${JSONObject.quote(n.id)}, ${JSONObject.quote(v)})") }
                                }
                            }
                        }
                    }
                }
            }
            // Semestres
            c.sems.forEachIndexed { i, s -> key(s.id) { SemestreCalc(i, s, pal, a) } }
            BotonIcono(P.mas, "Añadir semestre", pal, Modifier.fillMaxWidth(), lleno = true) { a.js("mallasNativo.calc.addSem()") }
            if (c.sems.isEmpty()) T("Agrega tus semestres y sus notas: el PAPA se calcula solo y las materias con nota aprobatoria quedan aprobadas en la malla.",
                ts(14, 400, pal.dim, lh = 19f), Modifier.padding(horizontal = 6.dp, vertical = 4.dp), align = TextAlign.Center)
        }
    }
}

/** El promedio en su regla, de 0 a 5: una rayita por décima, encendidas hasta donde vas. */
@Composable private fun Regla(v0: Float, pal: Pal) {
    val v = animateFloatAsState(v0.coerceIn(0f, 5f), spring(dampingRatio = 0.85f, stiffness = 90f), label = "regla")
    Column(Modifier.fillMaxWidth().semantics { contentDescription = "Promedio $v0 de 5" }) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(38.dp)) {
            val g = 2.dp.toPx(); val w = size.width - g; val x = v.value / 5f
            for (i in 0..50) { val px = g / 2 + w * i / 50f
                drawLine(if (x > 0f && i / 50f <= x + .001f) pal.apr else pal.chip, Offset(px, if (i % 10 == 0) 4.dp.toPx() else 10.dp.toPx()), Offset(px, 32.dp.toPx()), g, StrokeCap.Round) }
            if (x > 0f) { val px = g / 2 + w * x; drawLine(pal.text, Offset(px, 1.dp.toPx()), Offset(px, 36.dp.toPx()), 3.dp.toPx(), StrokeCap.Round) }
        }
        Row { for (i in 0..5) { if (i > 0) Spacer(Modifier.weight(1f)); TS("$i", 18, pal.dim) } }
    }
}

/** Botón con su ícono delante, a todo el ancho o del tamaño de su texto. */
@Composable fun BotonIcono(ic: String, t: String, pal: Pal, modifier: Modifier = Modifier, lleno: Boolean = false, papel: Boolean = false, tinta: Color = pal.text, onTap: () -> Unit) {
    Row(modifier.height(48.dp).clip(CircleShape).background(if (lleno) pal.ink else if (papel) pal.surface else pal.chip).border(1.dp, if (papel && !lleno) pal.border else Color.Transparent, CircleShape).semantics { role = Role.Button }.toque(t) { Tacto.tic(); onTap() }.padding(start = 15.dp, end = 19.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Ico(ic, if (lleno) pal.inkOn else tinta, 18.dp, 2f); Spacer(Modifier.width(8.dp)); T(t, ts(15, 600, if (lleno) pal.inkOn else tinta, -0.1f), max = 1)
    }
}

@Composable
fun SemestreCalc(i: Int, s: CalcSem, pal: Pal, a: Acciones) {
    // Antes de quitar o agregar filas, lo que estabas escribiendo se guarda en su fila (no en la que ocupe su lugar)
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    Tarjeta2(pal) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TS("Semestre *${i + 1}*", 25, pal.text, Modifier.weight(1f), max = 1)
            Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 10.dp, vertical = 6.dp)) { T("PAPI ${coma(s.papi)}", ts(12, 600, pal.text, 0.6f, true)) }
            Spacer(Modifier.width(6.dp))
            Redondo(BORRAR, pal, 48.dp, "Eliminar semestre ${i + 1}") { fm.clearFocus(true); a.js("mallasNativo.calc.delSem(${s.id})") }
        }
        if (s.mats.isNotEmpty()) Spacer(Modifier.height(8.dp))
        s.mats.forEachIndexed { j, mt ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.Button }.toque("$j${mt.mid}") { Est.picker = s.id to j }, verticalAlignment = Alignment.CenterVertically) {
                    T(when { mt.custom -> "Otra / electiva libre"; mt.nombre.isNotBlank() -> mt.nombre; else -> "Elegir materia" },
                        ts(15, 600, if (mt.mid.isBlank()) pal.faint else pal.text, -0.2f, lh = 19f), Modifier.weight(1f, fill = false), max = 2)
                    Spacer(Modifier.width(3.dp)); Ico(P.chev, pal.faint, 15.dp)
                }
                Spacer(Modifier.width(8.dp))
                Campo(mt.nota, pal, "Nota", Modifier.width(62.dp), num = true, centro = true) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'nota', ${JSONObject.quote(v)})") }
                if (mt.fijo) T("${mt.creds} cr.", ts(12, 500, pal.dim, 0f, true), Modifier.width(44.dp), max = 1, align = TextAlign.End)
                Box(Modifier.size(width = 40.dp, height = 48.dp).semantics { contentDescription = "Quitar materia"; role = Role.Button }.toque { fm.clearFocus(true); a.js("mallasNativo.calc.delMat(${s.id}, $j)") }, contentAlignment = Alignment.Center) { Ico(P.cerrar, pal.dim, 16.dp, 2f) }
            }
            // Lo que no trae la malla se escribe: nombre y créditos
            if (!mt.fijo) Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mt.custom) Campo(mt.nombre, pal, "Nombre (ej. Deporte)", Modifier.weight(1f)) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'nombre', ${JSONObject.quote(v)})") }
                Campo(mt.creds, pal, "Créditos", if (mt.custom) Modifier.width(96.dp) else Modifier.weight(1f), num = true) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'creds', ${JSONObject.quote(v)})") }
            }
        }
        if (s.mats.isNotEmpty()) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
        Spacer(Modifier.height(12.dp))
        BotonIcono(P.mas, "Agregar materia", pal) { fm.clearFocus(true); a.js("mallasNativo.calc.addMat(${s.id})") }
    }
}

/** Hoja para elegir la materia de una fila de Promedio. */
@Composable
fun HojaMateriaCalc(pal: Pal, a: Acciones) {
    val sel = Est.picker
    val c = Est.malla?.calc
    var filtro by remember { mutableStateOf("") }
    LaunchedEffect(sel) { if (sel != null) filtro = "" }
    HojaBase(sel != null && c != null, pal, { Est.picker = null }) {
        TS("Elige la *materia*", 28, pal.text)
        Spacer(Modifier.height(10.dp))
        Campo(filtro, pal, "Buscar por nombre", Modifier.fillMaxWidth()) { filtro = it }
        Spacer(Modifier.height(6.dp))
        fun elegir(id: String) { val p = Est.picker ?: return; Est.picker = null; a.js("mallasNativo.calc.setMat(${p.first}, ${p.second}, ${JSONObject.quote(id)})") }
        val q = sinTildes(filtro.trim())
        val altoLista = (androidx.compose.ui.platform.LocalView.current.height / LocalDensity.current.density * 0.5f).dp.coerceIn(220.dp, 460.dp)
        Column(Modifier.fillMaxWidth().heightIn(max = altoLista).verticalScroll(rememberScrollState())) {
            c?.ops?.forEach { g ->
                val ms = if (q.isEmpty()) g.mats else g.mats.filter { sinTildes(it.n).contains(q) }
                if (ms.isNotEmpty()) {
                    Eyebrow("Semestre ${g.sem}", pal.faint, Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp))
                    ms.forEach { o ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(o.id) { elegir(o.id) }.padding(horizontal = 6.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            T(o.n, ts(15, 500, pal.text), Modifier.weight(1f), max = 2)
                            T("${o.c} CR", ts(12, 500, pal.dim, 0.4f, true))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.chip).toque { elegir("custom") }.padding(horizontal = 12.dp, vertical = 14.dp)) {
                T("Otra / electiva libre…", ts(15, 500, pal.text))
            }
        }
    }
}

// ---------- Programa ----------
@Composable
fun PantallaPrograma(m: Malla, a: Acciones) {
    val pal = paleta()
    Marco(m, a, "Programa") {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.padding(horizontal = 6.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                Marca("Fundamentación", pal.F); Spacer(Modifier.width(6.dp)); T("Fundamentación", ts(14, 400, pal.dim))
                Spacer(Modifier.width(14.dp))
                Marca("Disciplinar", pal.D); Spacer(Modifier.width(6.dp)); T("Disciplinar", ts(14, 400, pal.dim))
                Spacer(Modifier.width(14.dp))
                Box(Modifier.size(7.dp).clip(CircleShape).background(pal.text)); Spacer(Modifier.width(6.dp)); T("Obligatoria", ts(14, 400, pal.dim))
            }
            T("Toca una materia para ver sus cupos y grupos en el SIA.", ts(14, 400, pal.faint), Modifier.padding(horizontal = 6.dp))
            if (m.agr.isEmpty()) T("Cargando el programa…", ts(14, 400, pal.dim), Modifier.padding(12.dp))
            m.agr.forEach { g -> AgrupacionCard(g, pal, a) }
        }
    }
}

@Composable
fun AgrupacionCard(g: Agr, pal: Pal, a: Acciones) {
    val color = when { g.tipo.contains("fund") -> pal.F; g.tipo.contains("disc") -> pal.D; g.tipo.contains("libre") -> pal.L; else -> pal.faint }
    Tarjeta2(pal) {
        Row(verticalAlignment = Alignment.Top) {
            Marca(when { g.tipo.contains("fund") -> "Fundamentación"; g.tipo.contains("disc") -> "Disciplinar"; g.tipo.contains("libre") -> "Libre"; else -> "" }, color, Modifier.padding(top = 9.dp))
            Spacer(Modifier.width(9.dp))
            TS(oracion(g.t), 25, pal.text, Modifier.weight(1f), md = false, lh = 27f)
        }
        if (g.texto.isNotBlank()) { Spacer(Modifier.height(8.dp)); T(g.texto, ts(14, 400, pal.dim, lh = 19f)) }
        if (g.mats.isNotEmpty()) {
            val req = g.req.toFloatOrNull()
            if (req != null && req > 0f) {
                val ok = g.mats.filter { it.ok }.sumOf { (it.c.toFloatOrNull() ?: 0f).toDouble() }.toFloat()
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("${ok.toInt()} / ${g.req} CR", ts(12, 600, pal.text, 0.6f, true))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { BarraLuz(ok / req, pal, 8.dp) }
                }
                Spacer(Modifier.height(6.dp))
                T("Exigidos ${g.req} · obligatorios ${g.obl} · optativas ${g.opt}".uppercase(), ts(12, 500, pal.faint, 0.6f, true))
            }
            Spacer(Modifier.height(6.dp))
            g.mats.forEach { mt ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).semantics(mergeDescendants = true) {}
                    .toque(mt.id) { a.js("openCuposModal(${JSONObject.quote(mt.id)})") }.padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        if (mt.ok) Box(Modifier.size(24.dp).clip(CircleShape).background(pal.apr), contentAlignment = Alignment.Center) { Ico("M7 12.5l3 3 7-7", pal.aprOn, 17.dp, 2.2f) }
                        else if (mt.ob) Box(Modifier.size(7.dp).clip(CircleShape).background(pal.text))
                        else Box(Modifier.size(7.dp).clip(CircleShape).border(1.2.dp, pal.faint, CircleShape))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(mt.n, ts(15, if (mt.ok) 500 else 600, if (mt.ok) pal.dim else pal.text, -0.2f, lh = 19f), max = 2)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(mt.id, ts(12, 500, pal.faint, 0.4f, true))
                            if (mt.nosia) { Spacer(Modifier.width(8.dp)); T("NO ESTÁ EN EL SIA HOY", ts(12, 600, pal.lateT, 0.4f, true)) }
                        }
                    }
                    T(mt.c.ifBlank { "—" }, ts(15, 500, pal.dim))
                }
            }
        }
        if (g.nota.isNotBlank()) { Spacer(Modifier.height(8.dp)); T(g.nota, ts(14, 400, pal.faint, lh = 17f)) }
    }
}

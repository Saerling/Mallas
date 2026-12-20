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
private const val BORRAR = "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"

@Composable fun Tarjeta2(pal: Pal, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(FORMA_PANEL).background(pal.surface).filo(FORMA_PANEL, pal).padding(16.dp)) { content() }
}

/** Campo de texto con el estilo de la app; mientras escribes no lo pisa lo que vuelve de la página. */
@Composable fun Campo(valor: String, pal: Pal, ph: String, modifier: Modifier = Modifier, num: Boolean = false, soloLectura: Boolean = false, max: Int = 60, onCambio: (String) -> Unit) {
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
        modifier.clip(RoundedCornerShape(12.dp)).background(if (soloLectura) Color.Transparent else pal.chip)
            .border(1.dp, if (soloLectura) pal.border else Color.Transparent, RoundedCornerShape(12.dp))
            .onFocusChanged { if (!it.isFocused && foco) enviar(); foco = it.isFocused }.padding(horizontal = 12.dp, vertical = 13.dp),
        readOnly = soloLectura, singleLine = true, textStyle = ts(15, 500, if (soloLectura) pal.dim else pal.text, mono = num),
        keyboardOptions = KeyboardOptions(keyboardType = if (num) KeyboardType.Decimal else KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { enviar(); defaultKeyboardAction(ImeAction.Done) }),
        cursorBrush = SolidColor(pal.text),
        decorationBox = { inner -> Box { if (txt.isEmpty()) T(ph, ts(15, 400, pal.faint), max = 1); inner() } })
}

@Composable fun Interruptor(on: Boolean, pal: Pal, desc: String, onTap: () -> Unit) {
    val x = animateFloatAsState(if (on) 1f else 0f, Mov.seleccionar, label = "int")
    // Al poner el dedo, la bolita se estira 1,25× hacia el lado al que va (como en iOS) y al soltar se desliza y recupera su forma
    var pr by remember { mutableStateOf(false) }
    val estira = animateFloatAsState(if (pr && !Est.reducido) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 700f), label = "intest")
    val bg by animateColorAsState(if (on) pal.live else pal.surface2, tween(180), label = "intbg")
    // Zona de toque de 48 dp alrededor del interruptor de 50 × 30
    Box(Modifier.size(width = 56.dp, height = 48.dp).semantics { contentDescription = desc; role = Role.Switch }
        .toque(alPresionar = { pr = it }) { Tacto.alternar(!on); onTap() }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = 50.dp, height = 30.dp).clip(CircleShape).background(bg).drawBehind {
            val m = 2.dp.toPx(); val d = 26.dp.toPx(); val extra = d * 0.25f * estira.value
            val v = x.value; val viaje = size.width - 2 * m - d
            val izq = m + viaje * v - extra * v
            drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(izq, m), androidx.compose.ui.geometry.Size(d + extra, d), androidx.compose.ui.geometry.CornerRadius(d / 2f))
        })
    }
}

@Composable fun Chip(t: String, pal: Pal, on: Boolean = false, modifier: Modifier = Modifier, onTap: () -> Unit) {
    Box(modifier.heightIn(min = 46.dp).clip(CircleShape).background(if (on) pal.ink else pal.chip).toque(t) { Tacto.tic(); onTap() }.padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center) { T(t, ts(13, 500, if (on) pal.inkOn else pal.text), max = 1) }
}

// ---------- Promedio ----------
@Composable
fun PantallaPromedio(m: Malla, a: Acciones) {
    val pal = paleta(); val c = m.calc
    Marco(m, a, "Promedio") {
        if (c == null) T("Cargando tus notas…", ts(14, 400, pal.dim), Modifier.padding(24.dp))
        else Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Resumen
            Tarjeta2(pal) {
                Eyebrow("PAPA · acumulado de la carrera", pal.faint)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Rueda(coma(c.papa), ts(60, 600, pal.text, -2.8f, tnum = true))
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Rueda(c.creds, ts(24, 600, pal.text, -0.8f, tnum = true))
                        T("créditos cursados", ts(12, 400, pal.dim), max = 1)
                    }
                }
                Spacer(Modifier.height(12.dp))
                val p by animateFloatAsState(((c.papa.toFloatOrNull() ?: 0f) / 5f).coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = 120f), label = "papa")
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(pal.surface2)) {
                    Box(Modifier.fillMaxWidth(p.coerceAtLeast(0.015f)).fillMaxHeight().clip(CircleShape).background(pal.ink))
                }
                Spacer(Modifier.height(6.dp))
                Row { T("0", ts(10, 500, pal.faint, mono = true)); Spacer(Modifier.weight(1f)); T("5,0", ts(10, 500, pal.faint, mono = true)) }
            }
            // Nivelación
            if (c.nivHay) Tarjeta2(pal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("¿Hiciste nivelación?", ts(16, 600, pal.text, -0.3f))
                        T("Cuenta como Semestre 0 en la malla", ts(12, 400, pal.dim))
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
                                        T("${n.c} créditos", ts(11, 400, pal.dim))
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
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(pal.ink).toque { Tacto.tic(); a.js("mallasNativo.calc.addSem()") }.padding(vertical = 17.dp),
                contentAlignment = Alignment.Center) { T("Añadir semestre", ts(15, 600, pal.inkOn)) }
            if (c.sems.isEmpty()) T("Agrega tus semestres y sus notas: el PAPA se calcula solo y las materias con nota aprobatoria quedan aprobadas en la malla.",
                ts(13, 400, pal.dim, lh = 19f), Modifier.padding(horizontal = 6.dp, vertical = 4.dp), align = TextAlign.Center)
        }
    }
}

@Composable
fun SemestreCalc(i: Int, s: CalcSem, pal: Pal, a: Acciones) {
    // Antes de quitar o agregar filas, lo que estabas escribiendo se guarda en su fila (no en la que ocupe su lugar)
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    Tarjeta2(pal) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TS("Semestre *${i + 1}*", 25, pal.text, Modifier.weight(1f), max = 1)
            Box(Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 10.dp, vertical = 6.dp)) { T("PAPI ${coma(s.papi)}", ts(11, 600, pal.text, 0.6f, true)) }
            Spacer(Modifier.width(6.dp))
            Redondo(BORRAR, pal, 44.dp, "Eliminar semestre ${i + 1}") { fm.clearFocus(true); a.js("mallasNativo.calc.delSem(${s.id})") }
        }
        if (s.mats.isNotEmpty()) Spacer(Modifier.height(8.dp))
        s.mats.forEachIndexed { j, mt ->
            if (j > 0) Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(1.dp).background(pal.border))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.chip).toque("$j${mt.mid}") { Est.picker = s.id to j }
                    .padding(start = 12.dp, end = 10.dp, top = 13.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(when { mt.custom -> "Otra / electiva libre"; mt.nombre.isNotBlank() -> mt.nombre; else -> "Elegir materia" },
                        ts(15, 500, if (mt.mid.isBlank()) pal.faint else pal.text), Modifier.weight(1f), max = 2)
                    Ico(P.chev, pal.faint, 16.dp)
                }
                if (mt.custom) Campo(mt.nombre, pal, "Nombre (ej. Deporte)", Modifier.fillMaxWidth()) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'nombre', ${JSONObject.quote(v)})") }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(mt.nota, pal, "Nota", Modifier.weight(1f), num = true) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'nota', ${JSONObject.quote(v)})") }
                    Campo(mt.creds, pal, "Créditos", Modifier.weight(1f), num = true, soloLectura = mt.fijo) { v -> a.js("mallasNativo.calc.upd(${s.id}, $j, 'creds', ${JSONObject.quote(v)})") }
                    Redondo(P.cerrar, pal, 44.dp, "Quitar materia") { fm.clearFocus(true); a.js("mallasNativo.calc.delMat(${s.id}, $j)") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Chip("+ Agregar materia", pal) { fm.clearFocus(true); a.js("mallasNativo.calc.addMat(${s.id})") }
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
                            T("${o.c} CR", ts(10, 500, pal.dim, 1f, true))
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
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Marca("Fundamentación", pal.F); Spacer(Modifier.width(6.dp)); T("FUNDAMENTACIÓN", ts(10, 500, pal.dim, 0.8f, true))
                Spacer(Modifier.width(14.dp))
                Marca("Disciplinar", pal.D); Spacer(Modifier.width(6.dp)); T("DISCIPLINAR", ts(10, 500, pal.dim, 0.8f, true))
                Spacer(Modifier.width(14.dp))
                Box(Modifier.size(7.dp).clip(CircleShape).background(pal.text)); Spacer(Modifier.width(6.dp)); T("OBLIGATORIA", ts(10, 500, pal.dim, 0.8f, true))
            }
            T("Toca una materia para ver sus cupos y grupos en el SIA.", ts(12, 400, pal.faint), Modifier.padding(horizontal = 6.dp))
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
            Box(Modifier.padding(top = 6.dp).size(width = 4.dp, height = 14.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(9.dp))
            T(g.t, ts(15, 600, pal.text, -0.2f, lh = 20f), Modifier.weight(1f))
        }
        if (g.texto.isNotBlank()) { Spacer(Modifier.height(8.dp)); T(g.texto, ts(13, 400, pal.dim, lh = 19f)) }
        if (g.mats.isNotEmpty()) {
            val req = g.req.toFloatOrNull()
            if (req != null && req > 0f) {
                val ok = g.mats.filter { it.ok }.sumOf { (it.c.toFloatOrNull() ?: 0f).toDouble() }.toFloat()
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("${ok.toInt()} / ${g.req} CR", ts(11, 600, pal.text, 0.6f, true))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(pal.surface2)) {
                        Box(Modifier.fillMaxWidth((ok / req).coerceIn(0.015f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
                    }
                }
                Spacer(Modifier.height(6.dp))
                T("Exigidos ${g.req} · obligatorios ${g.obl} · optativas ${g.opt}".uppercase(), ts(10, 500, pal.faint, 0.6f, true))
            }
            Spacer(Modifier.height(6.dp))
            g.mats.forEach { mt ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).semantics(mergeDescendants = true) {}
                    .toque(mt.id) { a.js("openCuposModal(${JSONObject.quote(mt.id)})") }.padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        if (mt.ok) Box(Modifier.size(16.dp).clip(CircleShape).background(pal.ink), contentAlignment = Alignment.Center) { Ico("M7 12.5l3 3 7-7", pal.inkOn, 12.dp, 2.4f) }
                        else if (mt.ob) Box(Modifier.size(7.dp).clip(CircleShape).background(pal.text))
                        else Box(Modifier.size(7.dp).clip(CircleShape).border(1.2.dp, pal.faint, CircleShape))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        T(mt.n, ts(14, 500, if (mt.ok) pal.dim else pal.text, lh = 18f), max = 2)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(mt.id, ts(10, 500, pal.faint, 0.8f, true))
                            if (mt.nosia) { Spacer(Modifier.width(8.dp)); T("NO ESTÁ EN EL SIA HOY", ts(9, 600, pal.late, 0.8f, true)) }
                        }
                    }
                    T(mt.c.ifBlank { "—" }, ts(13, 600, pal.dim, mono = true))
                }
            }
        }
        if (g.nota.isNotBlank()) { Spacer(Modifier.height(8.dp)); T(g.nota, ts(12, 400, pal.faint, lh = 17f)) }
    }
}

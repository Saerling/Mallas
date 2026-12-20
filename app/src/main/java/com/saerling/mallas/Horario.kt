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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.animation.core.animateFloat

// =================================================================================================
// Horario nativo: planes A/B/C, semana dibujada, materias con sus grupos del SIA y búsqueda.
// =================================================================================================

@androidx.compose.runtime.Immutable data class HorSlot(val d: String, val s: Int, val e: Int, val salon: String, val t: String)
@androidx.compose.runtime.Immutable data class HorItem(val key: String, val codigo: String, val nombre: String, val grupo: String, val profes: String, val cupos: Int, val ausente: Boolean,
                   val cred: Int, val conf: Boolean, val slots: List<HorSlot>)
@androidx.compose.runtime.Immutable data class HorPlan(val p: String, val n: Int, val cred: Int, val cruces: Int, val llenos: Int, val solo: List<String>)
@androidx.compose.runtime.Immutable data class HorGrupo(val i: Int, val key: String, val grupo: String, val profes: String, val cupos: Int, val sinHorario: Boolean, val enHor: Boolean,
                    val fav: Boolean, val cruces: List<String>, val slots: List<String>)
@androidx.compose.runtime.Immutable data class HorMat(val codigo: String, val nombre: String, val open: Boolean, val err: String, val cargando: Boolean, val enHor: Boolean, val grupos: List<HorGrupo>)
@androidx.compose.runtime.Immutable data class HorBusq(val id: String, val nombre: String, val libre: String)
@androidx.compose.runtime.Immutable data class Hor(val plan: String, val mejor: String, val estado: String, val soloFav: Boolean, val sinCruce: Boolean, val pares: List<String>,
               val planes: List<HorPlan>, val items: List<HorItem>, val lista: List<HorMat>, val busq: List<HorBusq>)

private fun org.json.JSONArray?.textos(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }
private fun <T> org.json.JSONArray?.objs(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it)?.let(f) }

fun parseHor(o: JSONObject) = Hor(o.optString("plan", "A"), o.optString("mejor"), o.optString("estado"), o.optBoolean("soloFav"), o.optBoolean("sinCruce"),
    o.optJSONArray("pares").textos(),
    o.optJSONArray("planes").objs { HorPlan(it.optString("p"), it.optInt("n"), it.optInt("cred"), it.optInt("cruces"), it.optInt("llenos"), it.optJSONArray("solo").textos()) },
    o.optJSONArray("items").objs { h -> HorItem(h.optString("key"), h.optString("codigo"), h.optString("nombre"), h.optString("grupo"), h.optString("profes"), h.optInt("cupos", -1),
        h.optBoolean("ausente"), h.optInt("cred"), h.optBoolean("conf"),
        h.optJSONArray("slots").objs { HorSlot(it.optString("d"), it.optInt("s"), it.optInt("e"), it.optString("salon"), it.optString("t")) }) },
    o.optJSONArray("lista").objs { e -> HorMat(e.optString("codigo"), e.optString("nombre"), e.optBoolean("open"), e.optString("err"), e.optBoolean("cargando"), e.optBoolean("enHor"),
        e.optJSONArray("grupos").objs { g -> HorGrupo(g.optInt("i"), g.optString("key"), g.optString("grupo"), g.optString("profes"), g.optInt("cupos", -1),
            g.optBoolean("sinHorario"), g.optBoolean("enHor"), g.optBoolean("fav"), g.optJSONArray("cruces").textos(), g.optJSONArray("slots").textos()) }) },
    o.optJSONArray("busq").objs { HorBusq(it.optString("id"), it.optString("nombre"), it.optString("libre")) })

private val DIAS = listOf("LUN" to "Lun", "MAR" to "Mar", "MIE" to "Mié", "JUE" to "Jue", "VIE" to "Vie", "SAB" to "Sáb")
private fun q(s: String) = JSONObject.quote(s)

/** Color suave y estable para cada materia (mismo código, mismo color). */
fun colorMateria(codigo: String, dark: Boolean): Color {
    var h = 0; codigo.forEach { h = (h * 31 + it.code) % 360 }
    val hsv = floatArrayOf(h.toFloat(), if (dark) 0.42f else 0.22f, if (dark) 0.42f else 0.97f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

@Composable
fun PantallaHorario(m: Malla, a: Acciones) {
    val pal = paleta(); val h = m.hor
    val clip = LocalClipboardManager.current
    var comparar by remember { mutableStateOf(false) }
    val foco = androidx.compose.ui.platform.LocalFocusManager.current
    // Al salir del Horario se olvida la búsqueda (así la página no la recalcula en otras pestañas)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { a.js("mallasNativo.hor.q('')") } }
    Marco(m, a, "Horario") {
        if (h == null) { T("Cargando tu horario…", ts(14, 400, pal.dim), Modifier.padding(24.dp)); return@Marco }
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Planes
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(pal.chip).padding(4.dp)) {
                h.planes.forEach { p ->
                    val on = p.p == h.plan
                    Column(Modifier.weight(1f).clip(CircleShape).background(if (on) pal.surface else Color.Transparent).toque(p.p) { a.js("mallasNativo.hor.plan(${q(p.p)})") }
                        .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T("Plan ${p.p}", ts(13, if (on) 600 else 500, if (on) pal.text else pal.dim), max = 1)
                        T(if (p.n == 0) "vacío" else "${p.n} mat · ${p.cred} cr", ts(10, 500, pal.faint, 0.4f, true), max = 1)
                    }
                }
            }
            val tot = h.items.sumOf { it.cred }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("${h.items.size} materias · $tot créditos", ts(13, 500, pal.dim), Modifier.weight(1f))
                if (h.estado.isNotBlank()) T(h.estado, ts(11, 500, pal.faint), max = 2)
            }
            val ausentes = h.items.filter { it.ausente }
            if (ausentes.isNotEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.late.copy(alpha = 0.14f)).padding(12.dp)) {
                T("Ya no aparece en el SIA: " + ausentes.joinToString(" · ") { "${it.nombre} (${it.grupo})" }, ts(13, 500, pal.late, lh = 18f))
            }
            if (h.pares.isNotEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.alert.copy(alpha = 0.12f)).padding(12.dp)) {
                T("Se cruzan: " + h.pares.joinToString(" · "), ts(13, 500, pal.alert, lh = 18f))
            }
            Semana(h, pal)
            // Herramientas
            val herramientas: List<@Composable () -> Unit> = listOf(
                @Composable { Chip("Actualizar cupos", pal) { a.js("mallasNativo.hor.refrescar()") } },
                @Composable { Chip("Copiar", pal) {
                    if (h.items.isNotEmpty()) {
                        val txt = "Horario · Plan ${h.plan}\n" + h.items.joinToString("\n") { "• ${it.nombre} — ${it.grupo}${if (it.profes.isNotBlank()) " (${it.profes})" else ""}: " +
                            it.slots.joinToString(", ") { s -> s.t }.ifBlank { "Sin horario registrado" } } + "\nTotal: $tot créditos"
                        clip.setText(AnnotatedString(txt)); Est.aviso = "Horario copiado" to ""; Est.avisoN++
                    }
                } },
                @Composable { Chip(if (comparar) "Ocultar comparación" else "Comparar planes", pal, comparar) { comparar = !comparar } },
                @Composable { Chip("Vaciar", pal) { a.js("mallasNativo.hor.vaciar()") } }
            )
            FlujoFilas(herramientas)
            AnimatedVisibility(comparar) { Comparar(h, pal, a) }
            // Materias y grupos
            Spacer(Modifier.height(6.dp))
            Eyebrow("Tus materias", pal.faint, Modifier.padding(start = 6.dp))
            var busca by remember { mutableStateOf("") }
            Campo(busca, pal, "Agregar materia: nombre o código", Modifier.fillMaxWidth()) { busca = it; a.js("mallasNativo.hor.q(${q(it)})") }
            if (busca.isNotBlank()) Tarjeta2(pal) {
                val cod = busca.trim()
                if (cod.length >= 4 && cod.all { it.isDigit() } && h.busq.none { it.id == cod }) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(cod) { foco.clearFocus(); busca = ""; a.js("mallasNativo.hor.agregar(${q(cod)})") }
                        .padding(vertical = 11.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("Buscar el código $cod en el SIA", ts(14, 500, pal.text), Modifier.weight(1f)); Ico("M12 5v14M5 12h14", pal.text, 18.dp)
                    }
                } else if (h.busq.isEmpty()) T("Nada con ese nombre en la malla, las agrupaciones o la libre elección que ya cargaste.", ts(13, 400, pal.dim, lh = 18f))
                h.busq.forEach { b ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(b.id) { foco.clearFocus(); busca = ""; a.vibrar(8); a.js("mallasNativo.hor.agregar(${q(b.id)})") }
                        .padding(vertical = 11.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T(b.nombre, ts(14, 500, pal.text), max = 2)
                            T(b.id + if (b.libre.isNotBlank()) " · ${b.libre}" else "", ts(10, 500, pal.faint, 0.6f, true), max = 1)
                        }
                        Ico("M12 5v14M5 12h14", pal.text, 18.dp)
                    }
                }
            }
            if (h.lista.isEmpty()) T("Busca una materia arriba: verás sus grupos con cupos, profesores y horario, y con un toque la pones en tu semana.",
                ts(13, 400, pal.dim, lh = 19f), Modifier.padding(horizontal = 6.dp))
            h.lista.forEach { mt -> key(mt.codigo) { MateriaHorario(mt, h, pal, a) } }
        }
    }
}

@Composable
fun Semana(h: Hor, pal: Pal) {
    val dias = DIAS.filter { d -> d.first != "SAB" || h.items.any { it.slots.any { s -> s.d == "SAB" } } }
    val todas = h.items.flatMap { it.slots }
    val h0 = minOf(7, (todas.minOfOrNull { it.s } ?: 420) / 60)
    val h1 = maxOf(18, ((todas.maxOfOrNull { it.e } ?: 1080) + 59) / 60)
    val alto = 46.dp
    Tarjeta2(pal) {
        Row {
            Spacer(Modifier.width(30.dp))
            dias.forEach { d -> T(d.second.uppercase(), ts(10, 600, pal.faint, 0.8f, true), Modifier.weight(1f), align = TextAlign.Center) }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.height(alto * (h1 - h0))) {
            Column(Modifier.width(30.dp)) {
                (h0 until h1).forEach { hr -> Box(Modifier.height(alto)) { T("%02d".format(hr), ts(9, 500, pal.faint, mono = true)) } }
            }
            dias.forEach { d ->
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 1.5.dp).drawBehind {
                    val paso = alto.toPx()
                    for (k in 0..(h1 - h0)) drawLine(pal.border, Offset(0f, k * paso), Offset(size.width, k * paso), 1f)
                }) {
                    h.items.forEach { it2 ->
                        it2.slots.filter { it.d == d.first && it.e > it.s }.forEach { s ->
                            val c = colorMateria(it2.codigo, Est.dark)
                            val y = alto * ((s.s - h0 * 60) / 60f); val alt = alto * ((s.e - s.s) / 60f)
                            Column(Modifier.offset(y = y).fillMaxWidth().height(alt).padding(vertical = 1.dp).clip(RoundedCornerShape(9.dp)).background(c)
                                .border(if (it2.conf) 1.5.dp else 0.dp, if (it2.conf) pal.alert else Color.Transparent, RoundedCornerShape(9.dp))
                                .semantics { contentDescription = "${it2.nombre}, ${s.t}" }
                                .toque(it2.key + s.d + s.s) { Est.horDet = it2.key }.padding(horizontal = 4.dp, vertical = 4.dp)) {
                                val tc = if (Est.dark) Color.White else Color(0xFF1C1C1F)
                                T(it2.nombre, ts(9, 600, tc, lh = 11f), max = 3)
                                if (s.salon.isNotBlank()) T(s.salon, ts(8, 500, tc.copy(alpha = 0.75f), mono = true), max = 1)
                            }
                        }
                    }
                }
            }
        }
        if (h.items.isEmpty()) T("Tu semana está libre. Agrega materias abajo.", ts(12, 400, pal.faint), Modifier.padding(top = 8.dp))
    }
}

@Composable
fun Comparar(h: Hor, pal: Pal, a: Acciones) {
    val usados = h.planes.filter { it.n > 0 }
    Tarjeta2(pal) {
        if (usados.size < 2) { T("Arma al menos dos planes para compararlos.", ts(13, 400, pal.dim)); return@Tarjeta2 }
        usados.forEachIndexed { i, p ->
            if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(pal.border))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(p.p) { a.js("mallasNativo.hor.plan(${q(p.p)})") }.padding(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("Plan ${p.p}", ts(15, 600, pal.text), Modifier.weight(1f))
                    if (p.p == h.mejor) Box(Modifier.clip(CircleShape).background(pal.live.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp)) { T("MEJOR", ts(9, 600, pal.live, 1f, true)) }
                    if (p.p == h.plan) { Spacer(Modifier.width(6.dp)); T("ACTUAL", ts(9, 600, pal.faint, 1f, true)) }
                }
                T("${p.n} materias · ${p.cred} créditos · " + (if (p.cruces > 0) "${p.cruces} cruces" else "sin cruces") + " · ${p.llenos} llenos", ts(12, 400, if (p.cruces > 0) pal.alert else pal.dim))
                if (p.solo.isNotEmpty()) T("Solo aquí: " + p.solo.joinToString(", "), ts(12, 400, pal.faint, lh = 17f))
            }
        }
    }
}

@Composable
fun MateriaHorario(mt: HorMat, h: Hor, pal: Pal, a: Acciones) {
    Tarjeta2(pal) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(colorMateria(mt.codigo, Est.dark)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).toque(mt.codigo + mt.open) { a.js("mallasNativo.hor.abrir(${q(mt.codigo)})") }.padding(vertical = 6.dp)) {
                T(mt.nombre, ts(15, 600, pal.text, -0.2f), max = 2)
                T(mt.codigo + if (mt.enHor) " · en tu horario" else "", ts(10, 500, pal.faint, 0.6f, true))
            }
            Redondo(if (mt.open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6", pal, 44.dp, if (mt.open) "Cerrar grupos" else "Ver grupos") { a.js("mallasNativo.hor.abrir(${q(mt.codigo)})") }
            Spacer(Modifier.width(6.dp))
            Redondo(P.cerrar, pal, 44.dp, "Quitar ${mt.nombre}") { a.js("mallasNativo.hor.quitarMateria(${q(mt.codigo)})") }
        }
        AnimatedVisibility(mt.open) {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("♥ Favoritos", pal, h.soloFav) { a.js("mallasNativo.hor.flag('fav')") }
                    Chip("Sin cruces", pal, h.sinCruce) { a.js("mallasNativo.hor.flag('cruce')") }
                }
                when {
                    mt.err.isNotBlank() && mt.grupos.isEmpty() -> Column {
                        T("No pude consultar el SIA: ${mt.err}", ts(13, 500, pal.alert, lh = 18f))
                        Spacer(Modifier.height(8.dp)); Chip("Reintentar", pal) { a.js("mallasNativo.hor.reintentar(${q(mt.codigo)})") }
                    }
                    mt.cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "carga")
                        val al by t.animateFloat(0.3f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "al")
                        Box(Modifier.size(8.dp).graphicsLayer { alpha = al }.clip(CircleShape).background(pal.text))
                        Spacer(Modifier.width(10.dp))
                        T("Consultando el SIA… la primera vez puede tardar hasta 45 s.", ts(13, 400, pal.dim, lh = 18f))
                    }
                    mt.grupos.isEmpty() -> T("No hay grupos ofertados para esta materia.", ts(13, 400, pal.dim))
                    else -> {
                        var fg by remember { mutableStateOf("") }
                        if (mt.grupos.size > 3) Campo(fg, pal, "Filtrar por grupo, profesor o día", Modifier.fillMaxWidth()) { fg = it }
                        val fq = sinTildes(fg.trim())
                        val vis = mt.grupos.filter { (!h.soloFav || it.fav) && (!h.sinCruce || it.cruces.isEmpty()) &&
                            (fq.isEmpty() || sinTildes(it.grupo + " " + it.profes + " " + it.slots.joinToString(" ")).contains(fq)) }
                        if (vis.isEmpty()) T("Ningún grupo coincide con el filtro.", ts(13, 400, pal.dim))
                        vis.forEach { g -> GrupoFila(mt.codigo, g, pal, a) }
                    }
                }
            }
        }
    }
}

@Composable
fun GrupoFila(code: String, g: HorGrupo, pal: Pal, a: Acciones) {
    val lleno = g.cupos == 0
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (g.enHor) pal.ink else pal.surface2)
        .toque(g.key + g.enHor, enabled = !g.sinHorario) { a.vibrar(8); a.js("mallasNativo.hor.grupo(${q(code)}, ${g.i}, ${q(g.key)})") }.padding(12.dp), verticalAlignment = Alignment.Top) {
        val tc = if (g.enHor) pal.inkOn else pal.text
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(g.grupo, ts(14, 600, tc), max = 1)
                Spacer(Modifier.width(8.dp))
                val (ct, cc) = when { g.cupos < 0 -> "SIN DATOS" to tc.copy(alpha = 0.6f); lleno -> "LLENO" to pal.alert; else -> "${g.cupos} CUPOS" to (if (g.enHor) tc else pal.live) }
                T(ct, ts(10, 600, cc, 0.8f, true))
            }
            T(g.profes, ts(12, 400, tc.copy(alpha = 0.75f)), max = 2)
            if (g.slots.isEmpty()) T("Sin horario: no se puede poner en la semana", ts(11, 500, tc.copy(alpha = 0.6f)))
            g.slots.forEach { T(it, ts(11, 500, tc.copy(alpha = 0.8f), mono = true), max = 1) }
            if (g.cruces.isNotEmpty()) T("Se cruza con " + g.cruces.joinToString(", "), ts(11, 600, pal.late))
        }
        Box(Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = if (g.fav) "Quitar de favoritos" else "Marcar como favorito"; role = Role.Button }
            .toque(g.key + "fav" + g.fav) { a.js("mallasNativo.hor.fav(${q(code)}, ${q(g.key)})") }, contentAlignment = Alignment.Center) {
            T(if (g.fav) "♥" else "♡", ts(18, 500, if (g.fav) pal.alert else tc.copy(alpha = 0.6f)))
        }
    }
}

/** Hoja con el detalle de una clase de la semana. */
@Composable
fun HojaClase(h: Hor?, pal: Pal, a: Acciones) {
    val it = h?.items?.firstOrNull { x -> x.key == Est.horDet }
    var ultimo by remember { mutableStateOf<HorItem?>(null) }
    if (it != null) ultimo = it
    val c = ultimo
    HojaBase(it != null, pal, { Est.horDet = null }) {
        if (c != null) {
            Eyebrow(c.codigo + " · " + c.grupo, pal.faint)
            Spacer(Modifier.height(4.dp))
            TS(c.nombre, 28, pal.text, md = false)
            Spacer(Modifier.height(10.dp))
            if (c.profes.isNotBlank()) T(c.profes, ts(14, 400, pal.dim))
            c.slots.forEach { s -> T(s.t + if (s.salon.isNotBlank()) " · ${s.salon}" else "", ts(13, 500, pal.text, mono = true)) }
            T("${c.cred} créditos · " + when { c.cupos < 0 -> "cupos sin datos"; c.cupos == 0 -> "grupo lleno"; else -> "${c.cupos} cupos" } +
                if (c.ausente) " · este grupo ya no aparece en el SIA" else "", ts(12, 400, if (c.ausente || c.cupos == 0) pal.alert else pal.dim))
            if (c.conf) T("Se cruza con otra materia de tu horario", ts(12, 600, pal.alert))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ver cupos en el SIA", pal, modifier = Modifier.weight(1f)) { Est.horDet = null; a.js("openCuposModal(${q(c.codigo)})") }
                Chip("Quitar", pal, true, Modifier.weight(1f)) { Est.horDet = null; a.js("mallasNativo.hor.quitar(${q(c.key)})") }
            }
        }
    }
}

// =================================================================================================
// Libre elección nativa: el catálogo del SIA lo trae y filtra la página; aquí se busca y se toca.
// =================================================================================================
@androidx.compose.runtime.Immutable data class LibFuente(val v: String, val t: String)
@androidx.compose.runtime.Immutable data class LibItem(val i: Int, val codigo: String, val nombre: String, val cred: String, val sin: Boolean)
@androidx.compose.runtime.Immutable data class Lib(val fuente: String, val fuentes: List<LibFuente>, val q: String, val ocultar: Boolean, val estado: String, val cargando: Boolean, val total: Int, val items: List<LibItem>)

fun parseLib(o: JSONObject) = Lib(o.optString("fuente"), o.optJSONArray("fuentes").objs { LibFuente(it.optString("v"), it.optString("t")) }, o.optString("q"),
    o.optBoolean("ocultar"), o.optString("estado"), o.optBoolean("cargando"), o.optInt("total"),
    o.optJSONArray("items").objs { LibItem(it.optInt("i"), it.optString("codigo"), it.optString("nombre"), it.optString("cred"), it.optBoolean("sin")) })

@Composable
fun PantallaLibre(m: Malla, a: Acciones) {
    val pal = paleta(); val l = m.lib
    var fuentesAbiertas by remember { mutableStateOf(false) }
    Marco(m, a, "Libre") {
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.chip).toque { a.js("openGrado()") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("¿Prácticas o pasantía?", ts(14, 600, pal.text))
                    T("Tus créditos de libre elección también sirven. Mira las modalidades de grado.", ts(12, 400, pal.dim, lh = 17f))
                }
                Ico(P.chev, pal.faint, 16.dp)
            }
            if (l == null) { T("Abriendo el catálogo…", ts(14, 400, pal.dim), Modifier.padding(12.dp)); return@Column }
            // Fuente del catálogo
            val actual = l.fuentes.firstOrNull { it.v == l.fuente }?.t ?: "Catálogo"
            Tarjeta2(pal) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(fuentesAbiertas) { fuentesAbiertas = !fuentesAbiertas }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Eyebrow("Catálogo del SIA", pal.faint); T(actual, ts(15, 600, pal.text), max = 2) }
                    Ico(if (fuentesAbiertas) "M6 15l6-6 6 6" else "M6 9l6 6 6-6", pal.faint, 18.dp)
                }
                AnimatedVisibility(fuentesAbiertas) {
                    Column(Modifier.padding(top = 6.dp)) {
                        l.fuentes.forEach { f ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(f.v) { fuentesAbiertas = false; a.js("mallasNativo.lib.fuente(${JSONObject.quote(f.v)})") }
                                .padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(f.t, ts(14, if (f.v == l.fuente) 600 else 400, if (f.v == l.fuente) pal.text else pal.dim), Modifier.weight(1f))
                                if (f.v == l.fuente) Ico("M5 12.5l4.5 4.5L19 7.5", pal.text, 16.dp, 2.2f)
                            }
                        }
                    }
                }
            }
            Campo(l.q, pal, "Buscar por nombre o código", Modifier.fillMaxWidth()) { a.js("mallasNativo.lib.q(${JSONObject.quote(it)})") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Ocultar sin programar", ts(14, 500, pal.text), Modifier.weight(1f))
                Interruptor(l.ocultar, pal, "Ocultar asignaturas sin programar") { a.js("mallasNativo.lib.ocultar(${!l.ocultar})") }
                Spacer(Modifier.width(10.dp))
                Chip("Actualizar", pal) { a.js("mallasNativo.lib.actualizar()") }
            }
            if (l.estado.isNotBlank() && !l.cargando) T(l.estado, ts(12, 400, pal.faint, lh = 17f), Modifier.padding(horizontal = 4.dp))
            if (l.cargando) Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "lib")
                val al by t.animateFloat(0.3f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "al")
                Box(Modifier.size(8.dp).graphicsLayer { alpha = al }.clip(CircleShape).background(pal.text))
                Spacer(Modifier.width(10.dp))
                T("Consultando el catálogo del SIA… la primera vez puede tardar.", ts(13, 400, pal.dim))
            }
            if (!l.cargando && l.items.isEmpty() && l.estado.isNotBlank() && !l.estado.contains("⚠"))
                T(if (l.q.isNotBlank() || l.ocultar) "Sin resultados para ese filtro." else "El SIA no tiene asignaturas en este filtro.", ts(13, 400, pal.dim), Modifier.padding(horizontal = 4.dp))
            if (l.items.isNotEmpty()) Tarjeta2(pal) {
                l.items.forEachIndexed { k, it ->
                    if (k > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(it.codigo) { a.js("mallasNativo.lib.abrir(${it.i}, ${JSONObject.quote(it.codigo)})") }.padding(vertical = 11.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T(it.nombre, ts(14, 500, pal.text, lh = 18f), max = 2)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(it.codigo, ts(10, 500, pal.faint, 0.8f, true))
                                if (it.sin) { Spacer(Modifier.width(8.dp)); T("SIN PROGRAMAR", ts(9, 600, pal.late, 0.8f, true)) }
                            }
                        }
                        T(it.cred.ifBlank { "—" }, ts(13, 600, pal.dim, mono = true))
                    }
                }
            }
            // Hasta 180 a la vista (una lista más larga se traba); para el resto, la búsqueda
            if (l.total > l.items.size && l.items.size < 180) Chip("Mostrar más (${l.total - l.items.size} restantes)", pal, modifier = Modifier.fillMaxWidth()) { a.js("mallasNativo.lib.mas()") }
            else if (l.total > l.items.size) T("Hay ${l.total - l.items.size} más: escribe arriba para encontrarlas.", ts(12, 400, pal.faint), Modifier.fillMaxWidth().padding(vertical = 8.dp), align = TextAlign.Center)
        }
    }
}

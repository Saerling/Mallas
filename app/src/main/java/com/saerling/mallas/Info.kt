@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.saerling.mallas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf

// =================================================================================================
// Info nativa: semestre con cuenta atrás, calendario académico y las tarjetas de la página como bloques.
// Cada toque se le pasa al elemento real de la página, así ninguna función se pierde.
// =================================================================================================

@androidx.compose.runtime.Immutable data class IAcc(val t: String, val id: String, val on: Boolean, val dis: Boolean, val tel: Boolean, val url: Boolean, val cp: String)
@androidx.compose.runtime.Immutable data class IBloque(val k: String, val t: String = "", val id: String = "", val c: String = "", val on: Boolean = false, val past: Boolean = false, val ok: Boolean = false,
                   val ph: String = "", val v: String = "", val pct: Float = 0f, val l: String = "", val a: List<IAcc> = emptyList(), val filas: List<Triple<Boolean, String, List<String>>> = emptyList())
@androidx.compose.runtime.Immutable data class ITarjeta(val id: String, val emerg: Boolean, val b: List<IBloque>)
@androidx.compose.runtime.Immutable data class ICelda(val wk: String?, val cur: Boolean, val n: String, val out: Boolean, val insem: Boolean, val hoy: Boolean, val sel: Boolean, val ev: String, val dots: List<String>, val id: String)
@androidx.compose.runtime.Immutable data class IEv(val t: String, val c: String, val f: String = "", val rel: String = "", val id: String = "")
@androidx.compose.runtime.Immutable data class ICal(val titulo: String, val mes: String, val prev: Pair<String, Boolean>?, val next: Pair<String, Boolean>?, val hoy: String, val com: IAcc?, val celdas: List<ICelda>,
                val ley: List<IEv>, val fecha: String, val sub: String, val evs: List<IEv>, val nada: String, val prox: List<IEv>, val proxNada: String = "")
@androidx.compose.runtime.Immutable data class IHero(val nombre: String, val fase: String, val wk: List<Int>, val pct: Float, val lbl: String, val nota: String, val target: Long)
@androidx.compose.runtime.Immutable data class Info(val hero: IHero?, val cal: ICal?, val tarjetas: List<ITarjeta>)

private fun <T> JSONArray?.os(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it)?.let(f) }
private fun acc(o: JSONObject) = IAcc(o.optString("t"), o.optString("id"), o.optBoolean("on"), o.optBoolean("dis"), o.optBoolean("tel"), o.optBoolean("url"), o.optString("cp"))
private fun par(o: JSONObject?) = o?.let { it.optString("id") to it.optBoolean("dis") }

fun parseInfo(o: JSONObject): Info {
    val h = o.optJSONObject("hero")?.let { IHero(it.optString("nombre"), it.optString("fase"), it.optJSONArray("wk").let { a -> if (a == null) emptyList() else (0 until a.length()).map { i -> a.optInt(i) } },
        it.optDouble("pct", 0.0).toFloat(), it.optString("lbl"), it.optString("nota"), it.optLong("target")) }
    val c = o.optJSONObject("cal")?.let { c ->
        val det = c.optJSONObject("det")
        ICal(c.optString("titulo"), c.optString("mes"), par(c.optJSONObject("prev")), par(c.optJSONObject("next")), c.optString("hoy"), c.optJSONObject("com")?.let(::acc),
            c.optJSONArray("celdas").os { d -> if (d.has("wk")) ICelda(d.optString("wk"), d.optBoolean("cur"), "", false, false, false, false, "", emptyList(), "")
                else ICelda(null, false, d.optString("n"), d.optBoolean("out"), d.optBoolean("insem"), d.optBoolean("hoy"), d.optBoolean("sel"), d.optString("ev"),
                    d.optJSONArray("dots").let { a -> if (a == null) emptyList() else (0 until a.length()).map { i -> a.optString(i) } }, d.optString("id")) },
            c.optJSONArray("ley").os { IEv(it.optString("t"), it.optString("c")) },
            det?.optString("fecha") ?: "", det?.optString("sub") ?: "", det?.optJSONArray("evs").os { IEv(it.optString("t"), it.optString("c")) }, det?.optString("nada") ?: "",
            c.optJSONArray("prox").os { IEv(it.optString("t"), it.optString("c"), it.optString("f"), it.optString("rel"), it.optString("id")) }, c.optString("proxNada"))
    }
    val t = o.optJSONArray("tarjetas").os { tj -> ITarjeta(tj.optString("id"), tj.optBoolean("emerg"), tj.optJSONArray("b").os { b ->
        IBloque(b.optString("k"), b.optString("t"), b.optString("id"), b.optString("c"), b.optBoolean("on"), b.optBoolean("past"), b.optBoolean("ok"), b.optString("ph"), b.optString("v"),
            b.optDouble("pct", 0.0).toFloat(), b.optString("l"), b.optJSONArray("a").os(::acc),
            b.optJSONArray("filas").os { f -> Triple(f.optBoolean("head"), f.optString("cls"), f.optJSONArray("c").let { a -> if (a == null) emptyList() else (0 until a.length()).map { i -> a.optString(i) } }) })
    }) }
    return Info(h, c, t)
}

private fun col(hex: String, def: Color) = colorDe(hex) ?: def

@Composable
fun PantallaInfo(m: Malla, a: Acciones) {
    val pal = paleta(); val inf = m.info
    Marco(m, a, "Info") {
        // El esqueleto se disuelve mientras las tarjetas reales aparecen en el mismo sitio (doble fundido, como el Placeholder de Lawnchair)
        androidx.compose.animation.Crossfade(inf == null, animationSpec = tween(320, easing = SALIDA), label = "esqueleto") { cargando ->
        val inf = m.info
        if (cargando || inf == null) { Esqueleto(pal); return@Crossfade }
        // Si la tarjeta pedida no existe, el pedido se olvida para no desplazar luego por sorpresa
        LaunchedEffect(Est.anclaN) { kotlinx.coroutines.delay(1500); Est.ancla = null }
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            inf.hero?.let { Semestre(it, pal) }
            inf.cal?.let { Calendario(it, pal, a) }
            inf.tarjetas.forEach { tj -> key(tj.id) {
                // Si la página pide llevar la vista a esta tarjeta (p. ej. «Ver grado»), se desplaza hasta ella
                val req = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                var alto by remember { mutableIntStateOf(0) }
                LaunchedEffect(Est.anclaN) { if (Est.ancla == tj.id) { kotlinx.coroutines.delay(320); req.bringIntoView(androidx.compose.ui.geometry.Rect(0f, -120f, 1f, alto + 600f)); Est.ancla = null } }
                Box(Modifier.bringIntoViewRequester(req).onSizeChanged { alto = it.height }) { TarjetaInfo(tj, pal, a) }
            } }
        }
        }
    }
}

@Composable
fun Semestre(h: IHero, pal: Pal) {
    Tarjeta2(pal) {
        Eyebrow("Semestre académico", pal.faint)
        Rueda(h.nombre, ts(46, 600, pal.text, -2f, tnum = true))
        if (h.fase.isNotBlank()) Box(Modifier.padding(top = 4.dp).clip(CircleShape).background(pal.chip).padding(horizontal = 10.dp, vertical = 6.dp)) { T(h.fase, ts(12, 500, pal.text)) }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            h.wk.forEach { w -> Box(Modifier.weight(1f).height(if (w == 2) 12.dp else 8.dp).clip(CircleShape).background(when (w) { 2 -> pal.late; 1 -> pal.ink; else -> pal.surface2 })) }
        }
        Spacer(Modifier.height(6.dp))
        Row { T("SEM 1", ts(9, 500, pal.faint, 0.8f, true)); Spacer(Modifier.weight(1f)); T("SEM ${h.wk.size}", ts(9, 500, pal.faint, 0.8f, true)) }
        Spacer(Modifier.height(8.dp))
        val p by animateFloatAsState(h.pct / 100f, spring(dampingRatio = 0.9f, stiffness = 120f), label = "sem")
        Box(Modifier.fillMaxWidth().height(6.dp).haloPunta(pal.late) { p }) { Box(Modifier.fillMaxSize().clip(CircleShape).background(pal.surface2)) { Box(Modifier.fillMaxWidth(p.coerceIn(0.01f, 1f)).fillMaxHeight().clip(CircleShape).background(pal.late)) } }
        T("${"%.1f".format(h.pct).replace('.', ',')} % del semestre transcurrido", ts(11, 500, pal.dim), Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(16.dp))
        Eyebrow(h.lbl, pal.late)
        Spacer(Modifier.height(8.dp))
        CuentaAtras(h.target, pal)
        if (h.nota.isNotBlank()) T(h.nota, ts(12, 400, pal.dim), Modifier.padding(top = 8.dp))
    }
}

/** Solo los números cambian cada segundo (no toda la tarjeta); al llegar a cero el reloj se detiene. */
@Composable
fun CuentaAtras(target: Long, pal: Pal) {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(target) { while (target > 0L && ahora < target) { kotlinx.coroutines.delay(1000 - System.currentTimeMillis() % 1000); ahora = System.currentTimeMillis() } }
    val ms = (target - ahora).coerceAtLeast(0L)
    val vals = if (target == 0L) listOf("0", "00", "00", "00") else listOf((ms / 86_400_000).toString(), "%02d".format(ms / 3_600_000 % 24), "%02d".format(ms / 60_000 % 60), "%02d".format(ms / 1000 % 60))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("días", "horas", "min", "seg").forEachIndexed { i, l ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(pal.surface2).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T(vals[i], ts(26, 600, pal.text, -0.8f, true), max = 1)
                T(l.uppercase(), ts(9, 500, pal.faint, 1f, true))
            }
        }
    }
}

@Composable
fun Calendario(c: ICal, pal: Pal, a: Acciones) {
    fun tocar(id: String) { if (id.isNotBlank()) a.js("mallasNativo.info.tocar(${JSONObject.quote(id)})") }
    Tarjeta2(pal) {
        Eyebrow("Calendario académico", pal.faint)
        T(c.titulo.ifBlank { "Calendario" }, ts(18, 600, pal.text, -0.4f), max = 2)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            c.prev?.let { (id, dis) -> Box(Modifier.size(44.dp).clip(CircleShape).background(pal.chip).toque(id, enabled = !dis) { tocar(id) }, contentAlignment = Alignment.Center) { Ico("M15 6l-6 6 6 6", if (dis) pal.faint else pal.text, 18.dp) } }
            T(c.mes, ts(16, 600, pal.text), Modifier.weight(1f), align = TextAlign.Center)
            c.next?.let { (id, dis) -> Box(Modifier.size(44.dp).clip(CircleShape).background(pal.chip).toque(id, enabled = !dis) { tocar(id) }, contentAlignment = Alignment.Center) { Ico(P.chev, if (dis) pal.faint else pal.text, 18.dp) } }
            if (c.hoy.isNotBlank()) { Spacer(Modifier.width(6.dp)); Chip("Hoy", pal) { tocar(c.hoy) } }
        }
        c.com?.let { cm -> Spacer(Modifier.height(8.dp)); Chip(cm.t.ifBlank { "Fechas de solicitudes" }, pal, cm.on) { tocar(cm.id) } }
        Spacer(Modifier.height(10.dp))
        Row { listOf("SEM", "D", "L", "M", "M", "J", "V", "S").forEach { T(it, ts(9, 600, pal.faint, 0.6f, true), Modifier.weight(1f), align = TextAlign.Center) } }
        c.celdas.chunked(8).forEach { fila ->
            Row(Modifier.padding(vertical = 2.dp)) {
                fila.forEach { d ->
                    if (d.wk != null) Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) { T(d.wk, ts(10, 600, if (d.cur) pal.late else pal.faint, mono = true)) }
                    else Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(RoundedCornerShape(10.dp))
                        .background(when { d.sel -> pal.ink; d.ev.isNotBlank() -> col(d.ev, pal.chip).copy(alpha = 0.22f); d.insem -> pal.surface2; else -> Color.Transparent })
                        .border(if (d.hoy && !d.sel) 1.5.dp else 0.dp, if (d.hoy && !d.sel) pal.text else Color.Transparent, RoundedCornerShape(10.dp))
                        .then(if (d.out || d.id.isBlank()) Modifier else Modifier.toque(d.id) { tocar(d.id) }), contentAlignment = Alignment.Center) {
                        if (!d.out) {
                            T(d.n, ts(13, if (d.hoy || d.sel) 700 else 500, if (d.sel) pal.inkOn else pal.text))
                            if (d.dots.isNotEmpty()) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                d.dots.take(3).forEach { Box(Modifier.size(4.dp).clip(CircleShape).background(col(it, pal.late))) }
                            }
                        }
                    }
                }
                repeat(8 - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (c.ley.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlujoFilas(c.ley.map<IEv, @Composable () -> Unit> { e -> { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(CircleShape).background(col(e.c, pal.faint))); Spacer(Modifier.width(5.dp)); T(e.t, ts(11, 400, pal.dim)) } } })
        }
        // Día elegido
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
        Spacer(Modifier.height(12.dp))
        T(c.fecha, ts(16, 600, pal.text))
        if (c.sub.isNotBlank()) T(c.sub, ts(12, 400, pal.dim))
        Spacer(Modifier.height(6.dp))
        if (c.evs.isEmpty() && c.nada.isNotBlank()) T(c.nada, ts(13, 400, pal.faint))
        c.evs.forEach { e -> Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 4.dp, height = 16.dp).clip(CircleShape).background(col(e.c, pal.late))); Spacer(Modifier.width(8.dp)); T(e.t, ts(14, 500, pal.text)) } }
        if (c.prox.isEmpty() && c.proxNada.isNotBlank()) { Spacer(Modifier.height(12.dp)); Eyebrow("Próximos eventos", pal.faint); T(c.proxNada, ts(13, 400, pal.faint)) }
        if (c.prox.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Eyebrow("Próximos eventos", pal.faint)
            c.prox.forEach { e ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).toque(e.id) { tocar(e.id) }.padding(vertical = 10.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(col(e.c, pal.late)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { T(e.t, ts(14, 500, pal.text), max = 2); T(e.f, ts(11, 400, pal.dim)) }
                    T(e.rel, ts(11, 500, pal.faint, mono = true))
                }
            }
        }
    }
}

@Composable
fun TarjetaInfo(tj: ITarjeta, pal: Pal, a: Acciones) {
    val clip = LocalClipboardManager.current
    val foco = androidx.compose.ui.platform.LocalFocusManager.current
    fun pulsar(x: IAcc) {
        foco.clearFocus()
        if (x.cp.isNotBlank()) { clip.setText(AnnotatedString(x.cp)); Est.aviso = "Copiado" to x.cp; Est.avisoN++; return }
        a.js("mallasNativo.info.tocar(${JSONObject.quote(x.id)})")
    }
    @Composable fun Botones(lista: List<IAcc>) {
        FlujoFilas(lista.map<IAcc, @Composable () -> Unit> { x -> {
            val etiqueta = x.t.ifBlank { if (x.cp.isNotBlank()) "Copiar" else "Abrir" }.let { if (x.cp.isNotBlank() && it.length <= 2) "Copiar" else it }
            Box(Modifier.clip(CircleShape).background(when { x.on -> pal.ink; x.tel -> pal.live.copy(alpha = 0.16f); else -> pal.chip })
                .toque(x.id + x.on, enabled = !x.dis) { pulsar(x) }.padding(horizontal = 14.dp, vertical = 12.dp)) {
                T(etiqueta + if (x.url && !etiqueta.trimEnd().endsWith("↗")) " ↗" else "", ts(13, 500, when { x.dis -> pal.faint; x.on -> pal.inkOn; x.tel -> pal.live; else -> pal.text }), max = 2)
            }
        } })
    }
    Column(Modifier.fillMaxWidth().clip(FORMA_PANEL).background(if (tj.emerg) pal.alert.copy(alpha = 0.08f) else pal.surface)
        .then(if (tj.emerg) Modifier.border(1.dp, pal.alert.copy(alpha = 0.35f), FORMA_PANEL) else Modifier.filo(FORMA_PANEL, pal)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tj.b.forEachIndexed { i, b -> key(i, b.k, b.id) {
            when (b.k) {
                "h3" -> T(b.t, ts(18, 600, pal.text, -0.4f, lh = 23f))
                "h4" -> T(b.t, ts(14, 600, pal.text, lh = 19f), Modifier.padding(top = 4.dp))
                "p" -> T(b.t, ts(13, 400, pal.dim, lh = 19f))
                "src" -> T(b.t, ts(11, 400, pal.faint, lh = 16f))
                "estado" -> T(b.t, ts(13, 600, if (b.ok) pal.live else pal.late, lh = 18f))
                "li" -> Row { T("•", ts(13, 600, pal.faint)); Spacer(Modifier.width(8.dp)); T(b.t, ts(13, 400, pal.dim, lh = 19f), Modifier.weight(1f)) }
                "acts" -> Botones(b.a)
                "meter" -> Column {
                    Row { T(b.l, ts(12, 500, pal.dim), Modifier.weight(1f)); T(b.v, ts(12, 600, pal.text, mono = true)) }
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(pal.surface2)) { Box(Modifier.fillMaxWidth((b.pct / 100f).coerceIn(0.01f, 1f)).fillMaxHeight().clip(CircleShape).background(pal.ink)) }
                }
                "fila" -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (b.on) pal.late.copy(alpha = 0.14f) else pal.surface2)
                    .then(if (b.id.isNotBlank()) Modifier.toque(b.id) { a.js("mallasNativo.info.tocar(${JSONObject.quote(b.id)})") } else Modifier).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (b.c.isNotBlank()) { Box(Modifier.size(9.dp).clip(CircleShape).background(col(b.c, pal.faint))); Spacer(Modifier.width(8.dp)) }
                        T(b.t, ts(13, if (b.on) 600 else 500, if (b.past) pal.faint else pal.text, lh = 18f), Modifier.weight(1f))
                    }
                    if (b.a.isNotEmpty()) Botones(b.a)
                }
                "input" -> Campo(b.v, pal, b.ph, Modifier.fillMaxWidth(), max = if (b.id == "ln-u") 2000 else 60) { v -> a.js("mallasNativo.info.valor(${JSONObject.quote(b.id)}, ${JSONObject.quote(v)})") }
                "tabla" -> Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    b.filas.forEach { (head, cls, celdas) ->
                        val actual = cls.contains("cur"); val pasada = cls.contains("past")
                        Row(Modifier.clip(RoundedCornerShape(8.dp)).background(if (actual) pal.late.copy(alpha = 0.14f) else Color.Transparent).padding(vertical = 6.dp)) {
                            if (celdas.size == 1) T(celdas[0], ts(11, 500, pal.faint), Modifier.widthIn(min = 300.dp).padding(horizontal = 6.dp))
                            else celdas.forEachIndexed { i, cel ->
                                T(cel, ts(if (head) 9 else 12, if (head || i == 0) 600 else 400, if (head) pal.faint else if (pasada) pal.faint else pal.text, if (head) 0.4f else 0f, head),
                                    Modifier.width(if (i == 0) 86.dp else 118.dp).padding(horizontal = 6.dp))
                            }
                        }
                    }
                }
            }
        } }
    }
}


/** Mientras llega Info: bloques con la forma de las tarjetas que respiran (en vez de «Cargando…»). */
@Composable
fun Esqueleto(pal: Pal) {
    // Respira lento y sin golpes (senoidal, 1,8 s ida y vuelta), con la misma forma y filo que las tarjetas que vienen.
    // Con una hoja o Ajustes encima, o con las animaciones quitadas, se queda quieto
    val t = bucle(Est.vivo, 1800)
    Column(Modifier.padding(horizontal = 14.dp).graphicsLayer { alpha = if (Est.reducido) 0.7f else 0.7f - 0.2f * kotlin.math.cos(t.floatValue * 2f * kotlin.math.PI.toFloat()) }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(210.dp, 300.dp, 160.dp).forEach { h -> Box(Modifier.fillMaxWidth().height(h).clip(FORMA_PANEL).background(pal.surface).filo(FORMA_PANEL, pal)) }
    }
}

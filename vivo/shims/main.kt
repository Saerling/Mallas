@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, kotlin.js.ExperimentalJsExport::class)

package com.saerling.mallas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/* ============================================================================
   Lo que en el teléfono hace MainActivity, aquí con una página: arma las capas, pasa los datos entre la
   página-motor y la interfaz, y dice qué pieza hay bajo un punto para poder opinar de ella.
   ============================================================================ */
@JsFun("(c) => window.vivo.js(c)") private external fun vJs(c: String)
@JsFun("(v, ms) => window.vivo.alfa(v, ms)") private external fun vAlfa(v: Double, ms: Int)
@JsFun("(p) => window.vivo.pasar(p)") private external fun vPasar(p: Boolean)
@JsFun("(c) => window.vivo.css(c)") private external fun vCss(c: String)
@JsFun("(y) => window.vivo.baja(y)") private external fun vBaja(y: Double)
@JsFun("(k, v) => window.vivo.guardar(k, v)") private external fun vGuardar(k: String, v: String)
@JsFun("(k) => window.vivo.leer(k)") private external fun vLeer(k: String): String
@JsFun("() => window.vivo.oscuro()") private external fun vOscuro(): Boolean
@JsFun("() => window.vivo.video()") private external fun vVideo()
@JsFun("(k) => window.vivo.importar(k)") private external fun vImportar(k: Int)
@JsFun("(e) => window.vivo.actualizar(e)") private external fun vActualizar(e: Int)
@JsFun("(n) => window.vivo.letraLargo(n)") private external fun letraLargo(n: String): Int
@JsFun("(n, i) => window.vivo.letraDato(n, i)") private external fun letraDato(n: String, i: Int): Int
@JsFun("() => window.vivo.lista()") private external fun vLista()

object Letras {
    private fun datos(n: String): ByteArray { val l = letraLargo(n); val b = ByteArray(l * 4)
        for (i in 0 until l) { val v = letraDato(n, i); b[i * 4] = v.toByte(); b[i * 4 + 1] = (v shr 8).toByte(); b[i * 4 + 2] = (v shr 16).toByte(); b[i * 4 + 3] = (v shr 24).toByte() }; return b }
    private fun una(n: String, w: Int, e: FontStyle = FontStyle.Normal) = androidx.compose.ui.text.platform.Font(n, datos(n), FontWeight(w), e)
    fun familia(n: String, vararg w: Int) = FontFamily(w.map { una("$n-$it", it) })
    fun serif() = FontFamily(una("serif-400", 400), una("serif-i-400", 400, FontStyle.Italic))
}

// ---------- Piezas ----------
private var orden = 0
val PIEZAS = LinkedHashSet<PiezaNodo>()
class PiezaNodo(var tipo: String, var nombre: String) : Modifier.Node(), LayoutAwareModifierNode, TraversableNode {
    override val traverseKey: Any = if (tipo == "capa") "capa-de-piezas" else "pieza"
    var c: LayoutCoordinates? = null; var n = 0
    override fun onAttach() { n = ++orden; PIEZAS.add(this) }
    override fun onDetach() { PIEZAS.remove(this); c = null }
    override fun onPlaced(coordinates: LayoutCoordinates) { c = coordinates }
    val caja: Rect? get() = c?.takeIf { it.isAttached }?.boundsInWindow()?.takeIf { it.width > 1f && it.height > 1f }
    val capa: PiezaNodo? get() = if (isAttached) findNearestAncestor("capa-de-piezas") as? PiezaNodo else null
}
data class PiezaElem(val tipo: String, val nombre: String) : ModifierNodeElement<PiezaNodo>() {
    override fun create() = PiezaNodo(tipo, nombre)
    override fun update(node: PiezaNodo) { node.nombre = nombre }
    override fun InspectorInfo.inspectableProperties() { name = "pieza" }
}
fun nodoPieza(t: String, n: String): Modifier = PiezaElem(t, n)
fun Modifier.pieza(t: String): Modifier = if (t.isBlank()) this else then(PiezaElem("texto", t))
fun Modifier.piezaToque(): Modifier = then(PiezaElem("toque", ""))

private fun area(r: Rect) = r.width * r.height
private fun dentro(a: Rect, b: Rect) = a.left >= b.left - 3 && a.top >= b.top - 3 && a.right <= b.right + 3 && a.bottom <= b.bottom + 3
private fun piezaEn(p: Offset): Pair<String, Rect>? {
    val vivas = PIEZAS.mapNotNull { q -> q.caja?.let { q to it } }.filter { it.second.contains(p) }
    val capa = vivas.filter { it.first.tipo == "capa" }.maxByOrNull { it.first.n }?.first
    var ls = vivas.filter { it.first.tipo != "capa" && it.first.capa === capa }
    if (capa == null && Est.recorrido < 0) listOf("barra", "lupa", "mini").mapNotNull { Guia.r[it] }.firstOrNull { it.contains(p) && !Est.capa }?.let { z -> ls.filter { dentro(it.second, z) }.let { d -> if (d.isNotEmpty()) ls = d } }
    val pantalla = VISTA.width.toFloat() * VISTA.height
    val t = ls.filter { it.first.tipo == "toque" && area(it.second) < pantalla * .5f }.minByOrNull { area(it.second) }
    val x = ls.filter { it.first.tipo != "toque" && area(it.second) < pantalla * .5f }.minByOrNull { area(it.second) }
    val r = (t ?: x)?.second ?: return null
    val todas = PIEZAS.filter { it.tipo != "capa" && it.capa === capa }.mapNotNull { q -> q.caja?.let { q to it } }
    val desc = todas.firstOrNull { it.first.tipo == "desc" && dentro(it.second, r) && dentro(r, it.second) }?.first?.nombre
    val nombre = desc ?: if (t == null) x!!.first.nombre else todas.filter { it.first.tipo == "texto" && dentro(it.second, r) }.sortedBy { it.second.top * 4 + it.second.left }.map { it.first.nombre }.distinct().take(3).joinToString(" · ")
    return nombre.ifBlank { todas.firstOrNull { it.first.tipo == "desc" && dentro(it.second, r) }?.first?.nombre ?: "Botón" }.take(90) to r
}

// ---------- La actividad, en una página ----------
val VISTA = android.view.View()
private var alcance = CoroutineScope(Dispatchers.Main + kotlinx.coroutines.SupervisorJob())
private var densidad = 1f
private var modoNativo: Boolean? = null
private var pantallaVista by mutableStateOf(true)
private val pantallaAlfa = Animatable(1f)
private var fundiendo = false; private var capaN = 0; private var webAlfa = 0f
private var tabPedida = ""; private var tabHasta = 0L; private var recargaTab: String? = null; private var sinCache = false; private var recargas = 0
private var anuncioN = 0; private var recorridoProgramado = false; private var presionHasta = 0L
private var pregunta by mutableStateOf<Pregunta?>(null)
class Pregunta(val texto: String, val campo: Boolean, val valor: String)
@JsFun("(ok, v) => window.vivo.respuesta(ok, v)") private external fun vRespuesta(ok: Boolean, v: String)

private fun ahora() = android.os.SystemClock.uptimeMillis()
private fun alfaWeb(v: Float, ms: Int = 0) { webAlfa = v; vAlfa(v.toDouble(), ms) }
private fun tras(ms: Long, f: () -> Unit): Job = alcance.launch { delay(ms); f() }

val ACC = object : Acciones {
    override fun js(code: String) = vJs(code)
    override fun ir(tab: String) { Est.foco = null; Est.focoA = null; Est.tab = tab; tabPedida = tab; tabHasta = ahora() + 700; syncCapas(); vJs("window.mallasNativo && mallasNativo.ir(${JSONObject.quote(tab)})") }
    override fun vibrar(ms: Long) {}
    override fun buscarActualizacion() = vActualizar(0)
    override fun importarRespaldo() = vImportar(0)
    override fun verAnuncio() {
        if (Est.anuncioEstado == "cargando" || Est.anuncioEstado == "mostrando") return
        Est.anuncioEstado = "cargando"; val yo = ++anuncioN
        tras(1600) { if (yo == anuncioN && Est.anuncio) { Est.anuncioEstado = "mostrando"; vVideo() } }
    }
    override fun anuncioNo() { anuncioN++; Est.anuncio = false; Est.anuncioEstado = "" }
    override fun nord(on: Boolean) { Est.nord = on && Est.nordOk; vGuardar("nord", Est.nord.toString()); if (on) vGuardar("nord_ok", "true") }
    override fun barrasSistema(portada: Boolean) {}
    override fun modo(m: String) { vGuardar("modo", m); vJs("window.mallasNativo && mallasNativo.aparModo(${JSONObject.quote(m)}, ${vOscuro()})") }
    override fun color(c: String) {
        if (c == "Nord") { if (!Est.nordOk) { Est.drawer = false; Est.anuncioEstado = ""; Est.anuncio = true; return }
            nord(true); vJs("window.mallasNativo && mallasNativo.aparColor('Blanco y negro')")
        } else { nord(false); vJs("window.mallasNativo && mallasNativo.aparColor(${JSONObject.quote(c)})") }
    }
    override fun pistaVista() { vGuardar("pista_vista", "true") }
    override fun elegirCarrera(k: String, segunda: String?) { vGuardar("recorrido_pendiente", "true"); vJs("window.mallasNativo && mallasNativo.carrera && mallasNativo.carrera(${JSONObject.quote(k)}, ${if (segunda == null) "null" else JSONObject.quote(segunda)})") }
    override fun presion(m: String) { val v = if (m == "A") "A" else "B"; presionHasta = ahora() + 2000; Est.presionModo = v; Est.foco = null; Est.focoA = null; vGuardar("presion_modo", v)
        vJs("window.mallasNativo && mallasNativo.pref && mallasNativo.pref('mallas_presion', ${JSONObject.quote(v)})") }
    override fun recorridoListo() { vGuardar("recorrido_pendiente", "false") }
}

/** Igual que en el teléfono: decide si se ve la interfaz o la página (al planificar) y cuándo asoman sus ventanas. */
fun syncCapas() {
    val m = Est.malla
    val nativo = Est.tab in NATIVAS && m != null && !m.landing && !(Est.tab == "malla" && m.plan)
    val cambio = nativo != modoNativo
    if (cambio) {
        val antes = modoNativo; modoNativo = nativo; fundiendo = false
        if (nativo) {
            pantallaVista = true
            val pasar = { vJs("window.mallasNativo && mallasNativo.modo(true)"); if (modoNativo == true) alfaWeb(if (Est.capa) 1f else 0f) }
            if (antes == false) { alcance.launch { pantallaAlfa.snapTo(1f) }; fundiendo = true; alfaWeb(0f, 200); tras(200) { fundiendo = false; if (modoNativo == true) pasar() } }
            else { alfaWeb(0f); pasar() }
        } else {
            vJs("window.mallasNativo && mallasNativo.modo(false)")
            if (antes == true) { alfaWeb(0f); alfaWeb(1f, 220); tras(220) { if (modoNativo == false) pantallaVista = false } } else { alfaWeb(1f); pantallaVista = false }
        }
    }
    if (!nativo || Est.tab != "calc") Est.picker = null
    if (!nativo || Est.tab != "horario") Est.horDet = null
    if (!nativo || Est.tab != "malla") { Est.foco = null; Est.focoA = null; if (Est.menu != null) { Est.menu = null; vJs("window.mallasNativo && mallasNativo.cerrarMenu()") } }
    vPasar(nativo && !Est.capa)
    if (nativo && !cambio && !Est.recargando && !fundiendo) {
        if (Est.capa) { capaN++; if (webAlfa < 1f) alfaWeb(1f) }
        else if (webAlfa > 0f) { val n = ++capaN; tras(320) { if (capaN == n && modoNativo == true && !Est.capa) alfaWeb(0f) } }
    }
}
private fun retirarEntrada(ms: Long) { val n = Est.cargas; tras(ms) { if (Est.cargas == n && !Est.listo) { Est.listo = true; syncCapas() } } }
private fun terminarRecarga() { Est.recargando = false; Est.quietoHasta = ahora() + 700; alcance.launch { pantallaAlfa.animateTo(1f, tween(240)) }; if (modoNativo == false) alfaWeb(1f) }

private fun recibirEstado(nuevo: Malla) {
    val prev = if (sinCache || Est.malla?.prog != nuevo.prog) null else Est.malla
    sinCache = false
    val m = if (prev == null) nuevo else nuevo.copy(calc = nuevo.calc ?: prev.calc, agr = nuevo.agr.ifEmpty { prev.agr }, hor = nuevo.hor ?: prev.hor, lib = nuevo.lib ?: prev.lib, info = nuevo.info ?: prev.info)
    Est.opt.keys.toList().forEach { k -> val st = m.mats[k]?.st; if (st == null || st == Est.opt[k]) Est.opt.remove(k) }
    Est.malla = m; Est.dark = m.dark
    m.apar?.let { ap -> if (ap.color.isNotBlank()) { Est.colorUltimo = ap.color; vGuardar("color", ap.color) }
        if (ap.modo == "auto" && m.dark != vOscuro()) vJs("window.mallasNativo && mallasNativo.aparModo('auto', ${vOscuro()})") }
    recargaTab?.let { t -> recargaTab = null; if (!m.landing && t != m.tab && t in NATIVAS) { Est.tab = t; tabPedida = t; tabHasta = ahora() + 1500; vJs("window.mallasNativo && mallasNativo.ir(${JSONObject.quote(t)})") } }
    if (Est.recargando) terminarRecarga()
    if (!m.landing && !m.primera) { Ultimo.pct = pctTexto(m.pct); Ultimo.creditos = creditosTexto(m); vGuardar("ult_pct", Ultimo.pct); vGuardar("ult_cr", Ultimo.creditos) }
    if (ahora() > tabHasta || m.tab == tabPedida) Est.tab = m.tab
    primeraVez(m)
    if (!Est.listo) Est.listo = true
    if (Est.foco != null && !m.mats.containsKey(Est.foco)) Est.foco = null
    if (Est.focoA != null && !m.mats.containsKey(Est.focoA)) Est.focoA = null
    syncCapas()
}
private fun primeraVez(m: Malla) {
    val pm = m.presion
    if (pm == "A" || pm == "B") { if (pm != Est.presionModo && ahora() > presionHasta) { Est.presionModo = pm; Est.foco = null; Est.focoA = null } }
    else if (vLeer("presion_modo") != "") vJs("window.mallasNativo && mallasNativo.pref && mallasNativo.pref('mallas_presion', ${JSONObject.quote(Est.presionModo)})")
    if (Est.recargando) return
    if (m.primera) { if (!Est.bienvenida && vLeer("bienvenida_ok") != "true") Est.bienvenida = true }
    else if (Est.bienvenida && !m.landing) { Est.bienvenida = false; vGuardar("bienvenida_ok", "true") }
    if (!Est.bienvenida && !m.landing && Est.recorrido < 0 && !recorridoProgramado && vLeer("recorrido_pendiente") == "true") {
        recorridoProgramado = true
        tras(1100) { recorridoProgramado = false; val mm = Est.malla
            if (Est.recorrido < 0 && mm != null && !mm.landing && !mm.plan && !Est.bienvenida && !Est.recargando && !Est.capa && vLeer("recorrido_pendiente") == "true") {
                Est.drawer = false; Est.foco = null; Est.focoA = null; if (Est.tab != "malla") ACC.ir("malla"); Est.recorrido = 0 } }
    }
}

// ---------- Lo que llama la página ----------
@JsExport fun appEstado(json: String) { parseMalla(json)?.let { recibirEstado(it) } }
@JsExport fun appCapa(abierta: Boolean) { Est.capa = abierta; syncCapas() }
@JsExport fun appTab(t: String) { if (ahora() > tabHasta || t == tabPedida) Est.tab = t; syncCapas() }
@JsExport fun appMenu(json: String) { Est.menu = parseMenu(json) }
@JsExport fun appFoco(id: String) { if (Est.tab != "malla") ACC.ir("malla"); Est.enfocar(id) }
@JsExport fun appAncla(id: String) { Est.ancla = id; Est.anclaN++ }
@JsExport fun appAjustes() { Est.drawer = true }
@JsExport fun appAviso(t: String, s: String) { Est.aviso = t to s; Est.avisoN++ }
@JsExport fun appOscuro(d: Boolean) { Est.dark = d }
@JsExport fun appVideo(ganado: Boolean, ok: Boolean) {
    if (ganado) { Est.anuncio = false; Est.anuncioEstado = ""; Est.nordOk = true; ACC.color("Nord"); Est.aviso = "Tema Nord puesto" to "Puedes quitarlo o volver a ponerlo en Ajustes."; Est.avisoN++ }
    else if (ok) { Est.anuncio = false; Est.anuncioEstado = "" } else Est.anuncioEstado = "error"
}
@JsExport fun appActualizador(t: String, cerrar: Boolean) { Est.upd = t; if (cerrar) Est.drawer = false }
@JsExport fun appPreguntar(texto: String, campo: Boolean, valor: String) { pregunta = Pregunta(texto, campo, valor) }
/** La página volvió a empezar (cambio de carrera, respaldo o arranque). */
@JsExport fun appCarga() {
    val eraNativo = modoNativo == true
    modoNativo = null; Est.capa = false; Est.menu = null; Est.foco = null; Est.focoA = null; Est.picker = null; Est.horDet = null; sinCache = true
    if (Est.malla == null || !Est.listo) { Est.listo = false; Est.cargas++; retirarEntrada(8000) }
    else { Est.recargando = true; recargaTab = Est.tab; if (eraNativo) { alfaWeb(0f); if (Opc.elegida == null) alcance.launch { pantallaAlfa.animateTo(.45f, tween(160)) } }
        val n = ++recargas; tras(6000) { if (recargas == n && Est.recargando) { terminarRecarga(); syncCapas() } } }
}
/** Como abrir la app de nuevo. */
@JsExport fun appAbrir() {
    Est.version = vLeer("version")
    Est.nordOk = vLeer("nord_ok") == "true"; Est.nord = Est.nordOk && vLeer("nord") == "true"; Est.colorUltimo = vLeer("color")
    Est.pista = vLeer("pista_vista") != "true"; Est.presionModo = if (vLeer("presion_modo") == "A") "A" else "B"; Ultimo.pct = vLeer("ult_pct"); Ultimo.creditos = vLeer("ult_cr")
    Est.dark = vLeer("oscuro") != "false"
    alcance.launch { Opc.quieto() }; Vivo.limpia(); Est.reiniciar(); Est.bienvenida = false; Est.entradaFin = false; Est.dice = null; Est.aviso = null; Est.tab = "malla"; pregunta = null; VISTOS.clear(); DESPLAZAMIENTOS.clear()
    modoNativo = null; pantallaVista = true; recorridoProgramado = false; recargaTab = null; alcance.launch { pantallaAlfa.snapTo(1f) }
    Portada.p.floatValue = 0f; Portada.pedir = false; Portada.visible = false; vuelta++
}
private var vuelta by mutableStateOf(0)
@JsExport fun appReducir(on: Boolean) { Est.reducido = on }
@JsExport fun appAtras() {
    if (pregunta != null) { responder(false, ""); return }
    if (Est.recargando || androidx.activity.compose.Atras.tocar()) return
    when { Est.anuncio -> if (Est.anuncioEstado != "mostrando") ACC.anuncioNo(); Est.focoA != null -> Est.focoA = null; else -> vJs("window.mallasBack && mallasBack()") }
}
private fun responder(ok: Boolean, v: String) { pregunta = null; vRespuesta(ok, v) }

/** Lleva la app a una pantalla o estado (el índice). */
@JsExport fun appHacer(c: String, x: String) {
    when (c) {
        "cerrar" -> { Opc.cierra(); Vivo.limpia(); Est.drawer = false; if (Est.menu != null) vJs("mallasNativo.cerrarMenu()"); Est.menu = null; Est.foco = null; Est.focoA = null; Est.picker = null; Est.horDet = null; Est.respaldo = false; Est.anuncio = false; Est.anuncioEstado = ""; Est.aviso = null; Est.dice = null; Est.upd = ""
            if (Est.recorrido >= 0) { Est.recorrido = -1; ACC.recorridoListo() }; if (Est.recargando) terminarRecarga(); if (pregunta != null) responder(false, ""); Est.presionModo = if (vLeer("presion_modo") == "A") "A" else "B"; Portada.entrar() }
        "portada" -> { Portada.p.floatValue = 0f; Portada.pedir = false; Portada.visible = false; vuelta++ }
        "tab" -> ACC.ir(x)
        "ajustes" -> Est.drawer = true
        "respaldo" -> Est.respaldo = true
        "anuncio" -> { Est.anuncioEstado = x; Est.anuncio = true }
        "foco" -> { Est.presionModo = "B"; Est.enfocar(x) }
        "focoA" -> { Est.presionModo = "A"; Est.enfocar(x) }
        "picker" -> { val s = Est.malla?.calc?.sems?.lastOrNull(); if (s != null) Est.picker = s.id to 0 }
        "clase" -> Est.horDet = Est.malla?.hor?.items?.firstOrNull()?.key
        "recorrido" -> Est.recorrido = x.toInt()
        "aviso" -> { Est.aviso = x.substringBefore('|') to x.substringAfter('|'); Est.avisoN++ }
        "dice" -> Est.decir("Aprobada", x)
        "cambiando" -> { Est.recargando = true; tras(3500) { if (Est.recargando) terminarRecarga() } }
        "bajar" -> alcance.launch { DESPLAZAMIENTOS[titulo()]?.let { it.scrollTo((x.toFloat() * densidad).toInt()) } }
        "comparar" -> Vivo.comparar.value = true
        "fuentes" -> Vivo.fuentes.value = true
        "busca" -> { Vivo.busca.value = x; vJs("mallasNativo.hor.q(${JSONObject.quote(x)})") }
        "bbusca" -> Vivo.bBusca.value = x
        "bdoble" -> { Vivo.bModo.value = "doble"; if (x != "") { Vivo.principal.value = "quimica"; Vivo.segunda.value = "industrial" } }
    }
}
private fun titulo() = if (Est.bienvenida) "Bienvenida" else if (Est.drawer) "Ajustes" else when (Est.tab) { "calc" -> "Promedio"; "agrupaciones" -> "Programa"; "libre" -> "Libre"; "horario" -> "Horario"; "info" -> "Info"; else -> "Mallas" }
/** En qué pantalla estás, con su nombre. Vacío si manda una ventana de la página. */
@JsExport fun appPantalla(): String = when {
    pregunta != null -> "Ventana de confirmar"
    Opc.elegida != null -> "Cambiando de carrera"
    Opc.abierta -> "Cambiar de carrera"
    Opc.busca -> "Buscar"
    Est.bienvenida -> "Bienvenida"
    Portada.visible -> "Portada"
    Est.recorrido >= 0 -> "Recorrido, paso ${Est.recorrido + 1}"
    Est.recargando -> "Cambiando de malla"
    Est.anuncio -> "Tema Nord con video"
    Est.respaldo -> "Respaldo"
    Est.drawer -> "Ajustes"
    Est.capa -> ""
    Est.menu != null -> "Menú de una materia"
    Est.foco != null -> "Conexiones, hoja"
    Est.focoA != null -> "Conexiones, en la malla"
    Est.picker != null -> "Elegir materia"
    Est.horDet != null -> "Una clase"
    Est.tab == "malla" && Est.malla?.plan == true -> "Planificar"
    else -> TABS.firstOrNull { it.first == Est.tab }?.second ?: "Malla"
}
@JsExport fun appPieza(x: Double, y: Double): String {
    val (n, r) = piezaEn(Offset(x.toFloat() * densidad, y.toFloat() * densidad)) ?: return ""
    return "{\"n\":${JSONObject.quote(n)},\"x\":${r.left / densidad},\"y\":${r.top / densidad},\"w\":${r.width / densidad},\"h\":${r.height / densidad}}"
}
/** Dónde está cada pieza que se puede tocar: para las pruebas. */
@JsExport fun appBuscar(q: String): String {
    val ls = PIEZAS.filter { it.tipo != "capa" && it.nombre.contains(q, true) }.mapNotNull { p -> p.caja?.let { p.nombre to it } }
    return "[" + ls.joinToString(",") { (n, r) -> "{\"n\":${JSONObject.quote(n)},\"x\":${r.center.x / densidad},\"y\":${r.center.y / densidad}}" } + "]"
}
/** Con la página encima (al planificar), por dónde asoma la interfaz: la barra, o la hoja abierta sobre un velo. */
@JsExport fun appBarras(): String {
    if (modoNativo != false && !(Est.capa && pregunta != null)) return ""
    if (modoNativo == false && Est.bienvenida || modoNativo == false && Est.recorrido >= 0) return "x"
    val hoja = if (pregunta != null || Est.drawer || Est.respaldo || Est.anuncio) PIEZAS.filter { it.tipo == "capa" }.maxByOrNull { it.n }?.caja else null
    val l = if (hoja != null) listOf(hoja) else if (Est.capa || Est.kb) emptyList() else listOf("mini", "barra", "lupa").mapNotNull { Guia.r[it] }
    return (if (hoja != null) "v" else "") + "[" + l.joinToString(",") { "[${it.left / densidad},${it.top / densidad},${it.width / densidad},${it.height / densidad}]" } + "]"
}
@JsExport fun appNativo(): Boolean = modoNativo != false
@JsExport fun appMargenes(arriba: Int, abajo: Int) { Est.top = arriba.dp; Est.bottom = abajo.dp }

/** La ventana de confirmar (Hoja.kt), con las mismas medidas. */
@Composable private fun Confirmar() {
    val p = pregunta ?: return
    val osc = Est.oscura
    val bg = if (osc) Color(0xFF17171A) else Color(0xFFFBFAF7); val bg2 = if (osc) Color(0xFF222225) else Color(0xFFEBE8E0); val ink = if (osc) Color(0xFFF5F5F7) else Color(0xFF151714); val dim = if (osc) Color(0xFF9A9AA1) else Color(0xFF57574F)
    var v by remember(p) { mutableStateOf(p.valor) }
    val e = remember(p) { Animatable(0f) }; LaunchedEffect(p) { e.animateTo(1f, tween(150)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = e.value }.background(Color.Black.copy(alpha = .45f)).pointerInput(p) { detectTapGestures { responder(false, "") } }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 20.dp).widthIn(max = 380.dp).fillMaxWidth().then(nodoPieza("capa", "Ventana")).graphicsLayer { val s = .9f + .1f * e.value; scaleX = s; scaleY = s }.clip(RoundedCornerShape(28.dp)).background(bg).pointerInput(Unit) { detectTapGestures { } }.padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 18.dp)) {
            TS("Mallas", 28, ink)
            T(sinEmoji(p.texto).second, ts(16, 400, dim, lh = 26f), Modifier.padding(top = 8.dp, bottom = 16.dp))
            if (p.campo) BasicTextField(v, { v = it }, Modifier.padding(bottom = 16.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(bg2).padding(horizontal = 14.dp, vertical = 13.dp), textStyle = ts(16, 400, ink), singleLine = true, cursorBrush = SolidColor(ink))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(bg2).toque("no") { responder(false, "") }, contentAlignment = Alignment.Center) { T("Cancelar", ts(16, 400, ink)) }
                Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(ink).toque("si") { responder(true, v) }, contentAlignment = Alignment.Center) { T("Aceptar", ts(16, 400, bg)) }
            }
        }
    }
}

fun main() {
    ComposeViewport(viewportContainerId = "lienzo") {
        val d = LocalDensity.current.density; densidad = d; VISTA.resources.displayMetrics.density = d
        val sc = rememberCoroutineScope(); remember(sc) { alcance = CoroutineScope(sc.coroutineContext + kotlinx.coroutines.SupervisorJob()); 0 }
        CompositionLocalProvider(LocalView provides VISTA) { SinEstiron {
            Box(Modifier.fillMaxSize().onSizeChanged { VISTA.medir(it.width, it.height) }.pointerInput(Unit) {
                awaitEachGesture { val t = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); Dedo.p = t.position; Dedo.t = ahora() }
            }) {
                // La portada vuelve a empezar de cero cada vez que se abre la app
                LaunchedEffect(vuelta) { if (vuelta > 0) { delay(30); Portada.visible = true } }
                LaunchedEffect(Unit) { snapshotFlow { if (Portada.visible) 1f - Portada.p.floatValue else 0f }.collect { vBaja((it * VISTA.height / densidad).toDouble()) } }
                FondoVista(); PintaPagina { vCss(it) }
                if (pantallaVista) Box(Modifier.fillMaxSize().graphicsLayer { alpha = pantallaAlfa.value }.escena()) { Pantalla(ACC) }
                Capa(ACC)
                Confirmar()
                LaunchedEffect(Unit) { vLista() }
            }
        } }
    }
}
/** Qué forma de cambiar de carrera (1 a 3) y de buscar (1 a 3) se prueba. 0 es como hoy. */
@JsExport fun appOpcion(carrera: Int, lupa: Int) { alcance.launch { Opc.quieto(); Opc.carrera = carrera; Opc.lupa = lupa } }
@JsExport fun appProbar(que: String) { if (que == "carrera") Opc.abrirCarrera(ACC) else Opc.abrirLupa() }
@JsExport fun appModo(m: String) = ACC.modo(m)
@JsExport fun appColor(c: String) { if (c == "Nord") { Est.nordOk = true }; ACC.color(c) }
/** El navegador no entiende la misma expresión: quita los emojis y el espacio que dejan. */
fun sinDibujos(s: String): String { val b = StringBuilder(); var salto = false
    for (c in s) { val e = c.isSurrogate() || c in '\u2600'..'\u27BF' || c == '\uFE0F'; if (e) { salto = true; continue }; if (salto && c.isWhitespace()) continue; salto = false; b.append(c) }; return b.toString() }

object Vivo { val comparar = mutableStateOf(false); val fuentes = mutableStateOf(false); val busca = mutableStateOf(""); val bBusca = mutableStateOf(""); val bModo = mutableStateOf("una"); val principal = mutableStateOf<String?>(null); val segunda = mutableStateOf<String?>(null)
    fun limpia() { comparar.value = false; fuentes.value = false; busca.value = ""; bBusca.value = ""; bModo.value = "una"; principal.value = null; segunda.value = null; DESPLAZAMIENTOS.remove("Ajustes"); DESPLAZAMIENTOS.remove("Bienvenida") } }
/** Cuánto está bajada la pantalla de ahora, para volver justo ahí. */
@JsExport fun appBajada(): Double = ((DESPLAZAMIENTOS[titulo()]?.value ?: 0) / densidad).toDouble()

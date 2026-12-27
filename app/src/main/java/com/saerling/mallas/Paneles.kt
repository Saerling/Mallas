package com.saerling.mallas

import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// =================================================================================================
// Qué abre qué: lo corto crece donde tocaste (Panel); lo largo es una pantalla que nace del botón y vuelve a él;
// lo que se abre de una materia (sus conexiones, sus cupos) es una hoja que sube desde abajo (Juan, 27 dic).
// Ya no hay hojas que suban desde abajo por costumbre.
// =================================================================================================

/** Dónde cayó el último dedo (en la ventana). Lo anota la actividad en cada toque; no es estado: no recompone nada. */
object Dedo {
    var p = Offset.Unspecified; var t = 0L
    /** El punto, si el toque es de ahora (lo que se abre solo o desde el teclado sale del centro). */
    fun reciente(): Offset = if (p.isSpecified && android.os.SystemClock.uptimeMillis() - t < 2500) p else Offset.Unspecified
}

private val ABRE = spring<Float>(dampingRatio = 0.78f, stiffness = 420f)
private val CIERRA = tween<Float>(190, easing = androidx.compose.animation.core.FastOutLinearInEasing)

/**
 * Panel: nace en el punto que tocaste, crece con un leve rebote y vuelve ahí al cerrar. Esquinas de 28, a 12 dp de los bordes
 * y como mucho dos tercios del alto (lo demás se desplaza por dentro). Se cierra tocando fuera, con atrás o arrastrándolo.
 */
@Composable
fun HojaBase(visible: Boolean, pal: Pal, onCerrar: () -> Unit, conFondo: Boolean = true, ancho: Dp = Dp.Unspecified, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val ab = remember { Animatable(0f) }
    val atras = remember { Animatable(0f) }
    val arr = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var montada by remember { mutableStateOf(false) }
    var origen by remember { mutableStateOf(Offset.Unspecified) }
    val pivote = remember { floatArrayOf(.5f, .5f) }
    val cerrar by rememberUpdatedState(onCerrar)
    LaunchedEffect(visible) {
        if (visible) {
            if (!montada) { origen = Dedo.reciente(); ab.snapTo(0f) }
            arr.snapTo(Offset.Zero); atras.snapTo(0f); montada = true
            if (Est.reducido) ab.snapTo(1f) else ab.animateTo(1f, ABRE)
        } else if (montada) {
            if (Est.reducido) ab.snapTo(0f) else ab.animateTo(0f, CIERRA)
            montada = false
        }
    }
    PideFrecuencia(visible, 700)
    // Gesto atrás predictivo: el panel encoge un poco siguiendo el dedo; si te arrepientes, vuelve
    androidx.activity.compose.PredictiveBackHandler(enabled = visible && !Est.recargando) { progreso ->
        try { progreso.collect { e -> atras.snapTo(CURVA_ATRAS.transform(e.progress)) }; cerrar() }
        catch (e: kotlin.coroutines.cancellation.CancellationException) { scope.launch { atras.animateTo(0f, resorte) }; throw e }
    }
    if (!montada) return
    val umbral = 96f * androidx.compose.ui.platform.LocalDensity.current.density
    fun soltar(v: Velocity) {
        val lejos = arr.value.getDistance() > umbral || (arr.value.getDistance() > umbral * .25f && kotlin.math.hypot(v.x, v.y) > 1300f)
        if (lejos) { Est.aterriza++; cerrar() } else scope.launch { arr.animateTo(Offset.Zero, spring(dampingRatio = .7f, stiffness = 420f)) }
    }
    // Una vibración corta al pasar el punto en que, si sueltas, se cierra
    LaunchedEffect(Unit) { snapshotFlow { arr.value.getDistance() > umbral }.collect { if (it && visible) Tacto.umbral() } }
    // Arriba del todo, seguir bajando el dedo arrastra el panel
    val anidado = remember { object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val y = arr.value.y
            if (available.y < 0f && y > 0f) { val c = max(available.y, -y); scope.launch { arr.snapTo(Offset(arr.value.x, y + c)) }; return Offset(0f, c) }
            return Offset.Zero
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            @Suppress("DEPRECATION")
            if (available.y > 0f && source == NestedScrollSource.Drag) { scope.launch { arr.snapTo(arr.value + Offset(0f, available.y)) }; return Offset(0f, available.y) }
            return Offset.Zero
        }
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity { if (arr.value != Offset.Zero) soltar(available); return available }
    } }
    val arriba = Est.top; val abajo = Est.bottom
    Box(Modifier.fillMaxSize()) {
        if (conFondo) Box(Modifier.fillMaxSize().graphicsLayer { alpha = ab.value.coerceIn(0f, 1f) * (1f - 0.35f * atras.value) }.background(pal.scrim)
            .pointerInput(Unit) { detectTapGestures { cerrar() } })
        Box(Modifier.layout { m, c ->
                val borde = 12.dp.roundToPx(); val w = c.maxWidth; val h = c.maxHeight
                val techo = arriba.roundToPx() + borde; val piso = h - abajo.roundToPx() - borde
                val an = if (ancho == Dp.Unspecified) w - 2 * borde else min(ancho.roundToPx(), w - 2 * borde)
                val pl = m.measure(Constraints(minWidth = min(an, 520.dp.roundToPx()), maxWidth = min(an, 520.dp.roundToPx()), maxHeight = max(200.dp.roundToPx(), min(h * 2 / 3, piso - techo))))
                val o = if (origen.isSpecified) origen else Offset(w / 2f, h / 2f)
                val x = (o.x - pl.width / 2f).roundToInt().coerceIn(borde, max(borde, w - borde - pl.width))
                val sep = 10.dp.roundToPx()
                val y = when {
                    !origen.isSpecified -> (h - pl.height) / 2
                    o.y + sep + pl.height <= piso -> (o.y + sep).roundToInt()
                    o.y - sep - pl.height >= techo -> (o.y - sep).roundToInt() - pl.height
                    else -> piso - pl.height
                }.coerceIn(techo, max(techo, piso - pl.height))
                pivote[0] = ((o.x - x) / pl.width).coerceIn(0f, 1f); pivote[1] = ((o.y - y) / pl.height).coerceIn(0f, 1f)
                layout(w, h) { pl.place(x, y) }
            }
            .graphicsLayer {
                val v = ab.value; val s = (.24f + .76f * v) * (1f - .06f * atras.value)
                scaleX = s; scaleY = s; alpha = (v * 2.4f).coerceIn(0f, 1f)
                translationX = arr.value.x; translationY = arr.value.y
                transformOrigin = TransformOrigin(pivote[0], pivote[1])
            }
            .nestedScroll(anidado)
            .pointerInput(Unit) {
                val vt = VelocityTracker(); var crudo = Offset.Zero
                detectDragGestures(onDragStart = { vt.resetTracking(); crudo = arr.value }, onDragEnd = { val v = vt.calculateVelocity(); soltar(v) },
                    onDragCancel = { soltar(Velocity.Zero) }) { ch, d -> crudo += d; vt.addPosition(ch.uptimeMillis, crudo); scope.launch { arr.snapTo(crudo) } }
            }
            .semantics { paneTitle = "Panel"; dismiss { cerrar(); true } }
            .sombra(FORMA_HOJA).clip(FORMA_HOJA).background(pal.sheet).filoDock(FORMA_HOJA, pal)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp)) { content() }
        }
    }
}

private val FORMA_ABAJO = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SUBE = spring<Float>(dampingRatio = 0.86f, stiffness = 380f)

/**
 * Hoja que sube desde abajo, de borde a borde: para lo que se abre de una materia y conviene leer con el pulgar cerca.
 * Se baja con el dedo desde cualquier parte (si lo de adentro está arriba del todo), tocando fuera o con atrás.
 */
@Composable
fun HojaAbajo(visible: Boolean, pal: Pal, onCerrar: () -> Unit, sc: androidx.compose.foundation.ScrollState = rememberScrollState(), content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val sube = remember { Animatable(0f) }
    LaunchedEffect(visible) { if (visible) sc.scrollTo(0) }
    val baja = remember { Animatable(0f) }      // cuánto la llevas bajada con el dedo
    val atras = remember { Animatable(0f) }
    var montada by remember { mutableStateOf(false) }
    val alto = remember { floatArrayOf(1f) }
    val cerrar by rememberUpdatedState(onCerrar)
    LaunchedEffect(visible) {
        if (visible) {
            if (!montada) sube.snapTo(0f)
            baja.snapTo(0f); atras.snapTo(0f); montada = true
            if (Est.reducido) sube.snapTo(1f) else sube.animateTo(1f, SUBE)
        } else if (montada) {
            if (Est.reducido) sube.snapTo(0f) else sube.animateTo(0f, tween(220, easing = androidx.compose.animation.core.FastOutLinearInEasing))
            montada = false
        }
    }
    PideFrecuencia(visible, 700)
    androidx.activity.compose.PredictiveBackHandler(enabled = visible && !Est.recargando) { progreso ->
        try { progreso.collect { e -> atras.snapTo(CURVA_ATRAS.transform(e.progress)) }; cerrar() }
        catch (e: kotlin.coroutines.cancellation.CancellationException) { scope.launch { atras.animateTo(0f, resorte) }; throw e }
    }
    if (!montada) return
    val d = androidx.compose.ui.platform.LocalDensity.current.density
    fun umbral() = min(alto[0] * .3f, 140f * d)
    fun soltar(v: Float) {
        if (baja.value > umbral() || (baja.value > 20f * d && v > 1300f)) { Est.aterriza++; cerrar() }
        else scope.launch { baja.animateTo(0f, spring(dampingRatio = .8f, stiffness = 420f)) }
    }
    LaunchedEffect(Unit) { snapshotFlow { baja.value > umbral() }.collect { if (it && visible) Tacto.umbral() } }
    val anidado = remember { object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val y = baja.value
            if (available.y < 0f && y > 0f) { val c = max(available.y, -y); scope.launch { baja.snapTo(y + c) }; return Offset(0f, c) }
            return Offset.Zero
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            @Suppress("DEPRECATION")
            if (available.y > 0f && source == NestedScrollSource.Drag) { scope.launch { baja.snapTo(baja.value + available.y) }; return Offset(0f, available.y) }
            return Offset.Zero
        }
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity { if (baja.value != 0f) soltar(available.y); return available }
    } }
    val arriba = Est.top; val abajo = Est.bottom
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (sube.value * (1f - .7f * (baja.value / alto[0]).coerceIn(0f, 1f))).coerceIn(0f, 1f) }.background(pal.scrim)
            .pointerInput(Unit) { detectTapGestures { cerrar() } })
        Box(Modifier.layout { m, c ->
                // Un pedazo de sobra queda por debajo del borde: el rebote y el tirón hacia arriba nunca dejan ver el fondo
                val sobra = 48.dp.roundToPx(); val w = c.maxWidth; val h = c.maxHeight; val an = min(w, 640.dp.roundToPx())
                val pl = m.measure(Constraints(minWidth = an, maxWidth = an, maxHeight = max(200.dp.roundToPx(), h - arriba.roundToPx() - 28.dp.roundToPx()) + sobra))
                alto[0] = (pl.height - sobra).coerceAtLeast(1).toFloat()
                layout(w, h) { pl.place((w - an) / 2, h - pl.height + sobra) }
            }
            .graphicsLayer {
                translationY = (1f - sube.value) * alto[0] + baja.value + atras.value * 36.dp.toPx()
                val s = 1f - .04f * atras.value; scaleX = s; scaleY = s; transformOrigin = TransformOrigin(.5f, 1f)
            }
            .nestedScroll(anidado)
            .pointerInput(Unit) {
                val vt = VelocityTracker(); var crudo = 0f
                detectVerticalDragGestures(onDragStart = { vt.resetTracking(); crudo = baja.value }, onDragEnd = { soltar(vt.calculateVelocity().y) },
                    onDragCancel = { soltar(0f) }) { ch, y -> crudo += y; vt.addPosition(ch.uptimeMillis, Offset(0f, crudo)); val v = if (crudo > 0f) crudo else max(crudo * .16f, -40f * d); scope.launch { baja.snapTo(v) } }
            }
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { paneTitle = "Hoja"; dismiss { cerrar(); true } }
            .sombra(FORMA_ABAJO).clip(FORMA_ABAJO).background(pal.sheet).filoDock(FORMA_ABAJO, pal)) {
            Column {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(38.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(pal.text.copy(alpha = .26f))) }
                Column(Modifier.weight(1f, fill = false).verticalScroll(sc).then(if (Est.reducido) Modifier else Modifier.animateContentSize(spring(dampingRatio = .9f, stiffness = 420f)))
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)) { content() }
                Spacer(Modifier.height(abajo + 48.dp))
            }
        }
    }
}

/** Contorno que va del botón (un círculo donde tocaste) a toda la pantalla. */
private class DelBoton(val o: Offset, val r: Float, val v: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        fun m(a: Float, b: Float) = a + (b - a) * v
        val q = Rect(m(o.x - r, 0f), m(o.y - r, 0f), m(o.x + r, size.width), m(o.y + r, size.height))
        return Outline.Rounded(RoundRect(q, CornerRadius(m(r, 0f).coerceAtLeast(0f))))
    }
}

/** Pantalla completa que nace del botón que tocaste y vuelve a él al cerrar (Ajustes). También se cierra tirando hacia abajo desde arriba. */
@Composable
fun PantallaDe(visible: Boolean, pal: Pal, onCerrar: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val ab = remember { Animatable(0f) }
    val atras = remember { Animatable(0f) }
    val baja = remember { Animatable(0f) }
    var montada by remember { mutableStateOf(false) }
    var origen by remember { mutableStateOf(Offset.Unspecified) }
    val cerrar by rememberUpdatedState(onCerrar)
    LaunchedEffect(visible) {
        if (visible) {
            if (!montada) { origen = Dedo.reciente(); ab.snapTo(0f) }
            baja.snapTo(0f); atras.snapTo(0f); montada = true
            if (Est.reducido) ab.snapTo(1f) else ab.animateTo(1f, spring(dampingRatio = .9f, stiffness = 340f))
        } else if (montada) {
            if (Est.reducido) ab.snapTo(0f) else ab.animateTo(0f, tween(240, easing = androidx.compose.animation.core.CubicBezierEasing(.4f, 0f, .2f, 1f)))
            montada = false
        }
    }
    PideFrecuencia(visible, 700)
    androidx.activity.compose.PredictiveBackHandler(enabled = visible && !Est.recargando) { progreso ->
        try { progreso.collect { e -> atras.snapTo(CURVA_ATRAS.transform(e.progress)) }; cerrar() }
        catch (e: kotlin.coroutines.cancellation.CancellationException) { scope.launch { atras.animateTo(0f, resorte) }; throw e }
    }
    if (!montada) return
    val umbral = 110f * androidx.compose.ui.platform.LocalDensity.current.density
    LaunchedEffect(Unit) { snapshotFlow { baja.value > umbral }.collect { if (it && visible) Tacto.umbral() } }
    val anidado = remember { object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0f && baja.value > 0f) { val c = max(available.y, -baja.value); scope.launch { baja.snapTo(baja.value + c) }; return Offset(0f, c) }
            return Offset.Zero
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            @Suppress("DEPRECATION")
            if (available.y > 0f && source == NestedScrollSource.Drag) { scope.launch { baja.snapTo(baja.value + available.y * .7f) }; return Offset(0f, available.y) }
            return Offset.Zero
        }
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (baja.value > umbral || (baja.value > 0f && available.y > 1400f)) cerrar() else if (baja.value != 0f) baja.animateTo(0f, resorte)
            return available
        }
    } }
    Box(Modifier.fillMaxSize().graphicsLayer {
        val o = if (origen.isSpecified) origen else Offset(size.width / 2f, size.height / 2f)
        // Tirar hacia abajo o el gesto atrás la van recogiendo hacia el botón
        val v = (ab.value - .10f * atras.value - .12f * (baja.value / umbral).coerceIn(0f, 1.4f)).coerceIn(0f, 1f)
        if (v < .999f) { clip = true; shape = DelBoton(o, 24.dp.toPx(), v) }
        translationY = baja.value * .35f
        alpha = (ab.value * 5f).coerceIn(0f, 1f)
    }.semantics { paneTitle = "Pantalla"; dismiss { cerrar(); true } }.fondoPantalla(pal).pointerInput(Unit) { detectTapGestures { } }) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = ((ab.value - .2f) / .5f).coerceIn(0f, 1f) }.nestedScroll(anidado)) { content() }
    }
}

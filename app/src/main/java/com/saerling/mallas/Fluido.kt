package com.saerling.mallas

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin

// =================================================================================================
// Fase 21: las 24 piezas de los catálogos (repos del dueño y apps abiertas). Nada se mueve de sitio:
// cambia cómo responde lo que ya está. Todo respeta «quitar animaciones» (Est.reducido).
// =================================================================================================

/**
 * Vocabulario háptico (de Rutas, ui/Tacto.kt, código del dueño): un significado por patrón, siempre el mismo.
 * Usa los efectos del sistema, así respeta el ajuste «Vibración al tocar» del teléfono.
 */
object Tacto {
    private var vista: WeakReference<View>? = null
    fun iniciar(v: View) { vista = WeakReference(v) }
    private fun hacer(constante: Int, alternativa: Int = HapticFeedbackConstants.VIRTUAL_KEY) {
        runCatching { vista?.get()?.performHapticFeedback(constante.takeIf { it >= 0 } ?: alternativa) }
    }
    /** Cambio pequeño de selección: pestaña, segmento, chip, color. */
    fun tic() = hacer(HapticFeedbackConstants.CLOCK_TICK)
    /** Interruptor encendido o apagado. */
    fun alternar(encendido: Boolean) = hacer(
        if (Build.VERSION.SDK_INT >= 34) (if (encendido) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF) else -1,
        HapticFeedbackConstants.CLOCK_TICK)
    /** Un gesto pasa su punto (la hoja ya se va a cerrar si sueltas). */
    fun umbral() = hacer(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else -1, HapticFeedbackConstants.CLOCK_TICK)
    /** Algo quedó hecho (aprobar una materia). */
    fun confirmar() = hacer(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else -1, HapticFeedbackConstants.CONTEXT_CLICK)
    /** Algo falló (no se pudo consultar el SIA). */
    fun rechazar() = hacer(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else -1, HapticFeedbackConstants.LONG_PRESS)
}

/** Un resorte por intención: todo se mueve «con la misma mano». Valores tomados como idea de apps de música (reescritos). */
object Mov {
    /** Elegir algo (píldoras, segmentos, interruptor). */
    val seleccionar = spring<Float>(dampingRatio = 0.76f, stiffness = 750f)
    /** Volver de un toque. */
    val presionar = spring<Float>(dampingRatio = 0.75f, stiffness = 1220f)
    /** Aparecer sin rebote. */
    val aparecer = spring<Float>(dampingRatio = 1f, stiffness = 450f)
    /** Salida que hereda la velocidad del dedo (se usa con initialVelocity). */
    val salida = spring<Float>(dampingRatio = 1f, stiffness = 500f)
}

/**
 * Frecuencia alta solo mientras algo se mueve por sí solo (Android 15+: la vista pide la categoría alta y la suelta
 * al rato). En versiones anteriores no hace nada: el sistema ya sube la frecuencia mientras tocas.
 */
object Frecuencia {
    private val hasta = WeakHashMap<View, Long>()
    fun pulso(v: View?, ms: Long = 700) {
        if (v == null || Build.VERSION.SDK_INT < 35) return
        val fin = SystemClock.uptimeMillis() + ms
        val antes = hasta[v] ?: 0L
        if (fin <= antes) return
        hasta[v] = fin
        runCatching { v.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH }
        v.postDelayed({
            if (Build.VERSION.SDK_INT >= 35 && SystemClock.uptimeMillis() >= (hasta[v] ?: 0L) - 5) runCatching { v.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT }
        }, ms + 10)
    }
}

/** Pide frecuencia alta un rato cada vez que cambia [clave] (no hace nada la primera vez). */
@Composable
fun PideFrecuencia(clave: Any?, ms: Long = 700) {
    val v = LocalView.current
    val primera = remember { booleanArrayOf(true) }
    LaunchedEffect(clave) { if (primera[0]) { primera[0] = false; return@LaunchedEffect }; Frecuencia.pulso(v, ms) }
}

/** Nada de estirón de Android al llegar al tope: en su lugar va el rebote de iOS (Rebote) donde hay desplazamiento propio. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SinEstiron(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) { content() }
}

/** ¿Se ve la pantalla de abajo? Con una hoja, Ajustes o una ventana encima, los bucles de adorno se detienen. */
val Est.vivo: Boolean get() = !drawer && foco == null && focoA == null && recorrido < 0 && menu == null && !capa && !anuncio && !respaldo && picker == null && horDet == null

/**
 * Bucle de 0 a 1 que se repite cada [periodo] ms, solo mientras [activo] (y nunca con las animaciones quitadas).
 * Se lee al dibujar: no recompone. Al detenerse se queda donde iba.
 */
@Composable
fun bucle(activo: Boolean, periodo: Int): FloatState {
    val t = remember { mutableFloatStateOf(0f) }
    if (activo && !Est.reducido) LaunchedEffect(periodo) {
        val desde = withFrameNanos { it } - (t.floatValue * periodo * 1_000_000L).toLong()
        while (true) withFrameNanos { n -> t.floatValue = (((n - desde) / 1_000_000L) % periodo) / periodo.toFloat() }
    }
    return t
}

// ---------- Rebote iOS al llegar al tope ----------
/*
 * La fórmula del rebote de UIKit y sus resortes están adaptados de compose-cupertino
 * (CupertinoOverscrollEffect.kt, Copyright (c) 2023-2024 Compose Cupertino project and open source contributors,
 * Apache License 2.0). Ver THIRD_PARTY.md.
 */
private const val COEF_BANDA = 0.55f

/** Lleva un desplazamiento «crudo» del dedo a lo que se ve: cuanto más tiras, más resiste (como en iOS). */
fun banda(crudo: Float, dimension: Float, densidad: Float): Float {
    if (dimension <= 0f || crudo == 0f) return 0f
    val d = crudo / densidad; val dim = dimension / densidad
    return sign(d) * (1f - 1f / (abs(d) * COEF_BANDA / dim + 1f)) * dim * densidad
}

/**
 * Rebote al llegar arriba o abajo: lo que sobra del dedo estira el contenido con resistencia creciente y, al soltar,
 * vuelve con un resorte; un lanzamiento que choca con el tope rebota una vez. Solo [desplazamiento] se lee al dibujar.
 */
class Rebote(private val scope: CoroutineScope, private val densidad: Float, private val vista: View?) : NestedScrollConnection {
    var alto = 0f
    private var crudo by mutableFloatStateOf(0f)
    val desplazamiento: Float get() = banda(crudo, alto, densidad)

    @Suppress("DEPRECATION")
    private fun esDedo(s: NestedScrollSource) = s == NestedScrollSource.Drag

    // La vuelta o el rebote en curso: si el dedo vuelve a tirar, se detiene ahí y el dedo manda (no pelean por el valor)
    private var animacion: kotlinx.coroutines.Job? = null
    private fun soltarAnimacion() { animacion?.let { if (it.isActive) it.cancel() }; animacion = null }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (esDedo(source)) soltarAnimacion()
        val c = crudo
        if (!esDedo(source) || c == 0f || available.y == 0f || sign(available.y) == sign(c)) return Offset.Zero
        // Primero se deshace lo estirado, luego se desplaza de verdad
        val nuevo = if (c > 0f) (c + available.y).coerceAtLeast(0f) else (c + available.y).coerceAtMost(0f)
        crudo = nuevo
        return Offset(0f, nuevo - c)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!esDedo(source) || available.y == 0f || Est.reducido) return Offset.Zero
        soltarAnimacion()
        crudo += available.y
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (crudo == 0f) return Velocity.Zero
        Frecuencia.pulso(vista, 600)
        // Se soltó estirado: vuelve con un resorte sin rebote que hereda la velocidad
        val desde = crudo / densidad
        val j = scope.launch { animate(desde, 0f, available.y / densidad, spring(stiffness = 200f, visibilityThreshold = 0.5f / densidad)) { v, _ -> crudo = v * densidad }; crudo = 0f }
        animacion = j; j.join()
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (abs(available.y) < 80f || crudo != 0f || Est.reducido) return Velocity.Zero
        Frecuencia.pulso(vista, 700)
        // El lanzamiento chocó con el tope: un rebote corto con la velocidad que traía
        val j = scope.launch { animate(0f, 0f, available.y / densidad, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 400f, visibilityThreshold = 0.5f / densidad)) { v, _ -> crudo = v * densidad }; crudo = 0f }
        animacion = j; j.join()
        return available
    }
}

@Composable
fun rememberRebote(): Rebote {
    val scope = rememberCoroutineScope()
    val d = androidx.compose.ui.platform.LocalDensity.current.density
    val v = LocalView.current
    return remember(d) { Rebote(scope, d, v) }
}

/** El rebote de la pantalla en la que estás (la cabecera crece cuando tiras hacia abajo). */
val LocalRebote = staticCompositionLocalOf<Rebote?> { null }

/** Lo que crece al tirar desde arriba: hasta un 4 % anclado arriba, y se asienta al soltar. */
fun Rebote?.crece(densidad: Float): Float {
    val d = this?.desplazamiento ?: 0f
    return if (d <= 0f) 1f else 1f + 0.04f * (d / (140f * densidad)).coerceIn(0f, 1f)
}

// ---------- Gesto atrás predictivo ----------
/*
 * Curva del gesto atrás de Android (0.1, 0.1, 0, 1), la misma que usa Mihon en PredictiveBackNavEntryDecorator.kt
 * (Copyright (C) 2007-2023 The Android Open Source Project, Apache License 2.0). Ver THIRD_PARTY.md.
 */
val CURVA_ATRAS = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

// ---------- Luz bajo el dedo ----------
/**
 * Un brillo radial suave que sigue al dedo en lo que flota y, al soltar, se abre en un destello que se apaga
 * (de Shiori, Vida.kt «destelloToque», código del dueño). Solo dibuja: no recompone ni toma el toque.
 */
@Composable
fun Modifier.luzDedo(tinta: Color): Modifier {
    if (Est.reducido) return this
    var pos by remember { mutableStateOf(Offset.Unspecified) }
    val brillo = remember { Animatable(0f) }
    val abre = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val fuerza = if (Est.dark) 0.16f else 0.07f
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            pos = d.position
            scope.launch { abre.snapTo(0f); brillo.animateTo(1f, tween(140, easing = SALIDA)) }
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == d.id } ?: break
                if (!c.pressed) break
                pos = c.position
            }
            scope.launch {
                launch { abre.animateTo(1f, tween(560, easing = SALIDA)) }
                brillo.animateTo(0f, tween(560, easing = SALIDA))
            }
        }
    }.drawBehind {
        val b = brillo.value; val p = pos
        if (b <= 0.002f || p == Offset.Unspecified) return@drawBehind
        val r = size.height * (1.1f + abre.value * 1.4f)
        drawCircle(Brush.radialGradient(listOf(tinta.copy(alpha = fuerza * b), tinta.copy(alpha = 0f)), center = p, radius = r), r, p)
    }
}

// ---------- Palomita que se traza ----------
/** La palomita de 24×24 (M5 12.5 l4.5 4.5 L19 7.5) dibujada como un trazo que avanza en 220 ms (de ArsNova, código del dueño). */
@Composable
fun CheckTrazado(c: Color, tam: Dp, grosor: Float, animar: Boolean = true, retraso: Long = 0L) {
    val p = remember { Animatable(if (animar && !Est.reducido) 0f else 1f) }
    LaunchedEffect(Unit) { if (p.value < 1f) { kotlinx.coroutines.delay(retraso); p.animateTo(1f, tween(220, easing = SALIDA)) } }
    Canvas(Modifier.size(tam)) {
        val k = size.minDimension / 24f
        val v = p.value
        if (v <= 0f) return@Canvas
        val camino = Path().apply { moveTo(5f * k, 12.5f * k); lineTo(9.5f * k, 17f * k); lineTo(19f * k, 7.5f * k) }
        val trazo = if (v >= 1f) camino else Path().also { s -> val pm = PathMeasure(); pm.setPath(camino, false); pm.getSegment(0f, pm.length * v, s, true) }
        drawPath(trazo, c, style = Stroke(grosor * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// ---------- Cargador de 12 radios ----------
/**
 * Cargador al estilo de iOS (de Rutas, ui/Expresivo.kt «IndicadorCarga», código del dueño): doce radios redondeados que
 * se apagan en círculo, a saltos de 1/12 cada ~83 ms. Se dibuja en 16 dp centrado en su caja (que no cambia de tamaño).
 */
@Composable
fun Cargador12(c: Color, modifier: Modifier = Modifier, diametro: Dp = 16.dp) {
    val t = bucle(Est.vivo, 1000)
    Canvas(modifier) {
        val paso = if (Est.reducido) 0 else (t.floatValue * 12f).toInt() % 12
        val r = diametro.toPx() / 2f
        val cen = Offset(size.width / 2f, size.height / 2f)
        val g = r * 0.2f
        for (k in 0 until 12) {
            val edad = (paso - k + 12) % 12
            val a = (1f - edad / 12f).coerceAtLeast(0.2f)
            val ang = (k / 12f) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val dx = cos(ang); val dy = sin(ang)
            drawLine(c.copy(alpha = c.alpha * a), Offset(cen.x + dx * r * 0.45f, cen.y + dy * r * 0.45f),
                Offset(cen.x + dx * (r - g / 2f), cen.y + dy * (r - g / 2f)), strokeWidth = g, cap = StrokeCap.Round)
        }
    }
}

// ---------- Halo en la punta de la barra de avance ----------
/** Un halo radial del color de la barra en su punta (de Shiori, Flujo.kt «BarraLuminosa»). [p] se lee al dibujar. */
fun Modifier.haloPunta(c: Color, p: () -> Float): Modifier = this.then(Modifier.drawWithCache {
    val fuerza = if (Est.dark) 0.42f else 0.2f
    val r = size.height * 3.2f
    onDrawWithContent {
        drawContent()
        val v = p()
        if (v < 0.02f) return@onDrawWithContent
        val x = (size.width * v).coerceIn(r * 0.2f, size.width)
        val cen = Offset(x - size.height / 2f, size.height / 2f)
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = fuerza), c.copy(alpha = 0f)), center = cen, radius = r), r, cen)
    }
})

// ---------- Grano de papel ----------
private var granoMosaico: androidx.compose.ui.graphics.ImageBitmap? = null
private fun mosaicoGrano(): androidx.compose.ui.graphics.ImageBitmap = granoMosaico ?: run {
    val n = 128
    val b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
    val r = java.util.Random(21)
    val px = IntArray(n * n) { val v = r.nextInt(256); android.graphics.Color.argb(255, v, v, v) }
    b.setPixels(px, 0, n, 0, 0, n, n)
    b.asImageBitmap().also { granoMosaico = it }
}

/** Grano B/N muy tenue (de codice, Componentes.kt «papel»): el crema de Día se siente papel; en Noche casi no se ve y quita bandas. */
fun Modifier.grano(oscuro: Boolean): Modifier = this.then(Modifier.drawWithCache {
    val pincel = ShaderBrush(ImageShader(mosaicoGrano(), TileMode.Repeated, TileMode.Repeated))
    val a = if (oscuro) 0.018f else 0.045f
    onDrawBehind { drawRect(pincel, alpha = a) }
})

// ---------- Punto «ahora» que respira ----------
/** Un aro del mismo color crece a 2,6× y se apaga en 1,6 s, en bucle, mientras [activo] (de Rutas, dot.tsx). */
@Composable
fun Modifier.respira(c: Color, activo: Boolean): Modifier {
    val t = bucle(activo && Est.vivo, 1600)
    if (!activo || Est.reducido) return this
    return this.drawBehind {
        val v = t.floatValue
        val r0 = size.minDimension / 2f
        drawCircle(c.copy(alpha = 0.55f * (1f - v) * (1f - v)), r0 * (1f + 1.6f * v), center)
    }
}

// ---------- Origen del cambio de tema ----------
/** Dónde tocaste Noche o Día (en coordenadas de la ventana), para que el tema nuevo se abra desde ahí. */
object OrigenTema { var p = Offset.Unspecified; var t = 0L }

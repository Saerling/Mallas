package com.saerling.mallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp

/** Salida fuerte (rápida al empezar, suave al llegar), la misma para trazos, tinta y tarjetas. */
val SALIDA = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Duración total del trazo de conexiones en la hoja de presión larga. */
const val TRAZO_MS = 600f

/** Avance 0..1 de un tramo que empieza a los [retraso] ms y dura [dur] ms, dentro de una línea de tiempo en ms. */
fun tramo(ms: Float, retraso: Float, dur: Float): Float = SALIDA.transform(((ms - retraso) / dur).coerceIn(0f, 1f))

/** Recorta solo arriba y abajo: el dígito que rueda no se sale, pero la cursiva no pierde la punta. */
fun Modifier.recorteVertical(): Modifier = drawWithContent {
    clipRect(left = -size.width, top = 0f, right = size.width * 2f, bottom = size.height) { this@drawWithContent.drawContent() }
}

private val RESORTE_RUEDA = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

private fun numeroDe(s: String): Double =
    s.replace(',', '.').filter { it.isDigit() || it == '.' || it == '-' }.let { t -> t.toDoubleOrNull() ?: t.substringBefore('.').toDoubleOrNull() ?: 0.0 }

/**
 * Cifra que rueda como un odómetro: cada dígito cambia por separado, hacia arriba si el número sube y hacia abajo si baja.
 * Usa el estilo que le pases (con tnum en Geist para que el ancho no salte). Al aparecer no anima: solo cuando cambia.
 */
@Composable
fun Rueda(valor: String, style: TextStyle, modifier: Modifier = Modifier) {
    if (Est.reducido) { BasicText(valor, modifier, style, maxLines = 1); return }
    val num = numeroDe(valor)
    val ant = remember { doubleArrayOf(num) }
    val sube = remember(valor) { val s = num >= ant[0]; ant[0] = num; s }
    Row(modifier.clearAndSetSemantics { contentDescription = valor }) {
        val n = valor.length
        valor.forEachIndexed { i, ch ->
            // Cada cifra se reconoce por su lugar desde la derecha (unidades, decenas…), así 9,8 → 10,1 rueda donde debe
            key(n - i) {
                if (ch.isDigit()) AnimatedContent(ch, Modifier.recorteVertical(), transitionSpec = {
                    val d = if (sube) 1 else -1
                    (slideInVertically(RESORTE_RUEDA) { h -> h * d } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(RESORTE_RUEDA) { h -> -h * d } + fadeOut(tween(120))) using SizeTransform(clip = false)
                }, label = "rueda") { c -> BasicText(c.toString(), style = style, maxLines = 1) }
                else BasicText(ch.toString(), style = style, maxLines = 1)
            }
        }
    }
}

/** Frase en serif con una cifra que rueda en medio, en cursiva: «Llevas *42,3 %* de tu carrera». Se parte en líneas como un texto normal. */
@Composable
fun FraseRueda(antes: String, valor: String, despues: String, size: Int, c: Color, modifier: Modifier = Modifier, acc: Color = c) {
    val base = TextStyle(fontFamily = Serif, fontSize = size.sp, color = c, letterSpacing = (-0.01f * size).sp, lineHeight = (size * 1.15f).sp)
    val cifra = base.copy(fontStyle = FontStyle.Italic, color = acc, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
    if (Est.reducido) {
        BasicText(buildAnnotatedString { append(antes); withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = acc)) { append(valor) }; append(despues) }, modifier, base)
        return
    }
    val medidor = rememberTextMeasurer()
    val dens = LocalDensity.current
    // El hueco mide lo mismo que la Rueda: suma de cada carácter medido aparte (así se dibuja), para que el «%» nunca quede apretado
    val tam = remember(valor, size, c, dens.fontScale, dens.density) {
        var w = 0; var h = 0
        valor.forEach { ch -> val t = medidor.measure(ch.toString(), cifra).size; w += t.width; h = maxOf(h, t.height) }
        androidx.compose.ui.unit.IntSize(w, h)
    }
    val hueco = with(dens) { Placeholder(tam.width.toSp(), tam.height.toSp(), PlaceholderVerticalAlign.TextCenter) }
    val texto = remember(antes, despues) { buildAnnotatedString { append(antes); appendInlineContent("cifra", valor); append(despues) } }
    BasicText(texto, modifier.clearAndSetSemantics { contentDescription = antes + valor + despues }, base,
        inlineContent = mapOf("cifra" to InlineTextContent(hueco) { Rueda(valor, cifra, Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) }))
}

// =================================================================================================
// Pulido (fase 19): lo mismo de siempre, con más cuidado. Nada nuevo a la vista.
// =================================================================================================
/** Filo de 1 px en oscuro: más claro arriba (como luz que cae) y casi nada abajo. */
private val FILO_OSCURO = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.015f)))
/** Lo mismo para lo que flota (barra, búsqueda, hojas): un poco más de brillo arriba. */
private val FILO_DOCK = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.17f), Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.045f)))

/** Borde de las tarjetas: en oscuro el filo con brillo arriba; en claro, el borde de siempre. */
fun Modifier.filo(forma: androidx.compose.ui.graphics.Shape, pal: Pal): Modifier =
    if (Est.dark) border(1.dp, FILO_OSCURO, forma) else border(1.dp, pal.border, forma)

/** Borde de lo que flota encima (barra, búsqueda, hojas): en oscuro con un poco más de brillo arriba. */
fun Modifier.filoDock(forma: androidx.compose.ui.graphics.Shape, pal: Pal): Modifier =
    if (Est.dark) border(1.dp, FILO_DOCK, forma) else border(1.dp, pal.dockEdge, forma)

/** Sombra muy suave para lo que flota, solo en claro (en negro no se vería). Va antes del recorte. */
fun Modifier.sombra(forma: androidx.compose.ui.graphics.Shape): Modifier =
    if (Est.dark) this else shadow(16.dp, forma, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.16f))

/** Lo que ya apareció una vez (cada pestaña escalona su contenido solo la primera vez que se abre). */
val VISTOS = HashSet<String>()

/**
 * Aparición escalonada: la primera vez que se ve, sube 8 dp y se aclara, [orden] × 45 ms después de los anteriores.
 * Solo opacidad y traslación en la capa (nunca bloquea el toque ni recompone); en el arranque espera a que la entrada se abra.
 */
@Composable
fun Modifier.aparece(clave: String, orden: Int): Modifier {
    val k = "$clave#$orden"
    val primera = remember(k) { k !in VISTOS && !Est.reducido }
    if (!primera) return this
    val p = remember(k) { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(k) {
        androidx.compose.runtime.snapshotFlow { Est.entradaFin }.first { it }
        kotlinx.coroutines.delay(orden * 45L)
        p.animateTo(1f, tween(460, easing = SALIDA))
        VISTOS += k
    }
    return graphicsLayer { val v = p.value; alpha = v; translationY = (1f - v) * 8.dp.toPx() }
}

/**
 * Cambio de tema sin salto: al cambiar el fondo, encima queda un velo del color anterior que se desvanece en 320 ms.
 * Se lee al dibujar; con las animaciones quitadas, el cambio es directo.
 */
@Composable
fun Modifier.veloTema(bg: Color): Modifier {
    var antes by remember { androidx.compose.runtime.mutableStateOf(bg) }
    val v = remember { androidx.compose.animation.core.Animatable(0f) }
    var color by remember { androidx.compose.runtime.mutableStateOf(bg) }
    // Fase 21: si el cambio vino de tocar Noche o Día, el tema nuevo se abre en un círculo desde el dedo (de ArsNova)
    val enVentana = remember { floatArrayOf(0f, 0f) }
    var centro by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Unspecified) }
    val vista = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.LaunchedEffect(bg) {
        if (bg == antes) return@LaunchedEffect
        color = antes; antes = bg
        // Con las animaciones quitadas, el cambio es directo (y si quedó un velo a medias, se quita)
        if (Est.reducido) { v.snapTo(0f); return@LaunchedEffect }
        val o = OrigenTema.p
        val reciente = android.os.SystemClock.uptimeMillis() - OrigenTema.t < 4000
        centro = if (reciente && o != androidx.compose.ui.geometry.Offset.Unspecified) androidx.compose.ui.geometry.Offset(o.x - enVentana[0], o.y - enVentana[1]) else androidx.compose.ui.geometry.Offset.Unspecified
        Frecuencia.pulso(vista, 650)
        v.snapTo(1f)
        if (centro != androidx.compose.ui.geometry.Offset.Unspecified) v.animateTo(0f, tween(520, easing = SALIDA)) else v.animateTo(0f, tween(340, easing = SALIDA))
    }
    return this.onGloballyPositioned { val q = it.positionInWindow(); enVentana[0] = q.x; enVentana[1] = q.y }.drawWithContent {
        drawContent(); val a = v.value
        if (a <= 0.001f) return@drawWithContent
        val c = centro
        if (c == androidx.compose.ui.geometry.Offset.Unspecified) { drawRect(color, alpha = a); return@drawWithContent }
        // El color anterior queda fuera de un círculo que crece hasta la esquina más lejana
        val lejos = maxOf(c.getDistance(), (c - androidx.compose.ui.geometry.Offset(size.width, 0f)).getDistance(),
            (c - androidx.compose.ui.geometry.Offset(0f, size.height)).getDistance(), (c - androidx.compose.ui.geometry.Offset(size.width, size.height)).getDistance())
        val r = lejos * (1f - a)
        val agujero = androidx.compose.ui.graphics.Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
        clipPath(agujero, androidx.compose.ui.graphics.ClipOp.Difference) { this@drawWithContent.drawRect(color) }
    }
}

/** Degradado del fondo hacia transparente: lo que pasa por debajo de una barra se desvanece en vez de cortarse.
 * Termina en el mismo color con alfa 0 (no en Color.Transparent, que es negro): en claro no deja una franja gris. */
fun Modifier.desvanece(bg: Color, alto: androidx.compose.ui.unit.Dp): Modifier =
    height(alto).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.6f * bg.alpha), bg.copy(alpha = 0f))))

// =================================================================================================
// Fase 20: lo que da carácter a Semilleros UNAL, sin mover nada de sitio
// =================================================================================================
/**
 * Retícula muy tenue detrás de la cabecera (líneas de 1 px cada 44 dp), como el fondo del héroe de Semilleros:
 * se desvanece hacia abajo y hacia los lados y sube con el desplazamiento. Todo se arma una vez y solo se traslada al dibujar.
 */
fun Modifier.reticula(pal: Pal): Modifier = drawWithCache {
    val celda = 44.dp.toPx(); val grosor = (0.6f * density).coerceAtLeast(1f)
    val arriba = Est.top.toPx(); val alto = minOf(arriba + 300.dp.toPx(), size.height)
    val tinta = pal.text.copy(alpha = if (Est.dark) 0.075f else 0.065f)
    val cx = size.width / 2f
    // Columnas simétricas desde el centro; cada una se apaga hacia abajo y pesa menos cerca de los bordes
    val xs = ArrayList<Float>(); var x = cx % celda; while (x < size.width) { xs += x; x += celda }
    val cols = xs.map { cx0 -> val borde = 1f - ((cx0 - cx) / cx).let { it * it } * 0.85f
        cx0 to androidx.compose.ui.graphics.Brush.verticalGradient(0f to tinta.copy(alpha = tinta.alpha * borde), 1f to Color.Transparent, startY = arriba, endY = alto) }
    val filas = ArrayList<Pair<Float, androidx.compose.ui.graphics.Brush>>(); var y = arriba
    while (y < alto) { val f = (1f - (y - arriba) / (alto - arriba)).coerceIn(0f, 1f); val c = tinta.copy(alpha = tinta.alpha * f * f)
        filas += y to androidx.compose.ui.graphics.Brush.horizontalGradient(0f to Color.Transparent, 0.5f to c, 1f to Color.Transparent); y += celda }
    onDrawBehind {
        if (alto <= arriba) return@onDrawBehind
        cols.forEach { (cx0, b) -> drawLine(b, androidx.compose.ui.geometry.Offset(cx0, arriba), androidx.compose.ui.geometry.Offset(cx0, alto), grosor) }
        filas.forEach { (y0, b) -> drawLine(b, androidx.compose.ui.geometry.Offset(0f, y0), androidx.compose.ui.geometry.Offset(size.width, y0), grosor) }
    }
}

/** El puntito de color delante de la etiqueta mono («• DIRECTORIO DE INVESTIGACIÓN»), colgado en el margen: el texto no se corre. */
fun Modifier.puntoColgado(c: Color): Modifier = drawBehind {
    drawCircle(c, 2.5.dp.toPx(), androidx.compose.ui.geometry.Offset(-9.dp.toPx(), size.height / 2f))
}

/**
 * Titular que sube por su línea, como en Semilleros: la primera vez que se ve, el texto entra desde abajo dentro de su propio
 * renglón (recortado arriba y abajo solo mientras dura). Con las animaciones quitadas, no hace nada.
 */
@Composable
fun Modifier.revela(clave: String, orden: Int = 0): Modifier {
    val k = "$clave#linea$orden"
    val primera = remember(k) { k !in VISTOS && !Est.reducido }
    if (!primera) return this
    val p = remember(k) { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(k) {
        androidx.compose.runtime.snapshotFlow { Est.entradaFin }.first { it }
        kotlinx.coroutines.delay(40L + orden * 110L)
        p.animateTo(1f, tween(640, easing = SALIDA))
        VISTOS += k
    }
    return drawWithContent {
        if (p.value >= 1f) drawContent()
        else clipRect(left = -size.width, top = -size.height * 0.1f, right = size.width * 2f, bottom = size.height * 1.02f) { this@drawWithContent.drawContent() }
    }.graphicsLayer { translationY = (1f - p.value) * size.height * 1.1f }
}

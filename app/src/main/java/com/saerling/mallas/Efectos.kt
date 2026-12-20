package com.saerling.mallas

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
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
fun FraseRueda(antes: String, valor: String, despues: String, size: Int, c: Color, modifier: Modifier = Modifier) {
    val base = TextStyle(fontFamily = Serif, fontSize = size.sp, color = c, letterSpacing = (-0.01f * size).sp, lineHeight = (size * 1.15f).sp)
    val cifra = base.copy(fontStyle = FontStyle.Italic, lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
    if (Est.reducido) {
        BasicText(buildAnnotatedString { append(antes); withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(valor) }; append(despues) }, modifier, base)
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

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
import androidx.compose.foundation.layout.heightIn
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

// ---------- Ventana con recompensa: un tema extra a cambio de ver un video (anuncio opcional) ----------

val NordOscuro = Pal(Color(0xFF2E3440), Color(0xFF3B4252), Color(0xFF434C5E), Color(0x14ECEFF4), Color(0x1AECEFF4), Color(0xFFECEFF4), Color(0xFFB7C0CF),
    Color(0xFF9DA8BB), Color(0xFF88C0D0), Color(0xFF2E3440), Color(0xFFA3BE8C), Color(0xFFEBCB8B), Color(0xFFBF616A), Color(0xFF4C566A),
    Color(0xFF81A1C1), Color(0xFFBF616A), Color(0xFFEBCB8B), Color(0xFF8FBCBB), Color(0xF53B4252), Color(0x1AECEFF4), Color(0x8C1F232B), Color(0xFF3B4252))
val NordClaro = Pal(Color(0xFFECEFF4), Color(0xFFF8F9FB), Color(0xFFE5E9F0), Color(0xFFE5E9F0), Color(0xFFD8DEE9), Color(0xFF2E3440), Color(0xFF4C566A),
    Color(0xFF616E88), Color(0xFF4C6E99), Color(0xFFFFFFFF), Color(0xFF7E9C67), Color(0xFFD08770), Color(0xFFBF616A), Color(0xFFB4BCCB),
    Color(0xFF5E81AC), Color(0xFFBF616A), Color(0xFFC9A24E), Color(0xFF6F9F9E), Color(0xF5ECEFF4), Color(0x142E3440), Color(0x472E3440), Color(0xFFECEFF4))

/** Ventana grande y clara, con las dos opciones abajo del mismo tamaño. Sale sola una vez como mucho, y desde Ajustes cuando quieras. */
@Composable
fun VentanaRecompensa(pal: Pal, a: Acciones) {
    val visible = Est.anuncio
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
            Box(Modifier.fillMaxSize().background(pal.scrim).pointerInput(Unit) { detectTapGestures { if (Est.anuncioEstado != "mostrando") a.anuncioNo() } })
        }
        AnimatedVisibility(visible, Modifier.align(Alignment.Center),
            enter = fadeIn(tween(200)) + androidx.compose.animation.scaleIn(spring(dampingRatio = 0.8f, stiffness = 420f), initialScale = 0.94f),
            exit = fadeOut(tween(150)) + androidx.compose.animation.scaleOut(tween(150), targetScale = 0.97f)) {
            val n = if (Est.dark) NordOscuro else NordClaro
            // Con letra grande o pantalla baja, la ventana no se sale: se desplaza por dentro
            val altoMax = (androidx.compose.ui.platform.LocalView.current.height / androidx.compose.ui.platform.LocalDensity.current.density).dp - Est.top - Est.bottom - 24.dp
            Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth().heightIn(max = altoMax.coerceAtLeast(240.dp)).sombra(RoundedCornerShape(32.dp)).clip(RoundedCornerShape(32.dp)).background(pal.sheet)
                .filoDock(RoundedCornerShape(32.dp), pal).pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(20.dp)) {
                // Vista previa del tema: así se vería tu malla
                Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp)).background(n.bg).padding(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        T("Semestre 1", ts(15, 600, n.text, -0.3f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(n.F to "Cálculo", n.N to "Química", n.L to "Física").forEachIndexed { i, (c, t) ->
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (i == 0) n.ink else n.surface).padding(10.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                                    Spacer(Modifier.height(10.dp))
                                    T(t, ts(12, 600, if (i == 0) n.inkOn else n.text), max = 1)
                                    T("4 CR", ts(12, 500, if (i == 0) n.inkOn.copy(alpha = 0.7f) else n.faint, 0.8f, true), max = 1)
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(n.surface2)) {
                            Box(Modifier.fillMaxWidth(0.42f).fillMaxHeight().clip(CircleShape).background(n.live))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Eyebrow("Opcional", pal.faint)
                Spacer(Modifier.height(4.dp))
                TS("Tema *Nord* para tu malla", 32, pal.text)
                Spacer(Modifier.height(8.dp))
                T("Mira un video corto y el tema queda tuyo para siempre. Si prefieres no verlo, Mallas sigue exactamente igual.",
                    ts(14, 400, pal.dim, lh = 20f))
                if (Est.anuncioEstado == "error") {
                    Spacer(Modifier.height(10.dp))
                    T("No hay un video disponible ahora. Puedes intentarlo más tarde desde Ajustes.", ts(14, 500, pal.alert, lh = 18f))
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val cargando = Est.anuncioEstado == "cargando" || Est.anuncioEstado == "mostrando"
                    Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(18.dp)).background(pal.chip)
                        .toque("Ahora no", enabled = Est.anuncioEstado != "mostrando") { a.anuncioNo() }, contentAlignment = Alignment.Center) {
                        T("Ahora no", ts(16, 600, pal.text))
                    }
                    Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(18.dp)).background(pal.ink)
                        .toque("Ver video", enabled = !cargando) { a.verAnuncio() }, contentAlignment = Alignment.Center) {
                        T(if (cargando) "Cargando…" else "Ver video", ts(16, 600, pal.inkOn))
                    }
                }
            }
        }
    }
}

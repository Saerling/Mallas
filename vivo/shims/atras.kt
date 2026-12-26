package androidx.activity.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class Avance(val progress: Float)
/** Quién responde al botón Atrás: el último que se abrió. */
object Atras { val pila = ArrayList<() -> Unit>(); fun tocar(): Boolean { val f = pila.lastOrNull() ?: return false; f(); return true } }
@Composable fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val f by rememberUpdatedState(onBack)
    DisposableEffect(enabled) { val g = { f() }; if (enabled) Atras.pila.add(g); onDispose { Atras.pila.remove(g) } }
}
@Composable fun PredictiveBackHandler(enabled: Boolean = true, onBack: suspend (Flow<Avance>) -> Unit) {
    val s = rememberCoroutineScope(); val f by rememberUpdatedState(onBack)
    DisposableEffect(enabled) { val g: () -> Unit = { s.launch { f(emptyFlow()) } }; if (enabled) Atras.pila.add(g); onDispose { Atras.pila.remove(g) } }
}

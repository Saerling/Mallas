package androidx.compose.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf

val LocalView = staticCompositionLocalOf<android.view.View> { error("sin vista") }
class Configuracion(val screenHeightDp: Int, val fontScale: Float)
val LocalConfiguration = staticCompositionLocalOf { Configuracion(800, 1f) }

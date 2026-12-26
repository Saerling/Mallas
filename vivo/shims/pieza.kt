package com.saerling.mallas.pieza

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.getOrNull
import com.saerling.mallas.nodoPieza
import androidx.compose.ui.semantics.semantics as original

/** Igual que semantics, y además recuerda cómo se llama la pieza y dónde está. */
fun Modifier.semantics(mergeDescendants: Boolean = false, properties: SemanticsPropertyReceiver.() -> Unit): Modifier {
    val c = SemanticsConfiguration(); runCatching { c.properties() }
    val panel = c.getOrNull(SemanticsProperties.PaneTitle)
    val d = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""
    return (if (panel != null) nodoPieza("capa", panel) else if (d.isNotBlank()) nodoPieza("desc", d) else Modifier).let { this.then(it) }.original(mergeDescendants, properties)
}

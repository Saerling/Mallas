package android.view

@JsFun("(f, ms) => { setTimeout(f, ms) }") private external fun luego(f: () -> Unit, ms: Int)
class View {
    var width = 0; var height = 0; var requestedFrameRate = 0f
    val resources = Recursos()
    private val oyentes = ArrayList<OnLayoutChangeListener>()
    fun postDelayed(f: () -> Unit, ms: Long): Boolean { luego(f, ms.toInt()); return true }
    fun performHapticFeedback(c: Int): Boolean = true
    fun addOnLayoutChangeListener(o: OnLayoutChangeListener) { oyentes.add(o) }
    fun removeOnLayoutChangeListener(o: OnLayoutChangeListener) { oyentes.remove(o) }
    fun medir(w: Int, h: Int) { width = w; height = h; oyentes.toList().forEach { it.onLayoutChange(this, 0, 0, w, h, 0, 0, w, h) } }
    fun interface OnLayoutChangeListener { fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) }
    companion object { const val REQUESTED_FRAME_RATE_CATEGORY_HIGH = -4f; const val REQUESTED_FRAME_RATE_CATEGORY_DEFAULT = 0f }
}
object HapticFeedbackConstants { const val VIRTUAL_KEY = 1; const val CLOCK_TICK = 4; const val TOGGLE_ON = 21; const val TOGGLE_OFF = 22; const val GESTURE_THRESHOLD_ACTIVATE = 23
    const val CONFIRM = 16; const val CONTEXT_CLICK = 6; const val REJECT = 17; const val LONG_PRESS = 0 }
class Medidas { val touchSlop = 8f; var density = 1f; var widthPixels = 0; var heightPixels = 0 }
class Recursos { val displayMetrics = Medidas() }

package android.os

/** Piezas de Android que usa la interfaz, hechas para el navegador. */
@JsFun("() => performance.now()") private external fun ahoraMs(): Double
@JsFun("(f, ms) => { setTimeout(f, ms) }") private external fun luego(f: () -> Unit, ms: Int)
object SystemClock { fun uptimeMillis(): Long = ahoraMs().toLong() + 100_000L }
object Build { object VERSION { const val SDK_INT = 34 } }
class Looper private constructor() { companion object { private val u = Looper(); fun getMainLooper() = u } }
class Handler(l: Looper) { fun postDelayed(f: () -> Unit, ms: Long): Boolean { luego(f, ms.toInt()); return true } }

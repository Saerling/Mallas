package java.util

@JsFun("() => Date.now()") private external fun hoyMs(): Double
@JsFun("(t, k) => { const d = new Date(t); return [d.getFullYear(), d.getMonth(), d.getDate(), d.getDay() + 1, Math.round((new Date(d.getFullYear(), d.getMonth(), d.getDate()) - new Date(d.getFullYear(), 0, 1)) / 864e5) + 1, d.getHours(), d.getMinutes()][k] }")
private external fun parte(t: Double, k: Int): Int
@JsFun("(t, n) => { const d = new Date(t); d.setDate(d.getDate() + n); return +d }") private external fun masDias(t: Double, n: Int): Double
class Calendar private constructor(private var t: Double) {
    fun get(k: Int): Int = parte(t, k)
    fun add(k: Int, n: Int) { t = masDias(t, n) }
    fun clone(): Any = Calendar(t)
    companion object { const val YEAR = 0; const val MONTH = 1; const val DAY_OF_MONTH = 2; const val DAY_OF_WEEK = 3; const val DAY_OF_YEAR = 4; const val HOUR_OF_DAY = 5; const val MINUTE = 6
        fun getInstance() = Calendar(hoyMs()) }
}
class Locale(val l: String, val p: String)
class WeakHashMap<K, V> : MutableMap<K, V> by HashMap<K, V>()
/** El mismo azar de Java: la luz sale con los mismos granos que en el teléfono. */
class Random(s: Long) {
    constructor(s: Int) : this(s.toLong())
    private var x = (s xor 0x5DEECE66DL) and ((1L shl 48) - 1)
    private fun next(b: Int): Int { x = (x * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1); return (x ushr (48 - b)).toInt() }
    fun nextFloat(): Float = next(24) / (1 shl 24).toFloat()
}

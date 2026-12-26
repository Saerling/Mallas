package com.saerling.mallas

@JsFun("() => Date.now()") private external fun epoca(): Double
object System { fun currentTimeMillis(): Long = epoca().toLong() }
object Math { const val PI = kotlin.math.PI }
inline fun <R> synchronized(k: Any, f: () -> R): R = f()
private fun formato(f: String, a: List<Any?>, coma: Boolean): String {
    var n = 0
    return Regex("%(%|(0?)(\\d*)(\\.(\\d+))?([dfs]))").replace(f) { r ->
        if (r.value == "%%") return@replace "%"
        val v = a[n++]; val ancho = r.groupValues[3].toIntOrNull() ?: 0; val dec = r.groupValues[5].toIntOrNull() ?: 6
        val t = if (r.groupValues[6] == "f") { val d = (v as Number).toDouble(); var p = 1.0; repeat(dec) { p *= 10 }; val e = kotlin.math.round(kotlin.math.abs(d) * p).toLong()
            (if (d < 0 && e > 0) "-" else "") + (e / p.toLong()) + (if (dec > 0) (if (coma) "," else ".") + (e % p.toLong()).toString().padStart(dec, '0') else "") } else v.toString()
        t.padStart(ancho, if (r.groupValues[2] == "0") '0' else ' ')
    }
}
fun String.format(vararg a: Any?): String = formato(this, a.toList(), false)
fun String.Companion.format(l: java.util.Locale, f: String, vararg a: Any?): String = formato(f, a.toList(), l.l == "es")

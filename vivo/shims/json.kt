package org.json

/** Lector de JSON con los mismos nombres que usa la app. */
class JSONObject(internal val m: Map<String, Any?>) {
    constructor(s: String) : this(Lector(s).todo() as? Map<String, Any?> ?: throw IllegalArgumentException("no es un objeto"))
    fun opt(k: String): Any? = m[k]
    fun has(k: String) = k in m
    fun optString(k: String, d: String = ""): String = if (k in m) texto(m[k]) else d
    fun optInt(k: String, d: Int = 0): Int = when (val v = m[k]) { is Number -> v.toInt(); is String -> v.toDoubleOrNull()?.toInt() ?: d; else -> d }
    fun optLong(k: String, d: Long = 0L): Long = when (val v = m[k]) { is Number -> v.toLong(); is String -> v.toDoubleOrNull()?.toLong() ?: d; else -> d }
    fun optDouble(k: String, d: Double = Double.NaN): Double = when (val v = m[k]) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull() ?: d; else -> d }
    fun optBoolean(k: String, d: Boolean = false): Boolean = when (val v = m[k]) { is Boolean -> v; is String -> if (v == "true") true else if (v == "false") false else d; else -> d }
    fun optJSONObject(k: String): JSONObject? = (m[k] as? Map<String, Any?>)?.let { JSONObject(it) }
    fun optJSONArray(k: String): JSONArray? = (m[k] as? List<Any?>)?.let { JSONArray(it) }
    fun getJSONArray(k: String): JSONArray = optJSONArray(k) ?: throw IllegalArgumentException(k)
    fun getJSONObject(k: String): JSONObject = optJSONObject(k) ?: throw IllegalArgumentException(k)
    companion object {
        fun quote(s: String): String { val b = StringBuilder("\""); for (c in s) when { c == '"' -> b.append("\\\""); c == '\\' -> b.append("\\\\"); c == '\n' -> b.append("\\n"); c.code < 32 || c.code == 0x2028 || c.code == 0x2029 || c == '<' -> b.append("\\u" + c.code.toString(16).padStart(4, '0')); else -> b.append(c) }; return b.append('"').toString() }
    }
}
class JSONArray(internal val l: List<Any?>) {
    constructor(s: String) : this(Lector(s).todo() as? List<Any?> ?: throw IllegalArgumentException("no es una lista"))
    fun length() = l.size
    fun opt(i: Int): Any? = l.getOrNull(i)
    fun optString(i: Int, d: String = ""): String = if (i in l.indices) texto(l[i]) else d
    fun optInt(i: Int, d: Int = 0): Int = when (val v = l.getOrNull(i)) { is Number -> v.toInt(); is String -> v.toDoubleOrNull()?.toInt() ?: d; else -> d }
    fun optJSONObject(i: Int): JSONObject? = (l.getOrNull(i) as? Map<String, Any?>)?.let { JSONObject(it) }
    fun getJSONObject(i: Int): JSONObject = optJSONObject(i) ?: throw IllegalArgumentException("$i")
    fun optJSONArray(i: Int): JSONArray? = (l.getOrNull(i) as? List<Any?>)?.let { JSONArray(it) }
}
private fun texto(v: Any?): String = v?.toString() ?: "null"
private class Lector(val s: String) {
    var i = 0
    fun todo(): Any? { val v = valor(); b(); return v }
    private fun b() { while (i < s.length && s[i] <= ' ') i++ }
    private fun valor(): Any? { b()
        return when (val c = s[i]) {
            '{' -> { i++; val m = LinkedHashMap<String, Any?>(); b(); if (s[i] == '}') { i++; return m }
                while (true) { b(); val k = cadena(); b(); i++; m[k] = valor(); b(); if (s[i++] == '}') return m } }
            '[' -> { i++; val l = ArrayList<Any?>(); b(); if (s[i] == ']') { i++; return l }
                while (true) { l.add(valor()); b(); if (s[i++] == ']') return l } }
            '"' -> cadena()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> { val d = i; while (i < s.length && (s[i] in '0'..'9' || s[i] in "+-.eE")) i++; val t = s.substring(d, i); if (t.isEmpty()) throw IllegalArgumentException("JSON en $d: $c"); t.toLongOrNull() ?: t.toDouble() }
        }
    }
    private fun cadena(): String { i++; val b = StringBuilder()
        while (true) { val c = s[i++]
            if (c == '"') return b.toString()
            if (c != '\\') { b.append(c); continue }
            when (val e = s[i++]) { 'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> b.append('\r'); 'b' -> b.append('\b'); 'f' -> b.append('\u000C'); 'u' -> { b.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }; else -> b.append(e) }
        } }
}

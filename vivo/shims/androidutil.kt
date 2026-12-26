package android.util

@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
object Base64 { const val NO_WRAP = 2; fun encodeToString(b: ByteArray, f: Int): String = kotlin.io.encoding.Base64.encode(b) }

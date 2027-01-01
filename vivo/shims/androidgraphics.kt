package android.graphics

import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

object Color {
    fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    fun parseColor(s: String): Int {
        require(s.startsWith("#")); val h = s.drop(1); val v = h.toLong(16)
        return when (h.length) { 6 -> (v or 0xFF000000L).toInt(); 8 -> v.toInt(); else -> throw IllegalArgumentException(s) }
    }
    fun HSVToColor(hsv: FloatArray): Int {
        val h = ((hsv[0] % 360f) + 360f) % 360f / 60f; val s = hsv[1]; val v = hsv[2]; val i = h.toInt(); val f = h - i
        val p = v * (1 - s); val q = v * (1 - s * f); val t = v * (1 - s * (1 - f))
        val (r, g, b) = when (i % 6) { 0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t); 3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q) }
        fun c(x: Float) = (x * 255f + .5f).toInt().coerceIn(0, 255)
        return rgb(c(r), c(g), c(b))
    }
}
class Bitmap(val sk: org.jetbrains.skia.Bitmap) {
    val width: Int get() = sk.width
    val height: Int get() = sk.height
    enum class Config { ARGB_8888 }
    enum class CompressFormat { JPEG }
    fun compress(f: CompressFormat, q: Int, o: java.io.ByteArrayOutputStream): Boolean {
        val im = Image.makeFromBitmap(sk)
        val d = im.encodeToData(EncodedImageFormat.JPEG, q) ?: im.encodeToData(EncodedImageFormat.PNG) ?: return false
        o.b = d.bytes; return true
    }
    companion object {
        fun createBitmap(w: Int, h: Int, c: Config): Bitmap = Bitmap(org.jetbrains.skia.Bitmap().apply { allocN32Pixels(w, h); erase(0) })
        fun createBitmap(px: IntArray, w: Int, h: Int, c: Config): Bitmap {
            val b = ByteArray(px.size * 4)
            for (i in px.indices) { val p = px[i]; b[i * 4] = (p shr 16).toByte(); b[i * 4 + 1] = (p shr 8).toByte(); b[i * 4 + 2] = p.toByte(); b[i * 4 + 3] = (p shr 24).toByte() }
            return Bitmap(org.jetbrains.skia.Bitmap().apply { allocPixels(ImageInfo(w, h, ColorType.RGBA_8888, ColorAlphaType.PREMUL)); installPixels(b) })
        }
    }
}
class Paint(flags: Int = 0) {
    val sk = org.jetbrains.skia.Paint().apply { isAntiAlias = true }
    var color: Int get() = sk.color; set(v) { sk.color = v }
    var alpha: Int get() = sk.alpha; set(v) { sk.alpha = v }
    companion object { const val ANTI_ALIAS_FLAG = 1; const val FILTER_BITMAP_FLAG = 2 }
}
class Rect(val left: Int, val top: Int, val right: Int, val bottom: Int)
class Canvas(b: Bitmap) {
    private val c = org.jetbrains.skia.Canvas(b.sk)
    fun drawCircle(x: Float, y: Float, r: Float, p: Paint) { c.drawCircle(x, y, r, p.sk) }
    fun drawColor(k: Int) { c.clear(k) }
    fun drawBitmap(b: Bitmap, de: Rect?, a: Rect, p: Paint) { c.drawImageRect(Image.makeFromBitmap(b.sk), org.jetbrains.skia.Rect.makeWH(b.width.toFloat(), b.height.toFloat()), org.jetbrains.skia.Rect.makeLTRB(a.left.toFloat(), a.top.toFloat(), a.right.toFloat(), a.bottom.toFloat()), org.jetbrains.skia.SamplingMode.LINEAR, p.sk, true) }
    fun drawBitmap(b: Bitmap, x: Float, y: Float, p: Paint) { c.drawImage(Image.makeFromBitmap(b.sk), x, y, p.sk) }
}

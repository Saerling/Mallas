package com.saerling.mallas

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.content.ClipData
import android.content.ClipboardManager
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.widget.EditText
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import java.net.HttpURLConnection
import java.net.URL
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject
import androidx.webkit.WebViewAssetLoader
import kotlin.concurrent.thread

/**
 * Mallas: la malla interactiva empaquetada dentro del APK. La página se sirve desde los assets con
 * WebViewAssetLoader (dirección https interna), así que funciona sin internet y guarda tu avance en el teléfono.
 */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var pendingInstall: Uri? = null
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSave: String? = null
    private var keyboard = false

    // Importar respaldo o estilo: el selector de archivos del sistema.
    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        fileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null); fileCallback = null
    }
    // Exportar respaldo o estilo: el sistema pregunta dónde guardar.
    private val saveFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = pendingSave; pendingSave = null
        if (uri == null || text == null) return@registerForActivityResult
        val ok = runCatching { contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("sin archivo") }.isSuccess
        toastJs(if (ok) "Archivo guardado" else "No pude guardar el archivo")
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportZoom(false)
            settings.textZoom = 100
            overScrollMode = WebView.OVER_SCROLL_NEVER
            addJavascriptInterface(Bridge(this@MainActivity), "MallasApp")
            webChromeClient = object : WebChromeClient() {
                // Avisos de la página con el nombre de la app, no con la dirección interna.
                override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                    AlertDialog.Builder(this@MainActivity).setTitle("Mallas").setMessage(message)
                        .setPositiveButton("Aceptar") { _, _ -> result.confirm() }.setOnCancelListener { result.cancel() }.show(); return true
                }
                override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                    AlertDialog.Builder(this@MainActivity).setTitle("Mallas").setMessage(message)
                        .setPositiveButton("Aceptar") { _, _ -> result.confirm() }.setNegativeButton("Cancelar") { _, _ -> result.cancel() }
                        .setOnCancelListener { result.cancel() }.show(); return true
                }
                override fun onJsPrompt(view: WebView, url: String, message: String, defaultValue: String?, result: JsPromptResult): Boolean {
                    val input = EditText(this@MainActivity).apply { setText(defaultValue ?: "") }
                    AlertDialog.Builder(this@MainActivity).setTitle("Mallas").setMessage(message).setView(input)
                        .setPositiveButton("Aceptar") { _, _ -> result.confirm(input.text.toString()) }.setNegativeButton("Cancelar") { _, _ -> result.cancel() }
                        .setOnCancelListener { result.cancel() }.show(); return true
                }
                override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                    fileCallback?.onReceiveValue(null); fileCallback = cb
                    return runCatching { pickFile.launch(arrayOf("application/json", "text/plain", "*/*")) }.map { true }
                        .getOrElse { fileCallback = null; false }
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val u = request.url
                    if (u.scheme == "https" && u.host == HOST) return false
                    // Cualquier enlace de afuera se abre en el navegador, nunca dentro de la app.
                    if (u.scheme == "https" || u.scheme == "http") runCatching { startActivity(Intent(Intent.ACTION_VIEW, u)) }
                    // Teléfonos y correos de la pestaña Info: abren el marcador o el correo, sin llamar ni enviar solos.
                    if (u.scheme == "tel") runCatching { startActivity(Intent(Intent.ACTION_DIAL, u)) }
                    if (u.scheme == "mailto") runCatching { startActivity(Intent(Intent.ACTION_SENDTO, u)) }
                    return true
                }
            }
        }
        setContentView(web)
        // En Android 15 la app va de borde a borde: deja espacio para las barras y el teclado.
        ViewCompat.setOnApplyWindowInsetsListener(web) { v, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            // Con el teclado abierto se esconden las pestañas de abajo.
            val kb = i.isVisible(WindowInsetsCompat.Type.ime())
            if (kb != keyboard) { keyboard = kb; web.evaluateJavascript("window.mallasKeyboard && mallasKeyboard($kb)", null) }
            WindowInsetsCompat.CONSUMED
        }
        if (savedInstanceState == null || web.restoreState(savedInstanceState) == null) web.loadUrl("https://$HOST/assets/www/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.mallasBack ? mallasBack() : false") { r ->
                    if (r != "true") { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
                }
            }
        })
        if (Updater.due(this)) checkUpdate(quiet = true)
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); web.saveState(outState) }

    override fun onResume() {
        super.onResume()
        pendingInstall?.let { if (Updater.canInstall(this)) { pendingInstall = null; Updater.install(this, it) } }
    }

    fun setBars(dark: Boolean) = runOnUiThread {
        val c = if (dark) Color.BLACK else Color.parseColor("#F5F5F7")
        @Suppress("DEPRECATION") run { window.statusBarColor = c; window.navigationBarColor = c }
        window.decorView.setBackgroundColor(c)
        WindowCompat.getInsetsController(window, web).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
    }

    fun vibrate(ms: Long) {
        val v = getSystemService(Vibrator::class.java) ?: return
        runCatching { v.vibrate(VibrationEffect.createOneShot(ms.coerceIn(1, 60), VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    fun copy(text: String) = runOnUiThread {
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Mallas", text))
    }

    fun printPage() = runOnUiThread {
        val pm = getSystemService(PrintManager::class.java) ?: return@runOnUiThread
        runCatching { pm.print("Mallas", web.createPrintDocumentAdapter("Mallas"), PrintAttributes.Builder().build()) }
    }

    fun save(name: String, text: String) = runOnUiThread {
        if (text.length > MAX_SAVE) { toastJs("El archivo es demasiado grande"); return@runOnUiThread }
        pendingSave = text
        runCatching { saveFile.launch(name.replace(Regex("[^\\w.\\- ]"), "_").take(80).ifBlank { "mallas.json" }) }
    }

    /** Pide algo a la API de Mallas (SIA, reseñas, comentarios). Solo esa dirección, solo GET o POST. */
    fun http(id: String, method: String, url: String, headersJson: String, body: String) {
        val done = { status: Int, type: String, text: String ->
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                web.evaluateJavascript("window.__mallasHttp && __mallasHttp(${JSONObject.quote(id)},$status,${JSONObject.quote(type)},${JSONObject.quote(text)})", null)
            }
        }
        if (!url.startsWith(API) || (method != "GET" && method != "POST") || body.length > MAX_BODY) { done(0, "", "Dirección no permitida"); return }
        thread {
            runCatching {
                val c = URL(url).openConnection() as HttpURLConnection
                try {
                    c.requestMethod = method; c.connectTimeout = 60_000; c.readTimeout = 70_000; c.instanceFollowRedirects = false
                    runCatching { JSONObject(headersJson) }.getOrNull()?.let { h ->
                        h.keys().forEach { k -> if (k.lowercase() in SAFE_HEADERS) c.setRequestProperty(k, h.optString(k)) }
                    }
                    if (method == "POST") { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
                    val code = c.responseCode
                    val stream = if (code >= 400) c.errorStream else c.inputStream
                    val bytes = stream?.use { readCapped(it) } ?: ByteArray(0)
                    Triple(code, c.contentType ?: "application/json", String(bytes, Charsets.UTF_8))
                } finally { c.disconnect() }
            }.onSuccess { (code, type, text) -> done(code, type, text) }
             .onFailure { done(0, "", "Sin conexión") }
        }
    }

    private fun readCapped(input: java.io.InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf); if (n < 0) break
            if (out.size() + n > MAX_RESPONSE) error("Respuesta demasiado grande")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /** Busca una versión nueva; con quiet no dice nada si estás al día o si no hay conexión. */
    fun checkUpdate(quiet: Boolean) {
        thread {
            val r = runCatching { Updater.latest() }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                r.onFailure { if (!quiet) toastJs("No pude buscar actualizaciones: ${it.message ?: "sin conexión"}") }
                r.onSuccess { rel ->
                    if (rel == null) { if (!quiet) toastJs("Ya tienes la última versión (${BuildConfig.VERSION_NAME})") ; return@onSuccess }
                    val mb = if (rel.size > 0) " · %.1f MB".format(rel.size / 1_048_576.0) else ""
                    AlertDialog.Builder(this)
                        .setTitle("Mallas ${rel.name} está lista")
                        .setMessage((rel.notes.ifBlank { "Hay una versión nueva." }) + mb)
                        .setPositiveButton("Descargar") { _, _ -> startDownload(rel) }
                        .setNegativeButton("Ahora no", null)
                        .show()
                }
            }
        }
    }

    private fun startDownload(rel: Release) {
        val ok = Updater.download(this, rel) { uri ->
            runOnUiThread {
                if (uri == null) { toastJs("La descarga falló"); return@runOnUiThread }
                if (Updater.canInstall(this)) Updater.install(this, uri)
                else { pendingInstall = uri; toastJs("Permite instalar apps de Mallas y vuelve"); Updater.askInstallPermission(this) }
            }
        }
        toastJs(if (ok) "Descargando Mallas ${rel.name}…" else "Ya hay una descarga en curso")
    }

    private fun toastJs(msg: String) {
        web.evaluateJavascript("window.mallasToast && mallasToast(" + JSONObject.quote(msg) + ")", null)
    }

    companion object {
        const val HOST = "appassets.androidplatform.net"
        const val API = "https://proxy-sia.onrender.com/"
        val SAFE_HEADERS = setOf("content-type", "accept")
        const val MAX_BODY = 64 * 1024
        const val MAX_RESPONSE = 4 * 1024 * 1024
        const val MAX_SAVE = 2 * 1024 * 1024
    }
}

/** Lo que la página puede pedirle al teléfono. Red solo hacia la API de Mallas; archivos solo los que tú eliges. */
class Bridge(private val a: MainActivity) {
    @JavascriptInterface fun version(): String = BuildConfig.VERSION_NAME
    @JavascriptInterface fun checkUpdate() = a.runOnUiThread { a.checkUpdate(quiet = false) }
    @JavascriptInterface fun vibrate(ms: Int) = a.vibrate(ms.toLong())
    @JavascriptInterface fun setDark(dark: Boolean) = a.setBars(dark)
    @JavascriptInterface fun copy(text: String) = a.copy(text.take(200_000))
    @JavascriptInterface fun print() = a.printPage()
    @JavascriptInterface fun saveFile(name: String, mime: String, text: String) = a.save(name, text)
    @JavascriptInterface fun http(id: String, method: String, url: String, headers: String, body: String) = a.http(id, method, url, headers, body)
}

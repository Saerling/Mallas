package com.saerling.mallas

import android.annotation.SuppressLint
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
import android.widget.FrameLayout
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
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
    private lateinit var web: Motor
    private var pendingInstall: Uri? = null
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSave: String? = null
    private var keyboard = false
    private lateinit var root: FrameLayout
    private var insets = intArrayOf(0, 0, 0, 0)
    private var pendingQuietCheck = false
    private var available: Release? = null
    private var dark = true
    private var downloading = false
    private var tick: Runnable? = null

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

    /** Pide la frecuencia de pantalla más alta que tenga el celular (90 o 120 Hz) para que todo se mueva más suave. */
    private fun pedirMaximaFrecuencia() {
        runCatching {
            @Suppress("DEPRECATION")
            val d = (if (android.os.Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay) ?: return
            val actual = d.mode
            val mejor = d.supportedModes
                .filter { it.physicalWidth == actual.physicalWidth && it.physicalHeight == actual.physicalHeight }
                .maxByOrNull { it.refreshRate } ?: return
            window.attributes = window.attributes.apply { preferredDisplayModeId = mejor.modeId }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Barras del sistema totalmente transparentes: sin franja detrás de la barra de gestos ni de la de estado.
        @Suppress("DEPRECATION") run { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT }
        if (android.os.Build.VERSION.SDK_INT >= 29) { window.isNavigationBarContrastEnforced = false; window.isStatusBarContrastEnforced = false }
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = Motor(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportZoom(false)
            settings.textZoom = 100
            overScrollMode = WebView.OVER_SCROLL_NEVER
            // Fluidez: el navegador interno pinta por adelantado lo que está fuera de la pantalla.
            settings.offscreenPreRaster = true
            addJavascriptInterface(Bridge(this@MainActivity), "MallasApp")
            webChromeClient = object : WebChromeClient() {
                // Avisos de la página (alert, confirm, prompt) como hojas de la app, no como el diálogo del sistema.
                // alert lo cambia app.js por una hoja web (no bloquea); confirm y prompt usan una hoja nativa con el mismo estilo.
                override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                    Hoja.mostrar(this@MainActivity, dark, message, false, "") { _, _ -> result.confirm() }; return true
                }
                override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                    Hoja.mostrar(this@MainActivity, dark, message, false, "") { ok, _ -> if (ok) result.confirm() else result.cancel() }; return true
                }
                override fun onJsPrompt(view: WebView, url: String, message: String, defaultValue: String?, result: JsPromptResult): Boolean {
                    Hoja.mostrar(this@MainActivity, dark, message, true, defaultValue ?: "") { ok, v -> if (ok) result.confirm(v ?: "") else result.cancel() }; return true
                }
                override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                    fileCallback?.onReceiveValue(null); fileCallback = cb
                    return runCatching { pickFile.launch(arrayOf("application/json", "text/plain", "*/*")) }.map { true }
                        .getOrElse { fileCallback = null; false }
                }
            }
            webViewClient = object : WebViewClient() {
                // Al recargar (cambio de carrera, respaldo), la página nueva vuelve a empezar: el modo nativo se activa de nuevo.
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    modoNativo = null; Est.capa = false; Est.menu = null; Est.foco = null; Est.picker = null; Est.horDet = null
                }
                override fun onPageFinished(view: WebView, url: String) {
                    pushInsets()
                    if (pendingQuietCheck) { pendingQuietCheck = false; checkUpdate(quiet = true) }
                }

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
        // De borde a borde: la página pinta debajo de la barra de estado y la de gestos, y recibe sus medidas
        // (--sat, --sab…) para dejarles espacio con su propio fondo. El teclado sí encoge la vista.
        // Tres capas: la Malla nativa abajo, la página en medio (pestañas que aún son web y sus ventanas)
        // y arriba la barra, la lupa, las hojas y Ajustes nativos.
        val acciones = object : Acciones {
            override fun js(code: String) = web.evaluateJavascript(code, null)
            override fun ir(tab: String) { Est.foco = null; Est.tab = tab; syncCapas(); web.evaluateJavascript("window.mallasNativo && mallasNativo.ir(${JSONObject.quote(tab)})", null) }
            override fun vibrar(ms: Long) = vibrate(ms)
            override fun buscarActualizacion() = checkUpdate(quiet = false)
        }
        pantalla = ComposeView(this).apply { visibility = View.INVISIBLE; setContent { Pantalla(acciones) } }
        val capa = ComposeView(this).apply { setContent { Capa(acciones) } }
        root = FrameLayout(this).apply {
            addView(pantalla, FrameLayout.LayoutParams(-1, -1))
            addView(web, FrameLayout.LayoutParams(-1, -1))
            addView(capa, FrameLayout.LayoutParams(-1, -1))
        }
        Est.version = BuildConfig.VERSION_NAME
        Est.reiniciar()
        setContentView(root)
        pedirMaximaFrecuencia()
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, i ->
            val bars = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = i.getInsets(WindowInsetsCompat.Type.ime())
            val kb = i.isVisible(WindowInsetsCompat.Type.ime())
            v.setPadding(0, 0, 0, if (kb) ime.bottom else 0)
            val d = resources.displayMetrics.density
            insets = intArrayOf((bars.top / d).toInt(), (if (kb) 0 else (bars.bottom / d).toInt()), (bars.left / d).toInt(), (bars.right / d).toInt())
            Est.top = insets[0].dp; Est.bottom = insets[1].dp; Est.kb = kb
            pushInsets()
            if (kb != keyboard) { keyboard = kb; web.evaluateJavascript("window.mallasKeyboard && mallasKeyboard($kb)", null) }
            WindowInsetsCompat.CONSUMED
        }
        if (savedInstanceState == null || web.restoreState(savedInstanceState) == null) web.loadUrl("https://$HOST/assets/www/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (Est.drawer) { Est.drawer = false; return }
                if (Est.menu != null) { Est.menu = null; web.evaluateJavascript("window.mallasNativo && mallasNativo.cerrarMenu()", null); return }
                if (Est.foco != null) { Est.foco = null; return }
                if (Est.picker != null) { Est.picker = null; return }
                if (Est.horDet != null) { Est.horDet = null; return }
                web.evaluateJavascript("window.mallasBack ? mallasBack() : false") { r ->
                    if (r != "true") { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
                }
            }
        })
        if (Updater.due(this)) pendingQuietCheck = true
    }

    fun insetsCsv(): String = insets.joinToString(",")

    private fun pushInsets() {
        val (t, b, l, r) = insets.toList()
        web.evaluateJavascript("window.mallasInsets && mallasInsets($t,$b,$l,$r)", null)
    }

    /** Estado del actualizador para la hoja de la app. */
    private fun upd(state: String, extra: JSONObject = JSONObject()) {
        extra.put("state", state).put("current", BuildConfig.VERSION_NAME)
        Est.upd = when (state) { "buscando" -> "Buscando…"; "disponible" -> "Nueva"; "descargando" -> extra.optInt("pct", -1).let { if (it >= 0) "$it %" else "Descargando" }; else -> "" }
        web.evaluateJavascript("window.mallasUpdate && mallasUpdate($extra)", null)
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); web.saveState(outState) }

    override fun onResume() {
        super.onResume()
        pendingInstall?.let { if (Updater.canInstall(this)) { pendingInstall = null; upd("instalando"); Updater.install(this, it) } }
    }

    fun setBars(dark: Boolean) = runOnUiThread {
        this.dark = dark
        Est.dark = dark
        val c = if (dark) Color.BLACK else Color.parseColor("#F5F5F7")
        @Suppress("DEPRECATION") run { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT }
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
        if (!quiet) upd("buscando")
        thread {
            val r = runCatching { Updater.latest() }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                r.onFailure { if (!quiet) upd("error", JSONObject().put("msg", it.message ?: "Sin conexión")) }
                r.onSuccess { rel ->
                    if (rel == null) { if (!quiet) upd("al-dia"); return@onSuccess }
                    available = rel
                    upd("disponible", JSONObject().put("name", rel.name).put("notes", rel.notes).put("mb", if (rel.size > 0) rel.size / 1_048_576.0 else 0.0))
                }
            }
        }
    }

    fun downloadUpdate() = runOnUiThread {
        val rel = available ?: return@runOnUiThread
        if (!downloading) {
            val ok = Updater.download(this, rel) { uri ->
                runOnUiThread {
                    downloading = false
                    if (uri == null) { upd("fallo"); return@runOnUiThread }
                    if (Updater.canInstall(this)) { upd("instalando"); Updater.install(this, uri) }
                    else { pendingInstall = uri; upd("permiso"); Updater.askInstallPermission(this) }
                }
            }
            if (!ok) return@runOnUiThread
            downloading = true
        }
        upd("descargando", JSONObject().put("name", rel.name).put("pct", Updater.progress(this)))
        // Un solo reloj de avance: sigue mientras la descarga esté activa, aunque el tamaño aún no se sepa.
        tick?.let { web.removeCallbacks(it) }
        tick = object : Runnable {
            override fun run() {
                if (!downloading) return
                upd("descargando", JSONObject().put("name", rel.name).put("pct", Updater.progress(this@MainActivity)))
                web.postDelayed(this, 500)
            }
        }.also { web.postDelayed(it, 500) }
    }

    private lateinit var pantalla: ComposeView
    private var modoNativo: Boolean? = null

    /** Decide qué se ve: la Malla nativa (con la página transparente encima solo para sus ventanas) o la página. */
    fun syncCapas() {
        val m = Est.malla
        val nativo = Est.tab in NATIVAS && m != null && !m.landing && !(Est.tab == "malla" && m.plan)
        if (nativo != modoNativo) {
            val antes = modoNativo
            modoNativo = nativo
            web.evaluateJavascript("window.mallasNativo && mallasNativo.modo($nativo)", null)
            web.animate().cancel(); web.alpha = 1f
            if (nativo) { pantalla.animate().cancel(); pantalla.alpha = 1f; pantalla.visibility = View.VISIBLE }
            else if (antes == true) {
                // Fundido cruzado: la página aparece encima y la Malla nativa se va cuando ya no se ve.
                web.alpha = 0f
                web.animate().alpha(1f).setDuration(180).withEndAction { if (modoNativo == false) pantalla.visibility = View.INVISIBLE }.start()
            } else pantalla.visibility = View.INVISIBLE
        }
        if (!nativo || Est.tab != "calc") Est.picker = null
        if (!nativo || Est.tab != "horario") Est.horDet = null
        if (!nativo || Est.tab != "malla") {
            Est.foco = null
            if (Est.menu != null) { Est.menu = null; web.evaluateJavascript("window.mallasNativo && mallasNativo.cerrarMenu()", null) }
        }
        // La página siempre queda visible (si no, Android la pausa y todo responde tarde); en la Malla nativa
        // es transparente y deja pasar los toques, salvo cuando tiene una ventana abierta.
        web.visibility = View.VISIBLE
        web.pasar = nativo && !Est.capa
    }

    fun recibirEstado(json: String) {
        val m = parseMalla(json) ?: return
        Est.malla = m; Est.dark = m.dark; Est.tab = m.tab
        if (Est.foco != null && !m.mats.containsKey(Est.foco)) Est.foco = null
        syncCapas()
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
    // Interfaz nativa: la página le cuenta a la app qué dibujar y qué pasó.
    @JavascriptInterface fun estado(json: String) = a.runOnUiThread { a.recibirEstado(json) }
    @JavascriptInterface fun capa(abierta: Boolean) = a.runOnUiThread { Est.capa = abierta; a.syncCapas() }
    @JavascriptInterface fun tab(t: String) = a.runOnUiThread { Est.tab = t; a.syncCapas() }
    @JavascriptInterface fun menu(json: String) = a.runOnUiThread { Est.menu = parseMenu(json) }
    @JavascriptInterface fun foco(id: String) = a.runOnUiThread { Est.foco = id }
    @JavascriptInterface fun ajustes() = a.runOnUiThread { Est.drawer = true }
    @JavascriptInterface fun aviso(json: String) = a.runOnUiThread {
        runCatching { JSONObject(json) }.getOrNull()?.let { Est.aviso = it.optString("t") to it.optString("s"); Est.avisoN++ }
    }
    @JavascriptInterface fun version(): String = BuildConfig.VERSION_NAME
    @JavascriptInterface fun checkUpdate() = a.runOnUiThread { a.checkUpdate(quiet = false) }
    @JavascriptInterface fun downloadUpdate() = a.downloadUpdate()
    @JavascriptInterface fun insets(): String = a.insetsCsv()
    @JavascriptInterface fun vibrate(ms: Int) = a.vibrate(ms.toLong())
    @JavascriptInterface fun setDark(dark: Boolean) = a.setBars(dark)
    @JavascriptInterface fun copy(text: String) = a.copy(text.take(200_000))
    @JavascriptInterface fun print() = a.printPage()
    @JavascriptInterface fun saveFile(name: String, mime: String, text: String) = a.save(name, text)
    @JavascriptInterface fun http(id: String, method: String, url: String, headers: String, body: String) = a.http(id, method, url, headers, body)
}

/** La página como motor: cuando está la Malla nativa, los toques pasan a través de ella. */
class Motor(ctx: android.content.Context) : WebView(ctx) {
    var pasar = false
    private var pasarGesto = false
    // Se decide al empezar cada gesto: la página nunca recibe un toque a medias
    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) pasarGesto = pasar
        return if (pasarGesto) false else super.dispatchTouchEvent(e)
    }
    override fun dispatchHoverEvent(e: android.view.MotionEvent): Boolean = if (pasar) false else super.dispatchHoverEvent(e)
    override fun dispatchGenericMotionEvent(e: android.view.MotionEvent): Boolean = if (pasar) false else super.dispatchGenericMotionEvent(e)
}

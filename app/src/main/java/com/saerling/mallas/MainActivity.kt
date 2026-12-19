package com.saerling.mallas

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val u = request.url
                    if (u.scheme == "https" && u.host == HOST) return false
                    // Cualquier enlace de afuera se abre en el navegador, nunca dentro de la app.
                    if (u.scheme == "https" || u.scheme == "http") runCatching { startActivity(Intent(Intent.ACTION_VIEW, u)) }
                    return true
                }
            }
        }
        setContentView(web)
        // En Android 15 la app va de borde a borde: deja espacio para las barras y el teclado.
        ViewCompat.setOnApplyWindowInsetsListener(web) { v, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom); WindowInsetsCompat.CONSUMED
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

    companion object { const val HOST = "appassets.androidplatform.net" }
}

/** Lo que la página puede pedirle al teléfono. Solo esto: nada de archivos, contactos ni red. */
class Bridge(private val a: MainActivity) {
    @JavascriptInterface fun version(): String = BuildConfig.VERSION_NAME
    @JavascriptInterface fun checkUpdate() = a.runOnUiThread { a.checkUpdate(quiet = false) }
    @JavascriptInterface fun vibrate(ms: Int) = a.vibrate(ms.toLong())
    @JavascriptInterface fun setDark(dark: Boolean) = a.setBars(dark)
}

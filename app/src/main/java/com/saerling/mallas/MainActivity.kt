package com.saerling.mallas

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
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
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import androidx.webkit.WebViewAssetLoader
import kotlin.concurrent.thread

/**
 * Mallas: la malla interactiva empaquetada dentro del APK. La página se sirve desde los assets con
 * WebViewAssetLoader (dirección https interna), así que funciona sin internet y guarda tu avance en el teléfono.
 */
class MainActivity : ComponentActivity() {
    // De dónde nace lo que se abre: el último toque (los paneles crecen desde ahí y vuelven ahí)
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) { Dedo.p = androidx.compose.ui.geometry.Offset(ev.x, ev.y); Dedo.t = SystemClock.uptimeMillis() }
        return super.dispatchTouchEvent(ev)
    }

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

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        // Arranca ya con el fondo del último tema usado: sin destello blanco al abrir.
        val prefs = getSharedPreferences("mallas", MODE_PRIVATE)
        val oscuroGuardado = prefs.getBoolean("oscuro", true)   // la página empieza en oscuro
        setTheme(if (oscuroGuardado) R.style.Theme_Mallas_Oscuro else R.style.Theme_Mallas_Claro)
        dark = oscuroGuardado; Est.dark = oscuroGuardado
        Est.nordOk = prefs.getBoolean("nord_ok", false); Est.nord = Est.nordOk && prefs.getBoolean("nord", false)
        Est.colorUltimo = prefs.getString("color", "") ?: ""
        Est.pista = !prefs.getBoolean("pista_vista", false)
        Est.presionModo = if (prefs.getString("presion_modo", "B") == "A") "A" else "B"
        Est.reducido = runCatching { android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
        if (BuildConfig.MUESTRA) Muestrario.leer(intent, prefs)
        // La portada muestra enseguida el último avance que se supo; girar no la repite, porque la app no se rearma
        Ultimo.pct = prefs.getString("ult_pct", "") ?: ""; Ultimo.creditos = prefs.getString("ult_cr", "") ?: ""
        Portada.visible = true; Portada.p.floatValue = if (Portada.visible) 0f else 1f; Portada.pedir = false
        // Cuántas veces se abrió y desde cuándo: la ventana con recompensa sale sola solo después de unos días de uso
        if (savedInstanceState == null) prefs.edit().putInt("aperturas", prefs.getInt("aperturas", 0) + 1)
            .apply { if (!prefs.contains("primera")) putLong("primera", System.currentTimeMillis()) }.apply()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Barras del sistema totalmente transparentes: sin franja detrás de la barra de gestos ni de la de estado.
        @Suppress("DEPRECATION") run { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT }
        if (android.os.Build.VERSION.SDK_INT >= 29) { window.isNavigationBarContrastEnforced = false; window.isStatusBarContrastEnforced = false }
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .addPathHandler("/res/", WebViewAssetLoader.ResourcesPathHandler(this)).build()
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
                    Hoja.mostrar(this@MainActivity, Est.oscura, message, false, "") { _, _ -> result.confirm() }; return true
                }
                override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                    Hoja.mostrar(this@MainActivity, Est.oscura, message, false, "") { ok, _ -> if (ok) result.confirm() else result.cancel() }; return true
                }
                override fun onJsPrompt(view: WebView, url: String, message: String, defaultValue: String?, result: JsPromptResult): Boolean {
                    Hoja.mostrar(this@MainActivity, Est.oscura, message, true, defaultValue ?: "") { ok, v -> if (ok) result.confirm(v ?: "") else result.cancel() }; return true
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
                    // Se mira antes de reiniciar: si se veía la parte nativa, la página nueva no debe asomar encima
                    val eraNativo = modoNativo == true
                    modoNativo = null; Est.capa = false; Est.menu = null; Est.foco = null; Est.focoA = null; Est.picker = null; Est.horDet = null
                    sinCache = true
                    if (Est.malla == null || !Est.listo) {
                        // Primera carga: la entrada animada tapa mientras la página despierta
                        Est.listo = false; Est.cargas++
                        retirarEntrada(view, 6000)
                    } else {
                        // Cambio de carrera, doble titulación o respaldo: la página se recarga por dentro, pero la app no se
                        // reinicia. Se queda la pantalla que ves (un poco apagada) y la nueva entra encima con un fundido.
                        Est.recargando = true; recargaTab = Est.tab
                        if (eraNativo) {
                            web.animate().cancel(); web.alpha = 0f
                            if (Elegir.elegida == null) { pantalla.animate().cancel(); pantalla.animate().alpha(0.45f).setDuration(160).start() }   // con la hoja, la malla vieja ya salió
                        }
                        val n = ++recargas
                        view.postDelayed({ if (recargas == n && Est.recargando) { terminarRecarga(); syncCapas() } }, 6000)
                    }
                }
                override fun onPageFinished(view: WebView, url: String) {
                    pushInsets()
                    if (BuildConfig.MUESTRA) Muestrario.alCargar(this@MainActivity, view)
                    if (cssPagina.isNotEmpty()) pintarPagina(cssPagina)
                    // En la portada (primera vez) no llega estado de la malla: la entrada se retira igual al terminar de cargar
                    retirarEntrada(view, 1500)
                    // Después de la entrada, para que el aviso no quede tapado
                    if (pendingQuietCheck) { pendingQuietCheck = false; view.postDelayed({ checkUpdate(quiet = true) }, 2500) }
                }

                // Si el motor de la página se cae (poca memoria), la app se rearma en vez de cerrarse
                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                    if (webMuerto) return true
                    webMuerto = true
                    runCatching { (view.parent as? android.view.ViewGroup)?.removeView(view); view.destroy() }
                    if (!isFinishing && !isDestroyed) recreate()
                    return true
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
                    // Mapas, WhatsApp y otras apps: las abre el sistema (nunca código ni archivos internos)
                    val sch = u.scheme?.lowercase()
                    if (sch != null && sch !in setOf("https", "http", "tel", "mailto", "javascript", "file", "content", "data", "blob", "about"))
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)) }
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
            override fun ir(tab: String) { Est.foco = null; Est.focoA = null; Est.tab = tab; tabPedida = tab; tabHasta = SystemClock.uptimeMillis() + 700; syncCapas(); web.evaluateJavascript("window.mallasNativo && mallasNativo.ir(${JSONObject.quote(tab)})", null) }
            override fun vibrar(ms: Long) = vibrate(ms)
            override fun buscarActualizacion() = checkUpdate(quiet = false)
            override fun verAnuncio() {
                if (Est.anuncioEstado == "cargando" || Est.anuncioEstado == "mostrando") return
                Est.anuncioEstado = "cargando"
                val yo = ++anuncioN
                var ganado = false; var terminado = false
                val fin = { ok: Boolean ->
                    if (!terminado) {
                        terminado = true
                        // Un pedido viejo (cerraste la ventana mientras cargaba) no toca la ventana de ahora
                        if (yo != anuncioN) { if (ganado) { Est.nordOk = true; nord(true) } }
                        else if (ganado) { Est.anuncio = false; Est.anuncioEstado = ""; Est.nordOk = true; nord(true); Est.aviso = "Tema Nord puesto" to "Puedes quitarlo o volver a ponerlo en Ajustes."; Est.avisoN++ }
                        else if (ok) { Est.anuncio = false; Est.anuncioEstado = "" }   // cerraste el video antes de tiempo
                        else Est.anuncioEstado = "error"
                    }
                }
                // Si el video no llega en un rato, se avisa en vez de quedarse cargando
                pantalla.postDelayed({ if (Est.anuncioEstado == "cargando" && !terminado) fin(false) }, 12000)
                runCatching { Anuncio.ver(this@MainActivity, { !terminado && Est.anuncio && yo == anuncioN }, { Est.anuncioEstado = "mostrando" }, { ganado = true }, { ok -> runOnUiThread { fin(ok) } }) }.onFailure { fin(false) }
            }
            override fun anuncioNo() { anuncioN++; Est.anuncio = false; Est.anuncioEstado = "" }
            override fun nord(on: Boolean) {
                Est.nord = on && Est.nordOk
                getSharedPreferences("mallas", MODE_PRIVATE).edit().putBoolean("nord", Est.nord).apply { if (on) putBoolean("nord_ok", true) }.apply()
                window.decorView.setBackgroundColor(fondo())
            }
            override fun importarRespaldo() { runCatching { elegirRespaldo.launch(arrayOf("application/json", "text/plain", "*/*")) } }
            override fun modo(m: String) {
                getSharedPreferences("mallas", MODE_PRIVATE).edit().putString("modo", m).apply()
                web.evaluateJavascript("window.mallasNativo && mallasNativo.aparModo(${JSONObject.quote(m)}, ${sistemaOscuro()})", null)
            }
            override fun color(c: String) {
                if (c == "Nord") {
                    // Nord se gana con el video: si aún no lo tienes, se abre la ventana que lo explica
                    if (!Est.nordOk) { Est.drawer = false; Est.anuncioEstado = ""; Est.anuncio = true; return }
                    nord(true); web.evaluateJavascript("window.mallasNativo && mallasNativo.aparColor('Blanco y negro')", null)
                } else {
                    nord(false); web.evaluateJavascript("window.mallasNativo && mallasNativo.aparColor(${JSONObject.quote(c)})", null)
                }
            }
            override fun barrasSistema(portada: Boolean) {
                val claro = if (Fondo.activo) !Est.oscura else !this@MainActivity.dark && !portada
                WindowCompat.getInsetsController(window, root).apply { isAppearanceLightStatusBars = claro; isAppearanceLightNavigationBars = claro }
                if (!portada) { window.decorView.setBackgroundColor(fondo()); quizasOfrecer() }   // recién al dejar la portada
            }
            override fun pistaVista() { getSharedPreferences("mallas", MODE_PRIVATE).edit().putBoolean("pista_vista", true).apply() }
            override fun elegirCarrera(k: String, segunda: String?) {
                // Tras cargar la carrera viene el recorrido (aunque la app se cierre en medio, sale la próxima vez)
                getSharedPreferences("mallas", MODE_PRIVATE).edit().putBoolean("recorrido_pendiente", true).apply()
                web.evaluateJavascript("window.mallasNativo && mallasNativo.carrera && mallasNativo.carrera(${JSONObject.quote(k)}, ${if (segunda == null) "null" else JSONObject.quote(segunda)})", null)
            }
            override fun presion(m: String) {
                val v = if (m == "A") "A" else "B"
                presionHasta = SystemClock.uptimeMillis() + 2000   // un estado viejo que ya venía en camino no la devuelve
                Est.presionModo = v; Est.foco = null; Est.focoA = null
                getSharedPreferences("mallas", MODE_PRIVATE).edit().putString("presion_modo", v).apply()
                // También en la página (clave mallas_*): así viaja con el respaldo
                web.evaluateJavascript("window.mallasNativo && mallasNativo.pref && mallasNativo.pref('mallas_presion', ${JSONObject.quote(v)})", null)
            }
            override fun recorridoListo() {
                getSharedPreferences("mallas", MODE_PRIVATE).edit().putBoolean("recorrido_pendiente", false).putBoolean("recorrido_ok", true).apply()
            }
        }
        acc = acciones
        pantalla = ComposeView(this).apply { visibility = View.INVISIBLE; setContent { SinEstiron { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.cambioDeMalla()) { Pantalla(acciones) } } } }
        val capa = ComposeView(this).apply { setContent { SinEstiron { Capa(acciones) } } }
        root = FrameLayout(this).apply {
            if (Fondo.activo) addView(ComposeView(this@MainActivity).apply { setContent {
                FondoVista(); PintaPagina { css -> pintarPagina(css) }
                // Al planificar la malla es la página: espera debajo de la portada y sube con ella, igual que la nativa
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    androidx.compose.runtime.snapshotFlow { if (Portada.visible) 1f - Portada.p.floatValue else 0f }
                        .collect { web.translationY = it * (if (web.height > 0) web.height else resources.displayMetrics.heightPixels) }
                }
            } }, FrameLayout.LayoutParams(-1, -1))
            addView(pantalla, FrameLayout.LayoutParams(-1, -1))
            addView(web, FrameLayout.LayoutParams(-1, -1))
            addView(capa, FrameLayout.LayoutParams(-1, -1))
        }
        Est.version = BuildConfig.VERSION_NAME
        Est.reiniciar()
        setContentView(root)
        Tacto.iniciar(root)
        window.decorView.setBackgroundColor(if (Portada.visible) Color.parseColor("#04140E") else fondo())
        acciones.barrasSistema(Portada.visible)
        // Si la página tardara demasiado, la entrada se retira igual
        retirarEntrada(root, 6000)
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
                // Mientras cambia de malla, atrás no cierra la app
                if (Est.recargando || Elegir.elegida != null) return
                if (Est.drawer) { Est.drawer = false; return }
                if (Est.respaldo) { Est.respaldo = false; return }
                if (Est.anuncio) { if (Est.anuncioEstado != "mostrando") acciones.anuncioNo(); return }
                if (Est.menu != null) { Est.menu = null; web.evaluateJavascript("window.mallasNativo && mallasNativo.cerrarMenu()", null); return }
                if (Est.foco != null) { Est.foco = null; return }
                if (Est.focoA != null) { Est.focoA = null; return }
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
        if (sinWeb) return
        val (t, b, l, r) = insets.toList()
        web.evaluateJavascript("window.mallasInsets && mallasInsets($t,$b,$l,$r)", null)
    }

    /** Estado del actualizador para la hoja de la app. */
    private fun upd(state: String, extra: JSONObject = JSONObject()) {
        if (sinWeb) return
        extra.put("state", state).put("current", BuildConfig.VERSION_NAME)
        if (state == "disponible" && !extra.optBoolean("quiet")) Est.drawer = false
        Est.upd = when (state) { "buscando" -> "Buscando…"; "disponible" -> "Nueva"; "descargando" -> extra.optInt("pct", -1).let { if (it >= 0) "$it %" else "Descargando" }; else -> "" }
        web.evaluateJavascript("window.mallasUpdate && mallasUpdate($extra)", null)
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); if (!webMuerto) runCatching { web.saveState(outState) } }

    override fun onDestroy() {
        if (iniciado) { iniciado = false; iniciadas-- }
        if (::web.isInitialized && !webMuerto) runCatching {
            tick?.let { web.removeCallbacks(it) }
            web.removeJavascriptInterface("MallasApp"); web.stopLoading()
            (web.parent as? android.view.ViewGroup)?.removeView(web); web.destroy()
        }
        webMuerto = true
        super.onDestroy()
    }

    /** La página ya no existe (la actividad se cerró o el motor se cayó): no se le habla más. */
    private val sinWeb get() = webMuerto || isDestroyed || !::web.isInitialized
    private var webMuerto = false

    // En segundo plano la página descansa (relojes y animaciones), y al volver sigue donde estaba.
    // pauseTimers vale para TODAS las páginas del proceso: si una actividad vieja se detiene después de que la nueva
    // arrancó (cerrar con atrás y volver a abrir rápido, o rearmarse), no debe congelar la página nueva.
    override fun onStop() {
        super.onStop()
        if (iniciado) { iniciado = false; iniciadas-- }
        if (!sinWeb) runCatching { web.onPause(); if (iniciadas <= 0) web.pauseTimers() }
    }
    override fun onStart() {
        super.onStart()
        if (!iniciado) { iniciado = true; iniciadas++ }
        if (!sinWeb) runCatching { web.resumeTimers(); web.onResume() }
    }
    private var iniciado = false

    override fun onResume() {
        super.onResume()
        // Volviste sin instalar (cancelaste el instalador): la versión nueva sigue disponible en Ajustes
        if (instalandoDesde > 0 && SystemClock.uptimeMillis() - instalandoDesde > 1500 && pendingInstall == null) {
            instalandoDesde = 0
            available?.let { rel -> upd("disponible", JSONObject().put("quiet", true).put("name", rel.name).put("notes", rel.notes).put("mb", if (rel.size > 0) rel.size / 1_048_576.0 else 0.0)) }
        }
        pendingInstall?.let { if (Updater.canInstall(this)) { pendingInstall = null; instalar(it) } }
    }
    private var instalandoDesde = 0L
    private fun instalar(uri: Uri) { upd("instalando"); instalandoDesde = SystemClock.uptimeMillis(); Updater.install(this, uri) }

    fun setBars(dark: Boolean) = runOnUiThread {
        this.dark = dark
        Est.dark = dark
        getSharedPreferences("mallas", MODE_PRIVATE).edit().putBoolean("oscuro", dark).apply()
        @Suppress("DEPRECATION") run { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT }
        window.decorView.setBackgroundColor(fondo())
        (if (Fondo.activo) !Est.oscura else !dark && !Portada.visible).let { claro -> WindowCompat.getInsetsController(window, web).apply { isAppearanceLightStatusBars = claro; isAppearanceLightNavigationBars = claro } }
    }

    fun sistemaOscuro(): Boolean = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

    /** Modo automático: si el teléfono cambia a oscuro o claro, la app lo sigue. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!sinWeb && getSharedPreferences("mallas", MODE_PRIVATE).getString("modo", "") == "auto")
            web.evaluateJavascript("window.mallasNativo && mallasNativo.aparModo('auto', ${sistemaOscuro()})", null)
    }
    private var autoUltimo = 0L

    private var cssPagina = ""
    /** Los colores del fondo continuo para las ventanas de la página. */
    fun pintarPagina(css: String) {
        cssPagina = css; if (sinWeb) return
        web.evaluateJavascript("(function(){var s=document.getElementById('app-fondo');if(!s){s=document.createElement('style');s.id='app-fondo';document.head.appendChild(s);}s.textContent=" + JSONObject.quote(css) + ";document.documentElement.setAttribute('data-fondo','1');})()", null)
    }

    /** Color de fondo de la ventana según el tema (también con Nord): sin destellos al cambiar. */
    fun fondo(): Int = when {
        Fondo.activo -> Fondo.luces.a.toArgb()
        Est.nord && dark -> Color.parseColor("#2E3440")
        Est.nord -> Color.parseColor("#ECEFF4")
        dark -> Color.BLACK
        else -> Color.parseColor("#F4F2EC")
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
                if (isFinishing || sinWeb) return@runOnUiThread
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
                    Updater.revisado(this)
                    if (rel == null) { if (!quiet) upd("al-dia"); return@onSuccess }
                    available = rel
                    upd("disponible", JSONObject().put("quiet", quiet).put("name", rel.name).put("notes", rel.notes).put("mb", if (rel.size > 0) rel.size / 1_048_576.0 else 0.0))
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
                    if (Updater.canInstall(this)) instalar(uri)
                    else { pendingInstall = uri; upd("permiso"); Updater.askInstallPermission(this) }
                }
            }
            if (!ok) { if (!downloading) upd("fallo"); return@runOnUiThread }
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
    private var sinCache = true

    /** La ventana con recompensa sale sola una única vez: desde la 3.ª apertura y tras 2 días de uso, sin nada abierto encima. */
    private fun quizasOfrecer() {
        val p = getSharedPreferences("mallas", MODE_PRIVATE)
        if (Est.nordOk || p.getBoolean("anuncio_ofrecido", false) || p.getInt("aperturas", 0) < 3) return
        if (System.currentTimeMillis() - p.getLong("primera", System.currentTimeMillis()) < 2L * 24 * 3600 * 1000) return
        pantalla.postDelayed({
            val m = Est.malla
            if (m == null || Portada.visible || m.landing || Est.bienvenida || Est.recorrido >= 0 || Est.focoA != null || Est.capa || Est.drawer || Est.foco != null || Est.menu != null || Est.respaldo || Est.picker != null || Est.horDet != null || Est.kb) return@postDelayed
            p.edit().putBoolean("anuncio_ofrecido", true).apply()
            Est.anuncioEstado = ""; Est.anuncio = true
        }, 2500)
    }
    private var recargas = 0
    private var anuncioN = 0
    private var recargaTab: String? = null

    /** Termina el cambio de malla: la pantalla nueva vuelve a su brillo (y la página, si hace falta, a verse). */
    private fun terminarRecarga() {
        Est.recargando = false
        Est.quietoHasta = SystemClock.uptimeMillis() + 700   // el estado nuevo llega de golpe: las tarjetas no se pintan una a una
        pantalla.animate().cancel(); pantalla.animate().alpha(1f).setDuration(240).start()
        if (modoNativo == false) web.alpha = 1f
    }
    private var tabPedida = ""
    private var tabHasta = 0L
    /** La página cambió de pestaña: no pisa la que acabas de tocar en la barra. */
    fun tabDesdePagina(t: String) {
        if (sinWeb) return
        if (SystemClock.uptimeMillis() > tabHasta || t == tabPedida) Est.tab = t
        syncCapas()
    }
    lateinit var acc: Acciones
    // Importar un respaldo: el selector lo abre la app (la página no puede abrirlo sola) y le pasa el archivo.
    private val elegirRespaldo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val bytes = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null) { toastJs("No pude leer ese archivo"); return@registerForActivityResult }
        if (bytes.size > MAX_SAVE) { toastJs("El archivo es demasiado grande"); return@registerForActivityResult }
        val txt = bytes.toString(Charsets.UTF_8)
        web.evaluateJavascript("(function(){try{var f=new File([${JSONObject.quote(txt)}],'respaldo.json',{type:'application/json'});var d=new DataTransfer();d.items.add(f);" +
            "var i=document.getElementById('respaldo-file');i.files=d.files;respaldoImportar(i);}catch(e){mallasToast('No pude importar ese archivo')}})()", null)
    }
    private var modoNativo: Boolean? = null

    /** Decide qué se ve: la Malla nativa (con la página transparente encima solo para sus ventanas) o la página. */
    /** Retira la entrada si la página tarda; solo vale para la carga en curso (una carga nueva lo anula). */
    private fun retirarEntrada(v: View, ms: Long) {
        val n = Est.cargas
        v.postDelayed({ if (Est.cargas == n && !Est.listo) { Est.listo = true; syncCapas() } }, ms)
    }

    fun syncCapas() {
        if (sinWeb) return
        val m = Est.malla
        val nativo = Est.tab in NATIVAS && m != null && !m.landing && !(Est.tab == "malla" && m.plan)
        val cambio = nativo != modoNativo
        if (cambio) {
            val antes = modoNativo
            modoNativo = nativo
            web.animate().cancel(); fundiendo = false
            // Pintar por adelantado solo sirve cuando la página se ve entera
            runCatching { web.settings.offscreenPreRaster = !nativo }
            if (nativo) {
                pantalla.visibility = View.VISIBLE
                // Ya transparente, la página solo se compone si tiene una ventana abierta (ahorra trabajo en cada cuadro)
                val pasarANativo = { web.evaluateJavascript("window.mallasNativo && mallasNativo.modo(true)") { if (modoNativo == true && !sinWeb) web.alpha = if (Est.capa) 1f else 0f } }
                if (antes == false) {
                    // La Malla nativa ya está debajo, entera; la página se desvanece encima y luego queda transparente
                    pantalla.animate().cancel(); pantalla.alpha = 1f
                    fundiendo = true
                    web.animate().alpha(0f).setDuration(200).withEndAction { fundiendo = false; if (modoNativo == true) pasarANativo() }.start()
                } else {
                    // La página se ve solo cuando ya quedó transparente: así nunca asoma por debajo
                    web.alpha = 0f; pasarANativo()
                }
            } else {
                web.evaluateJavascript("window.mallasNativo && mallasNativo.modo(false)", null)
                if (antes == true) {
                    // Fundido cruzado: la página aparece mientras la parte nativa se apaga (sin doble imagen)
                    web.alpha = 0f
                    web.animate().alpha(1f).setDuration(220).withEndAction { if (modoNativo == false) pantalla.visibility = View.INVISIBLE }.start()
                } else { web.alpha = 1f; pantalla.visibility = View.INVISIBLE }
            }
        }
        if (!nativo || Est.tab != "calc") Est.picker = null
        if (!nativo || Est.tab != "horario") Est.horDet = null
        if (!nativo || Est.tab != "malla") {
            Est.foco = null; Est.focoA = null
            if (Est.menu != null) { Est.menu = null; web.evaluateJavascript("window.mallasNativo && mallasNativo.cerrarMenu()", null) }
        }
        // La página siempre queda visible (si no, Android la pausa y todo responde tarde); en la Malla nativa
        // es transparente y deja pasar los toques, salvo cuando tiene una ventana abierta.
        web.visibility = View.VISIBLE
        web.pasar = nativo && !Est.capa
        // En la Malla nativa, la página (transparente) se muestra solo mientras tiene una ventana abierta;
        // al cerrarse se espera a que termine su animación de salida
        // (si la página aún se desvanece hacia la parte nativa, al terminar ya mira si hay ventana abierta)
        if (nativo && !cambio && !Est.recargando && !fundiendo) {
            if (Est.capa) { capaN++; if (web.alpha < 1f) { web.animate().cancel(); web.alpha = 1f } }
            else if (web.alpha > 0f) { val n = ++capaN; web.postDelayed({ if (capaN == n && modoNativo == true && !Est.capa && !sinWeb) web.alpha = 0f }, 320) }
        }
    }
    private var capaN = 0
    private var fundiendo = false

    /** El estado llega ya leído (fuera del hilo de la pantalla). Las pestañas que no se están viendo conservan lo último que se supo. */
    fun recibirEstado(nuevo: Malla) {
        if (sinWeb) return
        // Otra carrera: no se mezcla nada de la anterior
        val prev = if (sinCache || Est.malla?.prog != nuevo.prog) null else Est.malla
        sinCache = false
        val m = if (prev == null) nuevo else nuevo.copy(calc = nuevo.calc ?: prev.calc, agr = nuevo.agr.ifEmpty { prev.agr },
            hor = nuevo.hor ?: prev.hor, lib = nuevo.lib ?: prev.lib, info = nuevo.info ?: prev.info)
        // Lo mostrado por adelantado se suelta cuando la página lo confirma (o tras un momento si no lo hizo)
        Est.opt.keys.toList().forEach { k -> val st = m.mats[k]?.st; if (st == null || st == Est.opt[k]) Est.opt.remove(k) }
        Est.malla = m; Est.dark = m.dark
        // Apariencia: la página la guarda (viaja con el respaldo); la app recuerda el modo y, en automático, sigue al teléfono
        m.apar?.let { ap ->
            val p = getSharedPreferences("mallas", MODE_PRIVATE)
            if (p.getString("modo", "") != ap.modo) p.edit().putString("modo", ap.modo).apply()
            if (ap.color.isNotBlank() && ap.color != Est.colorUltimo) { Est.colorUltimo = ap.color; p.edit().putString("color", ap.color).apply() }
            val ahora = SystemClock.uptimeMillis()
            if (ap.modo == "auto" && m.dark != sistemaOscuro() && ahora - autoUltimo > 2000) {
                autoUltimo = ahora
                web.evaluateJavascript("window.mallasNativo && mallasNativo.aparModo('auto', ${sistemaOscuro()})", null)
            }
        }
        // Tras un cambio de malla, sigues en la pestaña donde estabas
        recargaTab?.let { t -> recargaTab = null
            if (!m.landing && t != m.tab && t in NATIVAS) { Est.tab = t; tabPedida = t; tabHasta = SystemClock.uptimeMillis() + 1500
                web.evaluateJavascript("window.mallasNativo && mallasNativo.ir(${JSONObject.quote(t)})", null) } }
        if (Est.recargando) terminarRecarga()
        if (!m.landing && !m.primera) { val np = pctTexto(m.pct); val nc = creditosTexto(m)
            if (np != Ultimo.pct || nc != Ultimo.creditos) { Ultimo.pct = np; Ultimo.creditos = nc; getSharedPreferences("mallas", MODE_PRIVATE).edit().putString("ult_pct", np).putString("ult_cr", nc).apply() } }
        // Un estado viejo no devuelve a la pestaña anterior si acabas de tocar otra
        if (SystemClock.uptimeMillis() > tabHasta || m.tab == tabPedida) Est.tab = m.tab
        primeraVez(m)
        if (!Est.listo) { Est.listo = true; if (!Portada.visible) quizasOfrecer() }
        if (Est.foco != null && !m.mats.containsKey(Est.foco)) Est.foco = null
        if (Est.focoA != null && !m.mats.containsKey(Est.focoA)) Est.focoA = null
        syncCapas()
    }

    private var recorridoProgramado = false
    private var presionHasta = 0L
    /** Primera vez: «¿Qué estudias?» mientras la página está en su portada; al elegir, la Malla y luego el recorrido. */
    private fun primeraVez(m: Malla) {
        val p = getSharedPreferences("mallas", MODE_PRIVATE)
        // Presión larga: lo que diga la página (p. ej. un respaldo importado) manda; si no lo sabe, se le cuenta
        val pm = m.presion
        if (pm == "A" || pm == "B") {
            if (pm != Est.presionModo && SystemClock.uptimeMillis() > presionHasta) { Est.presionModo = pm; Est.foco = null; Est.focoA = null; p.edit().putString("presion_modo", pm).apply() }
        } else if (p.contains("presion_modo"))
            web.evaluateJavascript("window.mallasNativo && mallasNativo.pref && mallasNativo.pref('mallas_presion', ${JSONObject.quote(Est.presionModo)})", null)
        if (Est.recargando) return
        // Quien ya tenía carrera elegida o avance guardado nunca está en la portada de la primera vez: no la ve
        if (m.primera) { if (!Est.bienvenida && !p.getBoolean("bienvenida_ok", false)) Est.bienvenida = true }
        else if (Est.bienvenida && !m.landing) { Est.bienvenida = false; p.edit().putBoolean("bienvenida_ok", true).apply() }
        if (!Est.bienvenida && !m.landing && Est.recorrido < 0 && !recorridoProgramado && p.getBoolean("recorrido_pendiente", false)) {
            recorridoProgramado = true
            pantalla.postDelayed({
                recorridoProgramado = false
                val mm = Est.malla
                if (Est.recorrido < 0 && mm != null && !mm.landing && !mm.plan && !Est.bienvenida && !Est.recargando && !Est.capa && p.getBoolean("recorrido_pendiente", false)) {
                    Est.drawer = false; Est.foco = null; Est.focoA = null
                    if (Est.tab != "malla") acc.ir("malla")
                    Est.recorrido = 0
                }
            }, 1100)
        }
    }

    private fun toastJs(msg: String) {
        if (sinWeb) return
        web.evaluateJavascript("window.mallasToast && mallasToast(" + JSONObject.quote(msg) + ")", null)
    }

    companion object {
        /** Actividades en pantalla (para no pausar los relojes de la página de otra). */
        @JvmStatic var iniciadas = 0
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
    @JavascriptInterface fun estado(json: String) { val m = parseMalla(json) ?: return; a.runOnUiThread { a.recibirEstado(m) } }
    @JavascriptInterface fun capa(abierta: Boolean) = a.runOnUiThread { Est.capa = abierta; a.syncCapas() }
    @JavascriptInterface fun tab(t: String) = a.runOnUiThread { a.tabDesdePagina(t) }
    @JavascriptInterface fun menu(json: String) = a.runOnUiThread { Est.menu = parseMenu(json) }
    @JavascriptInterface fun foco(id: String) = a.runOnUiThread { if (Est.tab != "malla") a.acc.ir("malla"); Est.enfocar(id) }
    @JavascriptInterface fun ancla(id: String) = a.runOnUiThread { Est.ancla = id; Est.anclaN++ }
    /** Cambiar de carrera, «Tu camino» y la búsqueda: la página da los datos y la app los muestra. */
    @JavascriptInterface fun carreras(json: String) { val o = runCatching { JSONObject(json) }.getOrNull() ?: return; a.runOnUiThread { Elegir.abrirCarreras(o) } }
    @JavascriptInterface fun camino(json: String) { val o = runCatching { JSONObject(json) }.getOrNull() ?: return; a.runOnUiThread { Elegir.ponerCamino(o) } }
    @JavascriptInterface fun buscar(json: String) { val l = runCatching { org.json.JSONArray(json) }.getOrNull() ?: return; a.runOnUiThread { Elegir.abrirBusca(l) } }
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

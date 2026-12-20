package com.saerling.mallas

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Release(val code: Int, val name: String, val notes: String, val url: String, val size: Long)

/**
 * Actualizaciones desde las Releases de GitHub: una consulta pequeña y, si hay versión nueva,
 * la descarga con el gestor de descargas de Android. No envía ningún dato tuyo.
 * Para que funcione, el repositorio tiene que ser público.
 */
object Updater {
    private const val API = "https://api.github.com/repos/Saerling/Mallas/releases/latest"
    private const val PREFIX = "https://github.com/Saerling/Mallas/releases/download/"
    private const val EVERY = 12 * 3_600_000L

    @Volatile private var activeId = -1L

    /** Devuelve la versión nueva, null si ya estás al día, o lanza si no se pudo consultar. */
    fun latest(): Release? {
        val c = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Mallas-Android")
        }
        try {
            if (c.responseCode == 404) error("No encontré versiones publicadas (el repositorio debe ser público)")
            if (c.responseCode != 200) error("GitHub respondió ${c.responseCode}")
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val tag = j.getString("tag_name")
            val code = tag.substringAfterLast('.').filter { it.isDigit() }.toIntOrNull() ?: return null
            if (code <= BuildConfig.VERSION_CODE) return null
            val assets = j.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
            val url = apk.getString("browser_download_url")
            if (!url.startsWith(PREFIX)) return null
            return Release(code, tag.removePrefix("v"), j.optString("body").lines().firstOrNull().orEmpty().take(140), url, apk.optLong("size"))
        } finally { c.disconnect() }
    }

    /** ¿Toca revisar sola? Como mucho cada 12 horas. */
    fun due(ctx: Context): Boolean {
        val p = ctx.getSharedPreferences("mallas", Context.MODE_PRIVATE)
        val last = p.getLong("updCheck", 0)
        return System.currentTimeMillis() - last >= EVERY
    }
    /** Se anota solo cuando la consulta salió bien (sin internet, vuelve a intentar la próxima vez). */
    fun revisado(ctx: Context) = ctx.getSharedPreferences("mallas", Context.MODE_PRIVATE).edit().putLong("updCheck", System.currentTimeMillis()).apply()

    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun askInstallPermission(ctx: Context) {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    /** Descarga el APK y, al terminar, avisa con la dirección del archivo para instalarlo. */
    fun download(ctx: Context, r: Release, onDone: (Uri?) -> Unit): Boolean {
        val app = ctx.applicationContext
        val dm = app.getSystemService(DownloadManager::class.java) ?: return false
        // Si quedó anotada una descarga que ya no sigue (se canceló desde la notificación, falló), se olvida
        if (activeId != -1L) {
            val st = runCatching { dm.query(DownloadManager.Query().setFilterById(activeId))?.use { c ->
                if (c.moveToFirst()) c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else -1 } ?: -1 }.getOrDefault(-1)
            if (st == DownloadManager.STATUS_RUNNING || st == DownloadManager.STATUS_PENDING || st == DownloadManager.STATUS_PAUSED) return false
            activeId = -1L
        }
        app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.listFiles()?.forEach { if (it.name.endsWith(".apk")) it.delete() }
        val req = DownloadManager.Request(Uri.parse(r.url))
            .setTitle("Mallas ${r.name}")
            .setDescription("Descargando la versión nueva")
            .setMimeType("application/vnd.android.package-archive")
            .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, "Mallas-${r.name}.apk")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
        val id = runCatching { dm.enqueue(req) }.getOrElse { return false }
        activeId = id
        val rx = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != id) return
                // Confirma con el gestor de descargas: otra app podría enviar este aviso.
                val status = dm.query(DownloadManager.Query().setFilterById(id))?.use { cur ->
                    if (cur.moveToFirst()) cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else DownloadManager.STATUS_FAILED
                } ?: DownloadManager.STATUS_FAILED
                if (status != DownloadManager.STATUS_SUCCESSFUL && status != DownloadManager.STATUS_FAILED) return
                runCatching { app.unregisterReceiver(this) }
                activeId = -1L
                onDone(if (status == DownloadManager.STATUS_SUCCESSFUL) dm.getUriForDownloadedFile(id) else null)
            }
        }
        ContextCompat.registerReceiver(app, rx, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_EXPORTED)
        return true
    }

    /** Avance de la descarga en curso, de 0 a 100, o -1 si no se sabe. */
    fun progress(ctx: Context): Int {
        val id = activeId; if (id == -1L) return -1
        val dm = ctx.applicationContext.getSystemService(DownloadManager::class.java) ?: return -1
        return dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
            if (!c.moveToFirst()) return@use -1
            val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else -1
        } ?: -1
    }

    fun install(ctx: Context, uri: Uri) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
    }
}

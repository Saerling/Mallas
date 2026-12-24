package com.saerling.mallas

import android.content.Intent
import android.content.SharedPreferences
import android.webkit.WebView
import org.json.JSONObject

/**
 * Solo en las compilaciones de muestra (BuildConfig.MUESTRA): deja elegir por la orden de arranque la forma del fondo, el tema
 * y un avance inventado, para capturar todas las pantallas. En las versiones publicadas no existe.
 */
object Muestrario {
    private var modo = ""; private var color = ""; private var semilla = ""
    fun leer(i: Intent?, prefs: SharedPreferences) {
        i ?: return
        Fondo.forma = i.getIntExtra("fondo", 1)
        modo = i.getStringExtra("modo") ?: ""; color = i.getStringExtra("color") ?: ""; semilla = i.getStringExtra("semilla") ?: ""
        if (modo.isNotEmpty()) { Est.dark = modo != "dia" }; if (color.isNotEmpty()) Est.colorUltimo = color
        Est.nordOk = true; Est.nord = i.getBooleanExtra("nord", false)
        if (semilla.isNotEmpty()) prefs.edit().putBoolean("recorrido_pendiente", false).putBoolean("recorrido_ok", true).putBoolean("anuncio_ofrecido", true)
            .putBoolean("nord_ok", true).putBoolean("nord", Est.nord).apply()
    }
    fun alCargar(a: MainActivity, w: WebView) {
        val sem = if (semilla.isEmpty()) "{}" else String(android.util.Base64.decode(semilla, android.util.Base64.DEFAULT))
        w.evaluateJavascript("(function(){var s=$sem;if(Object.keys(s).length&&!localStorage.getItem('muestra_ok')){for(var k in s)localStorage.setItem(k,s[k]);localStorage.setItem('muestra_ok','1');location.reload();return;}" +
            (if (modo.isEmpty()) "" else "if(window.mallasNativo){mallasNativo.aparModo(${JSONObject.quote(modo)},false);") +
            (if (color.isEmpty() || modo.isEmpty()) "" else "mallasNativo.aparColor(${JSONObject.quote(color)});") + (if (modo.isEmpty()) "" else "}") + "})()", null)
    }
}

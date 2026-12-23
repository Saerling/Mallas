package com.saerling.mallas

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Ventana corta en el centro con el estilo de la app, para las confirmaciones de la página (confirm y prompt).
 * Es nativa porque la página queda en pausa hasta que respondes: una hoja web no podría dibujarse.
 */
object Hoja {
    fun mostrar(ctx: Context, dark: Boolean, mensaje: String, conCampo: Boolean, valor: String, alResponder: (Boolean, String?) -> Unit) {
        val d = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val bg = if (dark) Color.parseColor("#17171A") else Color.parseColor("#FBFAF7")
        val bg2 = if (dark) Color.parseColor("#222225") else Color.parseColor("#EBE8E0")
        val ink = if (dark) Color.parseColor("#F5F5F7") else Color.parseColor("#151714")
        val dim = if (dark) Color.parseColor("#9A9AA1") else Color.parseColor("#57574F")
        var respondido = false
        val dlg = Dialog(ctx)
        fun fin(ok: Boolean, v: String?) { if (respondido) return; respondido = true; alResponder(ok, v); dlg.dismiss() }

        val raiz = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(18))
            background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(28).toFloat() }
        }
        raiz.addView(TextView(ctx).apply {
            text = "Mallas"; setTextColor(ink); setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f); typeface = runCatching { ctx.resources.getFont(R.font.instrument_serif) }.getOrDefault(Typeface.SERIF)
        })
        raiz.addView(TextView(ctx).apply {
            text = sinEmoji(mensaje).second; setTextColor(dim); setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); typeface = runCatching { ctx.resources.getFont(R.font.geist) }.getOrNull(); setLineSpacing(0f, 1.3f)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(16) })
        val campo = if (conCampo) EditText(ctx).apply {
            setText(valor); setSelection(valor.length); setTextColor(ink); setHintTextColor(dim); inputType = InputType.TYPE_CLASS_TEXT
            setPadding(dp(14), 0, dp(14), 0)
            background = GradientDrawable().apply { setColor(bg2); cornerRadius = dp(14).toFloat() }
        }.also { raiz.addView(it, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(16) }) } else null
        val fila = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        fun boton(t: String, pri: Boolean, accion: () -> Unit) = Button(ctx).apply {
            text = t; isAllCaps = false; stateListAnimator = null; setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = runCatching { ctx.resources.getFont(R.font.geist) }.getOrNull()
            setTextColor(if (pri) bg else ink)
            background = GradientDrawable().apply { setColor(if (pri) ink else bg2); cornerRadius = dp(24).toFloat() }
            setOnClickListener { accion() }
        }
        fila.addView(boton("Cancelar", false) { fin(false, null) }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(10) })
        fila.addView(boton("Aceptar", true) { fin(true, campo?.text?.toString() ?: "") }, LinearLayout.LayoutParams(0, dp(48), 1f))
        raiz.addView(fila)

        dlg.setContentView(raiz)
        dlg.setOnCancelListener { fin(false, null) }
        dlg.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(minOf(ctx.resources.displayMetrics.widthPixels - dp(40), dp(380)), ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
            setDimAmount(0.45f)
            if (conCampo) setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dlg.show()
        campo?.requestFocus()
    }
}

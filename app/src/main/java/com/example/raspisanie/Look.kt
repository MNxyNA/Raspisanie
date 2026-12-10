package com.example.raspisanie

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build

/** Общий вид окон: графитовый фон, тёмные системные панели без светлых полос. */
object Look {
    private val BASE = 0xFF14161A.toInt()

    /** Основной цвет фона: у стиля «AMOLED» он чисто чёрный. */
    private fun base(context: Context): Int = if (bgStyle(context) == 2) 0xFF000000.toInt() else BASE

    fun apply(activity: Activity) {
        val b = base(activity)
        val w = activity.window
        w.statusBarColor = b
        w.navigationBarColor = b
        if (Build.VERSION.SDK_INT >= 29) {
            // Система сама подмешивает светлую «подложку» под жестовую панель — отключаем.
            w.isNavigationBarContrastEnforced = false
            w.isStatusBarContrastEnforced = false
        }
        w.setBackgroundDrawable(ColorDrawable(b))
    }

    private fun mix(c1: Int, c2: Int, t: Float): Int {
        val r = (((c1 shr 16) and 0xFF) * (1f - t) + ((c2 shr 16) and 0xFF) * t).toInt()
        val g = (((c1 shr 8) and 0xFF) * (1f - t) + ((c2 shr 8) and 0xFF) * t).toInt()
        val b = ((c1 and 0xFF) * (1f - t) + (c2 and 0xFF) * t).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Фон окна: 0 — градиент с оттенком акцента, 1 — графит, 2 — чёрный (AMOLED). */
    fun background(context: Context): GradientDrawable {
        val b = base(context)
        return when (bgStyle(context)) {
            1 -> GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(b, 0xFF22262E.toInt()))
            2 -> GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(b, b))
            else -> GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(b, mix(0xFF22262E.toInt(), accent(context), 0.16f))
            )
        }
    }

    fun background(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(0xFF14161A.toInt(), 0xFF22262E.toInt())
    )

    // ---------- акцентный цвет (тема оформления) ----------

    private val ACCENTS = intArrayOf(
        0xFFE8C77D.toInt(), // золото
        0xFF7FD6B0.toInt(), // мята
        0xFF7DB8FF.toInt(), // небо
        0xFFFF9EC0.toInt(), // роза
        0xFFB79CFF.toInt(), // сирень
        0xFFFF8A75.toInt(), // коралл
        0xFFC5E86C.toInt(), // лайм
        0xFF5FD4E0.toInt()  // бирюза
    )

    fun accentCount(): Int = ACCENTS.size

    fun accentAt(i: Int): Int = ACCENTS[i.coerceIn(0, ACCENTS.size - 1)]

    fun accentIndex(context: Context): Int =
        context.getSharedPreferences("state", Context.MODE_PRIVATE).getInt("accent", 0)

    fun setAccent(context: Context, i: Int) {
        context.getSharedPreferences("state", Context.MODE_PRIVATE).edit().putInt("accent", i).apply()
    }

    fun accent(context: Context): Int = accentAt(accentIndex(context))

    // ---------- размер текста, фон, плотность, переключатели ----------

    private fun sp(context: Context) = context.getSharedPreferences("state", Context.MODE_PRIVATE)

    fun textLevel(context: Context): Int = sp(context).getInt("text", 1)

    fun setTextLevel(context: Context, v: Int) {
        sp(context).edit().putInt("text", v).apply()
    }

    fun textScale(context: Context): Float = when (textLevel(context)) {
        0 -> 0.9f
        2 -> 1.15f
        else -> 1f
    }

    fun uniform(context: Context): Boolean = sp(context).getBoolean("uniform", false)

    fun setUniform(context: Context, v: Boolean) {
        sp(context).edit().putBoolean("uniform", v).apply()
    }

    fun showProgress(context: Context): Boolean = sp(context).getBoolean("show_progress", true)

    fun setShowProgress(context: Context, v: Boolean) {
        sp(context).edit().putBoolean("show_progress", v).apply()
    }

    /** Стиль фона приложения: 0 — градиент, 1 — графит, 2 — AMOLED. */
    fun bgStyle(context: Context): Int = sp(context).getInt("bg_style", 0)

    fun setBgStyle(context: Context, v: Int) {
        sp(context).edit().putInt("bg_style", v).apply()
    }

    /** Плотность карточек уроков: 0 — компактно, 1 — обычно, 2 — просторно. */
    fun density(context: Context): Int = sp(context).getInt("density", 1)

    fun setDensity(context: Context, v: Int) {
        sp(context).edit().putInt("density", v).apply()
    }

    fun showIcons(context: Context): Boolean = sp(context).getBoolean("show_icons", true)

    fun setShowIcons(context: Context, v: Boolean) {
        sp(context).edit().putBoolean("show_icons", v).apply()
    }

    fun showBreaks(context: Context): Boolean = sp(context).getBoolean("show_breaks", true)

    fun setShowBreaks(context: Context, v: Boolean) {
        sp(context).edit().putBoolean("show_breaks", v).apply()
    }

    fun animations(context: Context): Boolean = sp(context).getBoolean("animations", true)

    fun setAnimations(context: Context, v: Boolean) {
        sp(context).edit().putBoolean("animations", v).apply()
    }
}

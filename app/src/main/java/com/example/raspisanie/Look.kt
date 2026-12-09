package com.example.raspisanie

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build

/** Общий вид окон: графитовый фон, тёмные системные панели без светлых полос. */
object Look {
    private val BASE = 0xFF14161A.toInt()

    fun apply(activity: Activity) {
        val w = activity.window
        w.statusBarColor = BASE
        w.navigationBarColor = BASE
        if (Build.VERSION.SDK_INT >= 29) {
            // Система сама подмешивает светлую «подложку» под жестовую панель — отключаем.
            w.isNavigationBarContrastEnforced = false
            w.isStatusBarContrastEnforced = false
        }
        w.setBackgroundDrawable(ColorDrawable(BASE))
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
        0xFFB79CFF.toInt()  // сирень
    )

    fun accentCount(): Int = ACCENTS.size

    fun accentAt(i: Int): Int = ACCENTS[i.coerceIn(0, ACCENTS.size - 1)]

    fun accentIndex(context: Context): Int =
        context.getSharedPreferences("state", Context.MODE_PRIVATE).getInt("accent", 0)

    fun setAccent(context: Context, i: Int) {
        context.getSharedPreferences("state", Context.MODE_PRIVATE).edit().putInt("accent", i).apply()
    }

    fun accent(context: Context): Int = accentAt(accentIndex(context))
}

package com.example.raspisanie

import android.app.Activity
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
}

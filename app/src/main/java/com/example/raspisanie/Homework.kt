package com.example.raspisanie

import android.content.Context

/** Заметки с домашним заданием к уроку (по дню недели и номеру урока). */
object Homework {
    private fun prefs(context: Context) = context.getSharedPreferences("homework", Context.MODE_PRIVATE)

    private fun key(iso: Int, n: Int) = "hw_" + iso + "_" + n

    fun get(context: Context, iso: Int, n: Int): String =
        prefs(context).getString(key(iso, n), "") ?: ""

    fun has(context: Context, iso: Int, n: Int): Boolean = get(context, iso, n).isNotEmpty()

    fun set(context: Context, iso: Int, n: Int, text: String) {
        val e = prefs(context).edit()
        if (text.isBlank()) e.remove(key(iso, n)) else e.putString(key(iso, n), text.trim())
        e.apply()
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}

package com.example.raspisanie

import android.content.Context
import java.util.Calendar

/** События с датами: ОГЭ, контрольные, каникулы... Показывают «через N дней». */
object Events {
    class Item(val title: String, val days: Int)

    private val LINE = Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})\\s+(.+)$")

    private fun prefs(context: Context) = context.getSharedPreferences("events", Context.MODE_PRIVATE)

    fun text(context: Context): String = prefs(context).getString("list", "") ?: ""

    fun save(context: Context, text: String) {
        prefs(context).edit().putString("list", text).apply()
    }

    fun valid(line: String): Boolean {
        val m = LINE.find(line.trim()) ?: return false
        val d = m.groupValues[1].toInt()
        val mo = m.groupValues[2].toInt()
        return d in 1..31 && mo in 1..12
    }

    /** События, которые ещё не прошли (сегодня и позже), по возрастанию даты. */
    fun upcoming(context: Context): List<Item> {
        val today = Calendar.getInstance()
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)
        val out = ArrayList<Item>()
        for (raw in text(context).split("\n")) {
            val m = LINE.find(raw.trim()) ?: continue
            val c = Calendar.getInstance()
            c.clear()
            c.set(m.groupValues[3].toInt(), m.groupValues[2].toInt() - 1, m.groupValues[1].toInt(), 0, 0, 0)
            val days = Math.round((c.timeInMillis - today.timeInMillis) / 86400000.0).toInt()
            if (days >= 0) out.add(Item(m.groupValues[4].trim(), days))
        }
        return out.sortedBy { it.days }
    }

    fun next(context: Context): Item? = upcoming(context).firstOrNull()

    private fun plural(n: Int): String {
        val m100 = n % 100
        val m10 = n % 10
        return if (m100 in 11..14) "дней" else when (m10) {
            1 -> "день"
            2, 3, 4 -> "дня"
            else -> "дней"
        }
    }

    fun daysText(days: Int): String = when (days) {
        0 -> "сегодня"
        1 -> "завтра"
        else -> "через " + days + " " + plural(days)
    }
}

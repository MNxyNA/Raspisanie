package com.example.raspisanie

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

data class Lesson(val n: Int, val name: String, val room: String, val start: Int, val end: Int)

/**
 * Расписание. Значения ниже — исходные. Если вы изменили расписание в приложении
 * («Изменить расписание»), используется сохранённое, а эти значения служат запасными.
 * Кабинет пишется в скобках в конце: "Математика (43)". Порядок строк = порядок уроков.
 */
object Schedule {
    // Звонки: "начало-конец"
    val BELLS_MON = listOf("08:00-08:30", "08:40-09:20", "09:30-10:10", "10:30-11:10", "11:30-12:10", "12:20-13:00", "13:10-13:50", "14:00-14:40", "14:50-15:30")
    val BELLS_MID = listOf("08:00-08:40", "08:50-09:30", "09:50-10:30", "10:50-11:30", "11:40-12:20", "12:30-13:10", "13:20-14:00", "14:10-14:50", "15:00-15:40")
    // Суббота: все перемены по 10 минут
    val BELLS_SAT = listOf("08:00-08:40", "08:50-09:30", "09:40-10:20", "10:30-11:10", "11:20-12:00", "12:10-12:50", "13:00-13:40", "13:50-14:30", "14:40-15:20")
    val BELLS_FRI = listOf("08:00-08:40", "08:50-09:30", "09:50-10:30", "10:50-11:30", "11:40-12:20", "12:30-13:10", "13:20-13:40")

    // Уроки: понедельник, вторник, среда, четверг, пятница, суббота
    val DAYS = listOf(
        listOf("Разговор о важном (25)", "География / Практикум по алгебре (24/43)", "Практикум по геометрии (43)", "Информатика (22/53)", "Английский язык (25/17)", "Литература (39)", "Физика (31)"),
        listOf("Геометрия", "Русский язык (39)", "Обществознание (47)", "География (24)", "История (47)", "Физкультура", "Физика (32)"),
        listOf("Алгебра (43)", "Русский язык (39)", "Литература (39)", "История (18)", "Биология (48)", "Химия (26)", "Вероятность и статистика (43)"),
        listOf("География (24)", "Физкультура", "Литература (39)", "Алгебра (43)", "Геометрия (43)", "Английский язык (25/17)", "Химия (26)"),
        listOf("Английский язык (25/17)", "Алгебра (43)", "Русский язык (39)", "Химия (26)", "Информатика (22/53)", "Физика (31)", "Классный час (25)"),
        listOf("ОБЗР (47)", "Физкультура", "Биология (48)")
    )

    private val ROOM = Regex("^(.*?)\\s*\\(([^)]+)\\)$")
    private var prefs: SharedPreferences? = null

    /** Подключает расписание, сохранённое в приложении. Вызывать перед чтением. */
    fun use(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("schedule", Context.MODE_PRIVATE)
    }

    /** Ключ набора звонков для дня: mon / mid (вт, ср, чт) / fri / sat. */
    fun bellKey(isoDay: Int): String = when (isoDay) {
        1 -> "mon"
        5 -> "fri"
        6 -> "sat"
        else -> "mid"
    }

    private fun defaultBells(key: String): List<String> = when (key) {
        "mon" -> BELLS_MON
        "fri" -> BELLS_FRI
        "sat" -> BELLS_SAT
        else -> BELLS_MID
    }

    fun bellsText(key: String): String =
        prefs?.getString("bells_$key", null) ?: defaultBells(key).joinToString("\n")

    fun daysText(isoDay: Int): String =
        prefs?.getString("day_$isoDay", null) ?: DAYS[isoDay - 1].joinToString("\n")

    fun save(context: Context, bells: Map<String, String>, days: Map<Int, String>) {
        use(context)
        val e = prefs!!.edit()
        for ((k, v) in bells) e.putString("bells_$k", v)
        for ((d, v) in days) e.putString("day_$d", v)
        e.apply()
    }

    fun reset(context: Context) {
        use(context)
        prefs!!.edit().clear().apply()
    }

    private fun lines(text: String): List<String> =
        text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    private fun minutes(t: String): Int {
        val p = t.trim().split(":")
        return p[0].trim().toInt() * 60 + p[1].trim().toInt()
    }

    fun isoOf(cal: Calendar): Int {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 7 else dow - 1
    }

    fun dateKey(cal: Calendar): Int =
        cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)

    // ---------- замены на конкретную дату ----------

    fun subText(cal: Calendar, n: Int): String? =
        prefs?.getString("sub_" + dateKey(cal) + "_" + n, null)

    fun setSub(context: Context, cal: Calendar, n: Int, text: String?) {
        use(context)
        val e = prefs!!.edit()
        val key = "sub_" + dateKey(cal) + "_" + n
        if (text == null || text.isBlank()) e.remove(key) else e.putString(key, text.trim())
        e.apply()
    }

    /** Уроки на конкретную дату: с учётом замен. */
    fun lessonsOn(cal: Calendar): List<Lesson> {
        return lessonsFor(isoOf(cal)).map { l ->
            val sub = subText(cal, l.n)
            if (sub == null) {
                l
            } else {
                val m = ROOM.find(sub)
                Lesson(l.n, m?.groupValues?.get(1) ?: sub, m?.groupValues?.get(2) ?: "", l.start, l.end)
            }
        }
    }

    /** isoDay: 1 = понедельник ... 7 = воскресенье */
    fun lessonsFor(isoDay: Int): List<Lesson> {
        if (isoDay !in 1..6) return emptyList()
        val bells = lines(bellsText(bellKey(isoDay)))
        val result = ArrayList<Lesson>()
        lines(daysText(isoDay)).forEachIndexed { i, line ->
            if (i < bells.size) {
                try {
                    val t = bells[i].split(Regex("[-–—]"))
                    val m = ROOM.find(line)
                    val name = m?.groupValues?.get(1) ?: line
                    val room = m?.groupValues?.get(2) ?: ""
                    result.add(Lesson(i + 1, name, room, minutes(t[0]), minutes(t[1])))
                } catch (e: Exception) {
                    // Некорректная строка звонка пропускается, чтобы виджет не падал.
                }
            }
        }
        return result
    }
}

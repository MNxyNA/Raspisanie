package com.example.raspisanie

import android.content.Context

/** Эмодзи и цветовая тема (ключ градиента) для каждого предмета. */
data class SubjectTheme(val emoji: String, val key: String, val short: String)

/** Три уровня прозрачности «стекла»: 0 — самое прозрачное, 1 — баланс, 2 — плотное. */
object Glass {
    private fun prefs(context: Context) = context.getSharedPreferences("state", Context.MODE_PRIVATE)

    fun level(context: Context): Int = prefs(context).getInt("glass", 1)

    fun setLevel(context: Context, value: Int) {
        prefs(context).edit().putInt("glass", value).apply()
    }

    fun bg(context: Context, key: String): Int {
        val id = context.resources.getIdentifier("bg_" + (if (Look.uniform(context)) "default" else key) + "_" + level(context), "drawable", context.packageName)
        return if (id != 0) id else R.drawable.bg_default_1
    }
}

fun themeFor(name: String): SubjectTheme = when {
    name.contains("Разговор") -> SubjectTheme("💬", "talk", "Разговор")
    name.contains("Практикум по геометрии") -> SubjectTheme("📐", "geometry", "Практикум")
    name.contains("еометри") -> SubjectTheme("📐", "geometry", "Геометрия")
    name.contains("География") -> SubjectTheme("🌍", "geo", "География")
    name.contains("Вероятность") -> SubjectTheme("🎲", "math", "Вероятность")
    name.contains("лгебр") -> SubjectTheme("🧮", "math", "Алгебра")
    name.contains("Математика") -> SubjectTheme("🧮", "math", "Математика")
    name.contains("Информатика") -> SubjectTheme("💻", "inf", "Информатика")
    name.contains("Английский") -> SubjectTheme("🇬🇧", "eng", "Английский")
    name.contains("Литература") -> SubjectTheme("📖", "lit", "Литература")
    name.contains("Физкультура") -> SubjectTheme("⚽", "pe", "Физкультура")
    name.contains("Физика") -> SubjectTheme("⚛️", "phys", "Физика")
    name.contains("Русский") -> SubjectTheme("📝", "rus", "Русский")
    name.contains("Обществознание") -> SubjectTheme("⚖️", "soc", "Общество")
    name.contains("История") -> SubjectTheme("🏛️", "hist", "История")
    name.contains("Биология") -> SubjectTheme("🧬", "bio", "Биология")
    name.contains("Химия") -> SubjectTheme("🧪", "chem", "Химия")
    name.contains("ОБЗР") -> SubjectTheme("🛡️", "obzr", "ОБЗР")
    name.contains("Классный") -> SubjectTheme("🏫", "cls", "Классный час")
    else -> SubjectTheme("📚", "default", name)
}

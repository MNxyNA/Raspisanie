package com.example.raspisanie

/** Цвет (градиент) и эмодзи для каждого предмета. */
data class SubjectTheme(val emoji: String, val bg: Int, val short: String)

fun themeFor(name: String): SubjectTheme = when {
    name.contains("Разговор") -> SubjectTheme("💬", R.drawable.bg_talk, "Разговор")
    name.contains("Геометрия") -> SubjectTheme("📐", R.drawable.bg_geometry, "Геометрия")
    name.contains("География") -> SubjectTheme("🌍", R.drawable.bg_geo, "География")
    name.contains("алгебр") || name.contains("Математика") -> SubjectTheme("➗", R.drawable.bg_math, "Математика")
    name.contains("Информатика") -> SubjectTheme("💻", R.drawable.bg_inf, "Информатика")
    name.contains("Английский") -> SubjectTheme("🇬🇧", R.drawable.bg_eng, "Английский")
    name.contains("Литература") -> SubjectTheme("📖", R.drawable.bg_lit, "Литература")
    name.contains("Физкультура") -> SubjectTheme("⚽", R.drawable.bg_pe, "Физкультура")
    name.contains("Физика") -> SubjectTheme("⚛️", R.drawable.bg_phys, "Физика")
    name.contains("Русский") -> SubjectTheme("✍️", R.drawable.bg_rus, "Русский")
    name.contains("Обществознание") -> SubjectTheme("👥", R.drawable.bg_soc, "Общество")
    name.contains("История") -> SubjectTheme("🏛️", R.drawable.bg_hist, "История")
    name.contains("Биология") -> SubjectTheme("🧬", R.drawable.bg_bio, "Биология")
    name.contains("Химия") -> SubjectTheme("🧪", R.drawable.bg_chem, "Химия")
    name.contains("ОБЗР") -> SubjectTheme("🛡️", R.drawable.bg_obzr, "ОБЗР")
    name.contains("Классный") -> SubjectTheme("🏫", R.drawable.bg_cls, "Классный час")
    else -> SubjectTheme("📚", R.drawable.bg_default, name)
}

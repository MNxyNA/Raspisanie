package com.example.raspisanie

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Настройки: вся кастомизация собрана здесь. */
class SettingsActivity : Activity() {

    private val glassChips = ArrayList<TextView>()
    private val accentDots = ArrayList<TextView>()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = size
        tv.setTextColor(color)
        if (bold) tv.setTypeface(null, Typeface.BOLD)
        return tv
    }

    private fun section(text: String): TextView {
        val t = label(text, 12f, 0xB3FFFFFF.toInt(), true)
        t.setPadding(0, dp(22), 0, dp(8))
        return t
    }

    private fun button(text: String, primary: Boolean): TextView {
        val b = label(text, 15f, if (primary) 0xFF141416.toInt() else 0xFFFFFFFF.toInt(), true)
        b.gravity = Gravity.CENTER
        b.setPadding(dp(16), dp(12), dp(16), dp(12))
        val bg = GradientDrawable()
        bg.cornerRadius = dp(18).toFloat()
        bg.setColor(if (primary) Look.accent(this) else 0x26FFFFFF)
        b.background = bg
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10)
        b.layoutParams = lp
        return b
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Look.apply(this)
        Schedule.use(this)

        val scroll = ScrollView(this)
        scroll.background = Look.background(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(40), dp(16), dp(32))

        root.addView(label("Настройки", 26f, 0xFFFFFFFF.toInt(), true))

        root.addView(section("ВИДЖЕТ"))
        root.addView(label("Прозрачность", 14f, 0xFFFFFFFF.toInt(), true))
        val glassRow = LinearLayout(this)
        glassRow.orientation = LinearLayout.HORIZONTAL
        val rowLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rowLp.topMargin = dp(8)
        glassRow.layoutParams = rowLp
        val glassNames = arrayOf("Стекло", "Баланс", "Плотный")
        for (i in glassNames.indices) {
            val chip = label(glassNames[i], 14f, 0xFFFFFFFF.toInt(), true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(0, dp(10), 0, dp(10))
            val clp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            clp.rightMargin = dp(4)
            chip.layoutParams = clp
            chip.setOnClickListener {
                Glass.setLevel(this, i)
                styleChips()
                ScheduleWidget.refreshAll(this)
            }
            glassChips.add(chip)
            glassRow.addView(chip)
        }
        root.addView(glassRow)
        val glassHint = label(
            "Стекло — обои хорошо видны, Плотный — текст читается на любых обоях.",
            12f, 0x99FFFFFF.toInt(), false
        )
        glassHint.setPadding(0, dp(8), 0, 0)
        root.addView(glassHint)

        root.addView(section("ОФОРМЛЕНИЕ"))
        root.addView(label("Цвет акцента", 14f, 0xFFFFFFFF.toInt(), true))
        val accentRow = LinearLayout(this)
        accentRow.orientation = LinearLayout.HORIZONTAL
        val accRowLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        accRowLp.topMargin = dp(10)
        accentRow.layoutParams = accRowLp
        for (i in 0 until Look.accentCount()) {
            val dot = TextView(this)
            dot.gravity = Gravity.CENTER
            dot.textSize = 18f
            dot.setTextColor(0xFF141416.toInt())
            val dlp = LinearLayout.LayoutParams(dp(44), dp(44))
            dlp.rightMargin = dp(12)
            dot.layoutParams = dlp
            dot.setOnClickListener {
                Look.setAccent(this, i)
                styleAccents()
                styleChips()
            }
            accentDots.add(dot)
            accentRow.addView(dot)
        }
        root.addView(accentRow)
        val accHint = label("Цвет вкладок, подсветки текущего урока и кнопок в приложении.", 12f, 0x99FFFFFF.toInt(), false)
        accHint.setPadding(0, dp(8), 0, 0)
        root.addView(accHint)

        addChipGroup(
            root, "Размер текста в виджете", arrayOf("Мелкий", "Обычный", "Крупный"),
            { Look.textLevel(this) }, { Look.setTextLevel(this, it) }
        )
        addChipGroup(
            root, "Цвет карточек виджета", arrayOf("По предметам", "Единый"),
            { if (Look.uniform(this)) 1 else 0 }, { Look.setUniform(this, it == 1) }
        )
        val progressSwitch = Switch(this)
        progressSwitch.text = "Полоска прогресса дня"
        progressSwitch.setTextColor(0xFFFFFFFF.toInt())
        progressSwitch.textSize = 14f
        progressSwitch.isChecked = Look.showProgress(this)
        progressSwitch.setOnCheckedChangeListener { _, checked ->
            Look.setShowProgress(this, checked)
            ScheduleWidget.refreshAll(this)
        }
        root.addView(progressSwitch)

        root.addView(section("ПРОФИЛЬ"))
        val nameBtn = button("Имя: " + Look.userName(this) + " (изменить)", false)
        nameBtn.setOnClickListener { editName() }
        root.addView(nameBtn)

        root.addView(section("РАСПИСАНИЕ"))
        val editBtn = button("✏️ Изменить расписание и звонки", true)
        editBtn.setOnClickListener { startActivity(Intent(this, EditorActivity::class.java)) }
        root.addView(editBtn)
        val shareBtn = button("Поделиться расписанием", false)
        shareBtn.setOnClickListener { shareSchedule() }
        root.addView(shareBtn)

        root.addView(section("КАНИКУЛЫ И ДНИ БЕЗ УРОКОВ"))
        val holBtn = button("Указать даты без уроков", false)
        holBtn.setOnClickListener { editHolidays() }
        root.addView(holBtn)

        root.addView(section("СОБЫТИЯ И ОТСЧЁТЫ"))
        val evBtn = button("Добавить события (ОГЭ, контрольные)", false)
        evBtn.setOnClickListener { editEvents() }
        root.addView(evBtn)

        root.addView(section("ДОМАШНИЕ ЗАДАНИЯ"))
        val hwBtn = button("Очистить все заметки к урокам", false)
        hwBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Очистить заметки?")
                .setMessage("Все записи домашнего задания будут удалены.")
                .setPositiveButton("Очистить") { _, _ ->
                    Homework.clearAll(this)
                    ScheduleWidget.refreshAll(this)
                    Toast.makeText(this, "Готово", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }
        root.addView(hwBtn)

        root.addView(section("КАК ПОЛЬЗОВАТЬСЯ"))
        val help = label(
            "Виджет: удерживайте палец на пустом месте рабочего стола → «Виджеты» → «Расписание».\n\n" +
                "Стрелки ‹ › в виджете листают дни, нажатие на дату переключает список уроков и «сегодня».\n\n" +
                "В приложении нажмите на урок, чтобы записать домашнее задание. У таких уроков в виджете появится значок 📝. " +
                "Удерживайте урок, чтобы заменить его на конкретную дату.",
            13f, 0xCCFFFFFF.toInt(), false
        )
        root.addView(help)

        val back = button("Назад", false)
        val backLp = back.layoutParams as LinearLayout.LayoutParams
        backLp.topMargin = dp(24)
        back.setOnClickListener { finish() }
        root.addView(back)

        scroll.addView(root)
        setContentView(scroll)
        styleAccents()
        styleChips()
    }

    private fun editHolidays() {
        val box = LinearLayout(this)
        box.setPadding(dp(20), dp(8), dp(20), 0)
        val input = EditText(this)
        input.setText(Schedule.holidaysText())
        input.hint = "25.12.2026-11.01.2027"
        input.minLines = 4
        input.gravity = Gravity.TOP
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(input)
        AlertDialog.Builder(this)
            .setTitle("Дни без уроков")
            .setMessage("Каждая дата или период с новой строки: 31.12.2026 или 25.12.2026-11.01.2027")
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                val bad = ArrayList<String>()
                val keep = ArrayList<String>()
                for (raw in input.text.toString().split("\n")) {
                    val line = raw.trim()
                    if (line.isEmpty()) continue
                    if (Schedule.validHolidayLine(line)) keep.add(line) else bad.add(line)
                }
                Schedule.saveHolidays(this, keep.joinToString("\n"))
                ScheduleWidget.refreshAll(this)
                val msg = if (bad.isEmpty()) "Сохранено" else "Не понял строки: " + bad.joinToString("; ")
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun shareSchedule() {
        val names = arrayOf("", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота")
        val sb = StringBuilder("Расписание уроков\n")
        for (iso in 1..6) {
            sb.append("\n").append(names[iso]).append("\n")
            for (l in Schedule.lessonsFor(iso)) {
                sb.append(String.format("%d. %02d:%02d–%02d:%02d %s", l.n, l.start / 60, l.start % 60, l.end / 60, l.end % 60, l.name))
                if (l.room.isNotEmpty()) sb.append(" (каб. ").append(l.room).append(")")
                sb.append("\n")
            }
        }
        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/plain"
        send.putExtra(Intent.EXTRA_TEXT, sb.toString())
        startActivity(Intent.createChooser(send, "Поделиться расписанием"))
    }

    private fun addChipGroup(root: LinearLayout, title: String, names: Array<String>, get: () -> Int, set: (Int) -> Unit) {
        root.addView(label(title, 14f, 0xFFFFFFFF.toInt(), true))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rlp.topMargin = dp(8)
        rlp.bottomMargin = dp(14)
        row.layoutParams = rlp
        val chips = ArrayList<TextView>()
        fun restyle() {
            for (i in chips.indices) {
                val on = i == get()
                val bg = GradientDrawable()
                bg.cornerRadius = dp(18).toFloat()
                bg.setColor(if (on) Look.accent(this) else 0x22FFFFFF)
                chips[i].background = bg
                chips[i].setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
            }
        }
        for (i in names.indices) {
            val chip = label(names[i], 14f, 0xFFFFFFFF.toInt(), true)
            chip.gravity = Gravity.CENTER
            chip.setPadding(0, dp(10), 0, dp(10))
            val clp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            clp.rightMargin = dp(4)
            chip.layoutParams = clp
            chip.setOnClickListener {
                set(i)
                restyle()
                ScheduleWidget.refreshAll(this)
            }
            chips.add(chip)
            row.addView(chip)
        }
        restyle()
        root.addView(row)
    }

    private fun editName() {
        val box = LinearLayout(this)
        box.setPadding(dp(20), dp(8), dp(20), 0)
        val input = EditText(this)
        input.setText(Look.userName(this))
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(input)
        AlertDialog.Builder(this)
            .setTitle("Как к вам обращаться?")
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = input.text.toString().trim()
                Look.setUserName(this, if (name.isEmpty()) "Вася" else name)
                recreate()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun editEvents() {
        val box = LinearLayout(this)
        box.setPadding(dp(20), dp(8), dp(20), 0)
        val input = EditText(this)
        input.setText(Events.text(this))
        input.hint = "20.05.2027 ОГЭ по математике"
        input.minLines = 4
        input.gravity = Gravity.TOP
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(input)
        AlertDialog.Builder(this)
            .setTitle("События")
            .setMessage("Каждое событие с новой строки: дата и название, например 20.05.2027 ОГЭ по математике")
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                val bad = ArrayList<String>()
                val keep = ArrayList<String>()
                for (raw in input.text.toString().split("\n")) {
                    val line = raw.trim()
                    if (line.isEmpty()) continue
                    if (Events.valid(line)) keep.add(line) else bad.add(line)
                }
                Events.save(this, keep.joinToString("\n"))
                ScheduleWidget.refreshAll(this)
                val msg = if (bad.isEmpty()) "Сохранено" else "Не понял строки: " + bad.joinToString("; ")
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun styleAccents() {
        val current = Look.accentIndex(this)
        for (i in accentDots.indices) {
            val bg = GradientDrawable()
            bg.shape = GradientDrawable.OVAL
            bg.setColor(Look.accentAt(i))
            if (i == current) bg.setStroke(dp(3), 0xFFFFFFFF.toInt())
            accentDots[i].background = bg
            accentDots[i].text = if (i == current) "✓" else ""
        }
    }

    private fun styleChips() {
        val level = Glass.level(this)
        for (i in glassChips.indices) {
            val on = i == level
            val bg = GradientDrawable()
            bg.cornerRadius = dp(18).toFloat()
            bg.setColor(if (on) Look.accent(this) else 0x22FFFFFF)
            glassChips[i].background = bg
            glassChips[i].setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
        }
    }
}

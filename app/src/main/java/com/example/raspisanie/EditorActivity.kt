package com.example.raspisanie

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Экран «Изменить расписание»: уроки по дням и звонки. Сохраняется на телефоне. */
class EditorActivity : Activity() {

    private val dayFields = LinkedHashMap<Int, EditText>()
    private val bellFields = LinkedHashMap<String, EditText>()
    private val dayNames = arrayOf("", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = size
        tv.setTextColor(color)
        if (bold) tv.setTypeface(null, Typeface.BOLD)
        return tv
    }

    private fun field(text: String): EditText {
        val e = EditText(this)
        e.setText(text)
        e.setTextColor(0xFFFFFFFF.toInt())
        e.textSize = 15f
        e.gravity = Gravity.TOP
        e.minLines = 3
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        e.setPadding(dp(12), dp(10), dp(12), dp(10))
        val bg = GradientDrawable()
        bg.cornerRadius = dp(14).toFloat()
        bg.setColor(0x26FFFFFF)
        bg.setStroke(dp(1), 0x40FFFFFF)
        e.background = bg
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(14)
        e.layoutParams = lp
        return e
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

    private fun header(text: String): TextView {
        val t = label(text, 13f, 0xCCFFFFFF.toInt(), true)
        t.setPadding(0, dp(6), 0, dp(6))
        return t
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Look.apply(this)
        Schedule.use(this)

        val scroll = ScrollView(this)
        scroll.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF14161A.toInt(), 0xFF22262E.toInt())
        )
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(40), dp(16), dp(32))

        root.addView(label("Изменить расписание", 24f, 0xFFFFFFFF.toInt(), true))
        val hint = label(
            "Каждый урок с новой строки, по порядку. Кабинет пишите в скобках: Математика (43). " +
                "Если урок по группам: Английский язык (25/17). Звонки: 08:00-08:40.",
            12f, 0x99FFFFFF.toInt(), false
        )
        hint.setPadding(0, dp(8), 0, dp(16))
        root.addView(hint)

        root.addView(header("УРОКИ"))
        for (iso in 1..6) {
            root.addView(label(dayNames[iso], 14f, 0xFFFFFFFF.toInt(), true))
            val f = field(Schedule.daysText(iso))
            dayFields[iso] = f
            root.addView(f)
        }

        root.addView(header("ЗВОНКИ"))
        val bellTitles = arrayOf("Понедельник", "Вторник, среда, четверг", "Пятница", "Суббота")
        val bellKeys = arrayOf("mon", "mid", "fri", "sat")
        for (i in bellKeys.indices) {
            root.addView(label(bellTitles[i], 14f, 0xFFFFFFFF.toInt(), true))
            val f = field(Schedule.bellsText(bellKeys[i]))
            bellFields[bellKeys[i]] = f
            root.addView(f)
        }

        val saveBtn = button("Сохранить", true)
        saveBtn.setOnClickListener { save() }
        root.addView(saveBtn)

        val resetBtn = button("Вернуть исходное расписание", false)
        resetBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Вернуть исходное расписание?")
                .setMessage("Ваши изменения будут удалены.")
                .setPositiveButton("Вернуть") { _, _ ->
                    Schedule.reset(this)
                    ScheduleWidget.refreshAll(this)
                    recreate()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }
        root.addView(resetBtn)

        val backBtn = button("Назад", false)
        backBtn.setOnClickListener { finish() }
        root.addView(backBtn)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    private fun save() {
        val bellRegex = Regex("^(\\d{1,2}):(\\d{2})\\s*[-–—]\\s*(\\d{1,2}):(\\d{2})$")
        val bells = LinkedHashMap<String, String>()
        for ((key, f) in bellFields) {
            val out = ArrayList<String>()
            for (raw in f.text.toString().split("\n")) {
                val line = raw.trim()
                if (line.isEmpty()) continue
                val m = bellRegex.find(line)
                if (m == null) {
                    toast("Звонки: не понял строку «" + line + "». Нужно так: 08:00-08:40")
                    f.requestFocus()
                    return
                }
                val g = m.groupValues
                val sh = g[1].toInt()
                val sm = g[2].toInt()
                val eh = g[3].toInt()
                val em = g[4].toInt()
                if (sh > 23 || eh > 23 || sm > 59 || em > 59 || sh * 60 + sm >= eh * 60 + em) {
                    toast("Звонки: неверное время в строке «" + line + "»")
                    f.requestFocus()
                    return
                }
                out.add(String.format("%02d:%02d-%02d:%02d", sh, sm, eh, em))
            }
            if (out.isEmpty()) {
                toast("Звонки не должны быть пустыми")
                f.requestFocus()
                return
            }
            bells[key] = out.joinToString("\n")
        }

        val days = LinkedHashMap<Int, String>()
        val warnings = StringBuilder()
        for ((iso, f) in dayFields) {
            val lessons = f.text.toString().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            val count = (bells[Schedule.bellKey(iso)] ?: "").split("\n").size
            if (lessons.size > count) {
                warnings.append("\n" + dayNames[iso] + ": уроков больше, чем звонков (" + count + ")")
            }
            days[iso] = lessons.joinToString("\n")
        }

        Schedule.save(this, bells, days)
        ScheduleWidget.refreshAll(this)
        toast("Сохранено" + warnings.toString())
        finish()
    }
}

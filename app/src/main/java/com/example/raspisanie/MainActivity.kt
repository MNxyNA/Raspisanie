package com.example.raspisanie

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    private lateinit var list: LinearLayout
    private val tabs = ArrayList<TextView>()
    private val glassChips = ArrayList<TextView>()
    private var selected = 1

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = size
        tv.setTextColor(color)
        if (bold) tv.setTypeface(null, Typeface.BOLD)
        return tv
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Schedule.use(this)

        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val iso = if (dow == Calendar.SUNDAY) 7 else dow - 1
        selected = if (iso in 1..6) iso else 1

        val scroll = ScrollView(this)
        scroll.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF14161A.toInt(), 0xFF22262E.toInt())
        )
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(40), dp(16), dp(24))

        root.addView(label("Расписание", 26f, 0xFFFFFFFF.toInt(), true))

        val editBtn = label("✏️ Изменить расписание", 14f, 0xFF141416.toInt(), true)
        editBtn.gravity = Gravity.CENTER
        editBtn.setPadding(dp(16), dp(10), dp(16), dp(10))
        val editBg = GradientDrawable()
        editBg.cornerRadius = dp(18).toFloat()
        editBg.setColor(0xFFE8C77D.toInt())
        editBtn.background = editBg
        val editLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        editLp.topMargin = dp(10)
        editBtn.layoutParams = editLp
        editBtn.setOnClickListener { startActivity(Intent(this, EditorActivity::class.java)) }
        root.addView(editBtn)

        val tabRow = LinearLayout(this)
        tabRow.orientation = LinearLayout.HORIZONTAL
        val trLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        trLp.topMargin = dp(14)
        trLp.bottomMargin = dp(12)
        tabRow.layoutParams = trLp
        val names = arrayOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
        for (i in names.indices) {
            val tv = label(names[i], 15f, 0xFFFFFFFF.toInt(), true)
            tv.gravity = Gravity.CENTER
            tv.setPadding(0, dp(8), 0, dp(8))
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.rightMargin = dp(4)
            tv.layoutParams = lp
            tv.setOnClickListener {
                selected = i + 1
                render()
            }
            tabs.add(tv)
            tabRow.addView(tv)
        }
        root.addView(tabRow)

        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        root.addView(list)

        val glassTitle = label("Прозрачность виджета", 13f, 0x99FFFFFF.toInt(), false)
        glassTitle.setPadding(0, dp(16), 0, dp(8))
        root.addView(glassTitle)
        val glassRow = LinearLayout(this)
        glassRow.orientation = LinearLayout.HORIZONTAL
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
                render()
                ScheduleWidget.refreshAll(this)
            }
            glassChips.add(chip)
            glassRow.addView(chip)
        }
        root.addView(glassRow)

        val hint = label(
            "Виджет: удерживайте палец на пустом месте рабочего стола, выберите «Виджеты» → «Расписание». " +
                "Стрелки ‹ › в виджете листают дни, нажатие на дату переключает список уроков и «сегодня».",
            12f, 0x99FFFFFF.toInt(), false
        )
        hint.setPadding(0, dp(16), 0, 0)
        root.addView(hint)

        scroll.addView(root)
        setContentView(scroll)
        render()
        ScheduleWidget.refreshAll(this)
    }

    override fun onResume() {
        super.onResume()
        if (::list.isInitialized) render()
    }

    private fun render() {
        for (i in tabs.indices) {
            val on = (i + 1) == selected
            val bg = GradientDrawable()
            bg.cornerRadius = dp(18).toFloat()
            bg.setColor(if (on) 0xFFE8C77D.toInt() else 0x22FFFFFF)
            tabs[i].background = bg
            tabs[i].setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
        }
        val level = Glass.level(this)
        for (i in glassChips.indices) {
            val on = i == level
            val chipBg = GradientDrawable()
            chipBg.cornerRadius = dp(18).toFloat()
            chipBg.setColor(if (on) 0xFFE8C77D.toInt() else 0x22FFFFFF)
            glassChips[i].background = chipBg
            glassChips[i].setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
        }
        list.removeAllViews()
        val calNow = Calendar.getInstance()
        val nowMin = calNow.get(Calendar.HOUR_OF_DAY) * 60 + calNow.get(Calendar.MINUTE)
        val dowNow = calNow.get(Calendar.DAY_OF_WEEK)
        val todayIso = if (dowNow == Calendar.SUNDAY) 7 else dowNow - 1
        val dayLessons = Schedule.lessonsFor(selected)
        for ((idx, l) in dayLessons.withIndex()) {
            val th = themeFor(l.name)
            val card = LinearLayout(this)
            card.orientation = LinearLayout.HORIZONTAL
            card.gravity = Gravity.CENTER_VERTICAL
            card.setPadding(dp(14), dp(12), dp(14), dp(12))
            val glass = resources.getDrawable(Glass.bg(this, th.key), theme)
            if (selected == todayIso && nowMin >= l.start && nowMin < l.end) {
                val ring = GradientDrawable()
                ring.cornerRadius = dp(24).toFloat()
                ring.setStroke(dp(2), 0xFFE8C77D.toInt())
                ring.setColor(0)
                card.background = LayerDrawable(arrayOf(glass, ring))
            } else {
                card.background = glass
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(8)
            card.layoutParams = lp

            val emoji = label(th.emoji, 26f, 0xFFFFFFFF.toInt(), false)
            emoji.setPadding(0, 0, dp(12), 0)
            card.addView(emoji)

            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            col.addView(label(l.name, 16f, 0xFFFFFFFF.toInt(), true))
            if (l.room.isNotEmpty()) {
                col.addView(label("каб. " + l.room, 12f, 0xCCFFFFFF.toInt(), false))
            }
            card.addView(col)

            val time = String.format("%02d:%02d–%02d:%02d", l.start / 60, l.start % 60, l.end / 60, l.end % 60)
            card.addView(label(time, 13f, 0xFFFFFFFF.toInt(), true))
            list.addView(card)
            if (idx + 1 < dayLessons.size) {
                val nx = dayLessons[idx + 1]
                val br = label(
                    String.format(
                        "перемена %02d:%02d–%02d:%02d · %d мин",
                        l.end / 60, l.end % 60, nx.start / 60, nx.start % 60, nx.start - l.end
                    ),
                    12f, 0x99FFFFFF.toInt(), false
                )
                br.gravity = Gravity.CENTER
                br.setPadding(0, 0, 0, dp(8))
                list.addView(br)
            }
        }
    }
}

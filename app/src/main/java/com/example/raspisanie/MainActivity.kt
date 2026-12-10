package com.example.raspisanie

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.InputType
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.TextUtils
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    private lateinit var list: LinearLayout
    private lateinit var banner: TextView
    private lateinit var greeting: TextView
    private val tabs = ArrayList<TextView>()
    private var selected = 1
    private var lastShown = -1
    private val dayNames = arrayOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
    private lateinit var swipe: GestureDetector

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
        Look.apply(this)
        Schedule.use(this)

        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val iso = if (dow == Calendar.SUNDAY) 7 else dow - 1
        selected = if (iso in 1..6) iso else 1

        val scroll = ScrollView(this)
        scroll.background = Look.background(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(40), dp(16), dp(24))

        // Шапка: название и кнопка «Настройки»
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val title = label("Расписание", 26f, 0xFFFFFFFF.toInt(), true)
        title.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        header.addView(title)
        val gear = label("⚙", 22f, 0xFFFFFFFF.toInt(), false)
        gear.gravity = Gravity.CENTER
        val gearBg = GradientDrawable()
        gearBg.shape = GradientDrawable.OVAL
        gearBg.setColor(0x26FFFFFF)
        gear.background = gearBg
        gear.layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        gear.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        header.addView(gear)
        greeting = label("", 13f, 0xB3FFFFFF.toInt(), false)
        greeting.setPadding(0, 0, 0, dp(2))
        root.addView(greeting)
        root.addView(header)

        banner = label("", 13f, 0xB3FFFFFF.toInt(), false)
        banner.setPadding(0, dp(6), 0, 0)
        root.addView(banner)

        val tabRow = LinearLayout(this)
        tabRow.orientation = LinearLayout.HORIZONTAL
        val trLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        trLp.topMargin = dp(14)
        trLp.bottomMargin = dp(12)
        tabRow.layoutParams = trLp
        for (i in dayNames.indices) {
            val tv = label(dayNames[i], 15f, 0xFFFFFFFF.toInt(), true)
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

        val hint = label(
            "Нажмите на урок — домашнее задание. Удерживайте — замена урока на эту дату. Свайп влево или вправо — другой день.",
            12f, 0x99FFFFFF.toInt(), false
        )
        hint.setPadding(0, dp(8), 0, 0)
        root.addView(hint)

        scroll.addView(root)
        setContentView(scroll)
        swipe = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (Math.abs(dx) > dp(80) && Math.abs(dx) > Math.abs(dy) * 2) {
                    val target = if (dx < 0) selected + 1 else selected - 1
                    if (target in 1..6) {
                        selected = target
                        list.post { render() }
                    }
                }
                return false
            }
        })
        render()
        ScheduleWidget.refreshAll(this)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::swipe.isInitialized) swipe.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        if (::list.isInitialized) render()
    }

    private fun editHomework(l: Lesson) {
        val box = LinearLayout(this)
        box.setPadding(dp(20), dp(8), dp(20), 0)
        val input = EditText(this)
        input.setText(Homework.get(this, selected, l.n))
        input.hint = "Что задано?"
        input.minLines = 3
        input.gravity = Gravity.TOP
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(input)
        AlertDialog.Builder(this)
            .setTitle("ДЗ: " + l.name)
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                Homework.set(this, selected, l.n, input.text.toString())
                render()
                ScheduleWidget.refreshAll(this)
            }
            .setNeutralButton("Выполнено") { _, _ ->
                Homework.set(this, selected, l.n, "")
                render()
                ScheduleWidget.refreshAll(this)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /** Дата ближайшего дня недели с номером sel (сегодня, если совпадает). */
    private fun dateFor(sel: Int): Calendar {
        val c = Calendar.getInstance()
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val todayIso = if (dow == Calendar.SUNDAY) 7 else dow - 1
        c.add(Calendar.DAY_OF_YEAR, (sel - todayIso + 7) % 7)
        return c
    }

    private fun updateBanner() {
        val months = arrayOf(
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря"
        )
        val names = arrayOf("воскресенье", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота")
        val date = dateFor(selected)
        val parts = ArrayList<String>()
        parts.add(names[date.get(Calendar.DAY_OF_WEEK) - 1] + ", " + date.get(Calendar.DAY_OF_MONTH) + " " + months[date.get(Calendar.MONTH)])
        if (Schedule.isOff(date)) parts.add("уроков нет")

        val c = Calendar.getInstance()
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val todayIso = if (dow == Calendar.SUNDAY) 7 else dow - 1
        c.add(Calendar.DAY_OF_YEAR, 1 - todayIso)
        var total = 0
        for (i in 0..5) {
            total += Schedule.lessonsOn(c).size
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        parts.add("уроков на неделе: " + total)
        val ev = Events.next(this)
        if (ev != null) parts.add("📅 " + ev.title + ": " + Events.daysText(ev.days))

        val toOff = Schedule.daysToNextOff()
        if (toOff != null) {
            parts.add(if (toOff == 0) "сегодня каникулы" else "до каникул: " + toOff + " дн.")
        }
        val title = parts[0].replaceFirstChar { it.uppercase() }
        val rest = parts.drop(1).joinToString(" · ")
        val sb = SpannableStringBuilder(title)
        sb.setSpan(RelativeSizeSpan(1.55f), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.BOLD), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(ForegroundColorSpan(0xFFFFFFFF.toInt()), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (rest.isNotEmpty()) {
            sb.append("\n")
            sb.append(rest)
        }
        banner.text = sb
    }

    private fun editSub(l: Lesson, date: Calendar) {
        val box = LinearLayout(this)
        box.setPadding(dp(20), dp(8), dp(20), 0)
        val input = EditText(this)
        input.setText(if (l.room.isEmpty()) l.name else l.name + " (" + l.room + ")")
        input.hint = "Например: Алгебра (43)"
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        box.addView(input)
        AlertDialog.Builder(this)
            .setTitle("Замена " + date.get(Calendar.DAY_OF_MONTH) + "." + String.format("%02d", date.get(Calendar.MONTH) + 1))
            .setMessage("Действует только на эту дату.")
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                Schedule.setSub(this, date, l.n, input.text.toString())
                render()
                ScheduleWidget.refreshAll(this)
            }
            .setNeutralButton("Как обычно") { _, _ ->
                Schedule.setSub(this, date, l.n, null)
                render()
                ScheduleWidget.refreshAll(this)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateGreeting() {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val hello = when {
            h < 5 -> "Доброй ночи"
            h < 12 -> "Доброе утро"
            h < 18 -> "Добрый день"
            else -> "Добрый вечер"
        }
        greeting.text = hello + ", " + Look.userName(this) + " 👋"
    }

    private fun render() {
        val accent = Look.accent(this)
        updateGreeting()
        updateBanner()
        val calNow = Calendar.getInstance()
        val nowMin = calNow.get(Calendar.HOUR_OF_DAY) * 60 + calNow.get(Calendar.MINUTE)
        val dowNow = calNow.get(Calendar.DAY_OF_WEEK)
        val todayIso = if (dowNow == Calendar.SUNDAY) 7 else dowNow - 1

        for (i in tabs.indices) {
            val on = (i + 1) == selected
            val bg = GradientDrawable()
            bg.cornerRadius = dp(18).toFloat()
            bg.setColor(if (on) accent else 0x22FFFFFF)
            // Сегодняшний день, если он не выбран, обведён цветом акцента.
            if (!on && (i + 1) == todayIso) bg.setStroke(dp(1), accent)
            tabs[i].background = bg
            tabs[i].setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
            val dn = dayNames[i]
            val tabText = SpannableString(dn + "\n" + dateFor(i + 1).get(Calendar.DAY_OF_MONTH))
            tabText.setSpan(RelativeSizeSpan(0.8f), dn.length + 1, tabText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            tabs[i].text = tabText
        }

        // Плавное появление карточек — только при смене дня, а не при каждом обновлении.
        val animate = lastShown != selected
        lastShown = selected

        list.removeAllViews()
        val date = dateFor(selected)
        val dayLessons = Schedule.lessonsOn(date)

        if (dayLessons.isEmpty()) {
            val empty = label("🎉\nУроков нет", 18f, 0xB3FFFFFF.toInt(), true)
            empty.gravity = Gravity.CENTER
            empty.setPadding(0, dp(40), 0, dp(40))
            list.addView(empty)
        }

        for ((idx, l) in dayLessons.withIndex()) {
            val th = themeFor(l.name)
            val isCurrent = selected == todayIso && nowMin >= l.start && nowMin < l.end
            val isPast = selected == todayIso && nowMin >= l.end

            val card = LinearLayout(this)
            card.orientation = LinearLayout.HORIZONTAL
            card.gravity = Gravity.CENTER_VERTICAL
            card.setPadding(dp(14), dp(12), dp(14), dp(12))
            val glass = resources.getDrawable(Glass.bg(this, th.key), theme)
            if (isCurrent) {
                val ring = GradientDrawable()
                ring.cornerRadius = dp(24).toFloat()
                ring.setStroke(dp(2), accent)
                ring.setColor(0)
                card.background = LayerDrawable(arrayOf(glass, ring))
            } else {
                card.background = glass
            }
            // Нажатие даёт световую волну.
            val mask = GradientDrawable()
            mask.cornerRadius = dp(24).toFloat()
            mask.setColor(0xFF000000.toInt())
            card.foreground = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, mask)

            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(8)
            card.layoutParams = lp
            card.setOnClickListener { editHomework(l) }
            card.setOnLongClickListener {
                editSub(l, date)
                true
            }

            // Значок предмета в «стеклянной» плашке.
            val badge = LinearLayout(this)
            badge.gravity = Gravity.CENTER
            badge.background = resources.getDrawable(R.drawable.badge_bg, theme)
            val badgeLp = LinearLayout.LayoutParams(dp(46), dp(46))
            badgeLp.rightMargin = dp(12)
            badge.layoutParams = badgeLp
            badge.addView(label(th.emoji, 24f, 0xFFFFFFFF.toInt(), false))
            card.addView(badge)

            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (isCurrent) {
                col.addView(label("● СЕЙЧАС · №" + l.n, 10f, accent, true))
            }
            col.addView(label(l.name, 16f, 0xFFFFFFFF.toInt(), true))
            if (l.room.isNotEmpty()) {
                col.addView(label("каб. " + l.room.replace("/", ", "), 12f, 0xCCFFFFFF.toInt(), false))
            }
            val hw = Homework.get(this, selected, l.n)
            if (hw.isNotEmpty()) {
                val hwView = label("📝 " + hw, 12f, accent, false)
                hwView.maxLines = 2
                hwView.ellipsize = TextUtils.TruncateAt.END
                hwView.setPadding(0, dp(4), 0, 0)
                col.addView(hwView)
            }
            if (isCurrent) {
                // Тонкая полоска: сколько урока уже прошло.
                val total = (l.end - l.start).coerceAtLeast(1)
                val passed = (nowMin - l.start).coerceIn(0, total)
                val bar = LinearLayout(this)
                bar.orientation = LinearLayout.HORIZONTAL
                val track = GradientDrawable()
                track.cornerRadius = dp(2).toFloat()
                track.setColor(0x33FFFFFF)
                bar.background = track
                val barLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3))
                barLp.topMargin = dp(8)
                bar.layoutParams = barLp
                val fill = View(this)
                val fillBg = GradientDrawable()
                fillBg.cornerRadius = dp(2).toFloat()
                fillBg.setColor(accent)
                fill.background = fillBg
                fill.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, passed.toFloat())
                val rest = View(this)
                rest.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (total - passed).toFloat())
                bar.addView(fill)
                bar.addView(rest)
                col.addView(bar)
            }
            card.addView(col)

            // Время: начало крупно, конец мельче.
            val timeCol = LinearLayout(this)
            timeCol.orientation = LinearLayout.VERTICAL
            timeCol.gravity = Gravity.END
            timeCol.setPadding(dp(8), 0, 0, 0)
            timeCol.addView(label(String.format("%02d:%02d", l.start / 60, l.start % 60), 15f, 0xFFFFFFFF.toInt(), true))
            timeCol.addView(label(String.format("%02d:%02d", l.end / 60, l.end % 60), 12f, 0x99FFFFFF.toInt(), false))
            card.addView(timeCol)

            val targetAlpha = if (isPast) 0.55f else 1f
            if (animate) {
                card.alpha = 0f
                card.translationY = dp(14).toFloat()
                card.animate()
                    .alpha(targetAlpha)
                    .translationY(0f)
                    .setStartDelay(idx * 45L)
                    .setDuration(240L)
                    .start()
            } else {
                card.alpha = targetAlpha
            }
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

package com.example.raspisanie

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, build(context, heightOf(appWidgetManager, id)))
        }
        scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        appWidgetManager.updateAppWidget(appWidgetId, build(context, heightOf(appWidgetManager, appWidgetId)))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV -> {
                move(context, -1)
                refreshAll(context)
            }
            ACTION_NEXT -> {
                move(context, 1)
                refreshAll(context)
            }
            ACTION_TOGGLE -> {
                toggle(context)
                refreshAll(context)
            }
            ACTION_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> refreshAll(context)
        }
    }

    override fun onEnabled(context: Context) {
        scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(tickIntent(context))
        am.cancel(actionIntent(context, ACTION_TICK, 4))
    }

    private class Slot(val offset: Int, val l: Lesson)
    private class State(val offset: Int, val listMode: Boolean)

    companion object {
        const val ACTION_TICK = "com.example.raspisanie.TICK"
        const val ACTION_PREV = "com.example.raspisanie.PREV"
        const val ACTION_NEXT = "com.example.raspisanie.NEXT"
        const val ACTION_TOGGLE = "com.example.raspisanie.TOGGLE"

        private val DAY_ACC = arrayOf("воскресенье", "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу")
        private val DAYS_SHORT = arrayOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
        private val MONTHS = arrayOf(
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря"
        )
        private val GOLD = 0xFFE8C77D.toInt()
        private val SOFT = 0xB3FFFFFF.toInt()

        // ---------- состояние (какой день листаем) ----------

        private fun prefs(context: Context) = context.getSharedPreferences("state", Context.MODE_PRIVATE)

        private fun todayKey(cal: Calendar): Int =
            cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)

        private fun readState(context: Context): State {
            val p = prefs(context)
            val t = todayKey(Calendar.getInstance())
            if (p.getInt("date", 0) != t) {
                p.edit().putInt("date", t).putInt("offset", 0).putBoolean("list", false).apply()
                return State(0, false)
            }
            return State(p.getInt("offset", 0), p.getBoolean("list", false))
        }

        private fun writeState(context: Context, offset: Int, listMode: Boolean) {
            prefs(context).edit()
                .putInt("date", todayKey(Calendar.getInstance()))
                .putInt("offset", offset)
                .putBoolean("list", listMode)
                .apply()
        }

        private fun isoAt(offset: Int): Int {
            val d = Calendar.getInstance()
            d.add(Calendar.DAY_OF_YEAR, offset)
            return isoOf(d)
        }

        private fun move(context: Context, dir: Int) {
            var o = readState(context).offset
            var guard = 0
            do {
                o += dir
                guard++
            } while (isoAt(o) == 7 && guard < 3)
            if (o > 30) o = 30
            if (o < -30) o = -30
            writeState(context, o, false)
        }

        private fun toggle(context: Context) {
            val s = readState(context)
            if (s.offset != 0) writeState(context, 0, false) else writeState(context, 0, !s.listMode)
        }

        // ---------- обновление ----------

        private fun heightOf(mgr: AppWidgetManager, id: Int): Int {
            val h = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            return if (h > 0) h else 150
        }

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                mgr.updateAppWidget(id, build(context, heightOf(mgr, id)))
            }
            scheduleNext(context)
        }

        private fun actionIntent(context: Context, action: String, code: Int): PendingIntent {
            val i = Intent(context, ScheduleWidget::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun tickIntent(context: Context): PendingIntent = actionIntent(context, ACTION_TICK, 0)

        /** Ближайший момент, когда меняется состояние: начало или конец урока (в мс). */
        private fun nextBoundaryMillis(): Long? {
            val cal = Calendar.getInstance()
            val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            for (offset in 0..8) {
                val d = cal.clone() as Calendar
                d.add(Calendar.DAY_OF_YEAR, offset)
                var best = -1
                for (l in Schedule.lessonsOn(d)) {
                    for (t in intArrayOf(l.start, l.end)) {
                        if ((offset > 0 || t > now) && (best < 0 || t < best)) best = t
                    }
                }
                if (best >= 0) {
                    d.set(Calendar.HOUR_OF_DAY, best / 60)
                    d.set(Calendar.MINUTE, best % 60)
                    d.set(Calendar.SECOND, 0)
                    d.set(Calendar.MILLISECOND, 0)
                    // +1 с: чтобы будильник не сработал на миллисекунды раньше границы и виджет не остался со старой минутой.
                    return d.timeInMillis + 1000L
                }
            }
            return null
        }

        private fun scheduleNext(context: Context) {
            Schedule.use(context)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            // 1) Каждую минуту: обычное обновление.
            val next = (System.currentTimeMillis() / 60000 + 1) * 60000
            am.setAndAllowWhileIdle(AlarmManager.RTC, next, tickIntent(context))
            // 2) Точно в момент начала/конца урока: чтобы отсчёт не уходил в минус.
            val boundary = nextBoundaryMillis()
            if (boundary != null) {
                val pi = actionIntent(context, ACTION_TICK, 4)
                val exactOk = if (Build.VERSION.SDK_INT >= 31) am.canScheduleExactAlarms() else true
                if (exactOk) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, boundary, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, boundary, pi)
                }
            }
        }

        // ---------- вспомогательное ----------

        private fun isoOf(cal: Calendar): Int {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            return if (dow == Calendar.SUNDAY) 7 else dow - 1
        }

        private fun hm(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

        private fun mins(n: Int): String =
            if (n >= 60) "${n / 60} ч ${n % 60} мин" else "$n мин"

        private fun roomPart(l: Lesson): String = if (l.room.isEmpty()) "" else " · каб. " + l.room.replace("/", ", ")

        // ---------- сборка виджета ----------

        private fun build(context: Context, heightDp: Int): RemoteViews {
            Schedule.use(context)
            val cal = Calendar.getInstance()
            val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val state = readState(context)
            val views = RemoteViews(context.packageName, R.layout.widget)
            // Лаунчер переиспользует старый вид виджета, поэтому прошлые строки нужно убрать,
            // иначе они копятся и показывают устаревшие данные.
            views.removeAllViews(R.id.panel)
            views.removeAllViews(R.id.list)

            val shown = cal.clone() as Calendar
            shown.add(Calendar.DAY_OF_YEAR, state.offset)
            var title = DAYS_SHORT[isoOf(shown) % 7] + ", " + shown.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[shown.get(Calendar.MONTH)]
            title += when (state.offset) {
                0 -> " · сегодня"
                1 -> " · завтра"
                -1 -> " · вчера"
                else -> ""
            }
            views.setTextViewText(R.id.nav_title, title)
            views.setOnClickPendingIntent(R.id.nav_prev, actionIntent(context, ACTION_PREV, 1))
            views.setOnClickPendingIntent(R.id.nav_next, actionIntent(context, ACTION_NEXT, 2))
            views.setOnClickPendingIntent(R.id.nav_title, actionIntent(context, ACTION_TOGGLE, 3))

            if (state.offset != 0 || state.listMode) {
                fillList(context, views, shown, state.offset, now, heightDp)
            } else {
                fillLive(context, views, cal, now, heightDp)
            }
            applyLook(context, views)
            return views
        }

        /** Список уроков выбранного дня. Если не хватает места, показываются ближайшие уроки. */
        private fun fillList(context: Context, views: RemoteViews, day: Calendar, offset: Int, now: Int, heightDp: Int) {
            views.setViewVisibility(R.id.live, View.GONE)
            views.setViewVisibility(R.id.list, View.VISIBLE)
            val lessons = Schedule.lessonsOn(day)
            val cur = if (offset == 0) lessons.firstOrNull { now >= it.start && now < it.end } else null
            if (cur != null) views.setInt(R.id.root, "setBackgroundResource", Glass.bg(context, themeFor(cur.name).key))

            if (lessons.isEmpty()) {
                val row = RemoteViews(context.packageName, R.layout.list_row)
                row.setTextViewText(R.id.lemoji, "🎉")
                row.setTextViewText(R.id.lname, if (Schedule.isOff(day)) "Каникулы · уроков нет" else "Уроков нет")
                row.setTextViewText(R.id.ltime, "")
                row.setViewVisibility(R.id.lbreak, View.GONE)
                views.addView(R.id.list, row)
                return
            }

            val cap = ((heightDp - 62) / 30).coerceAtLeast(2)
            var visible = lessons
            if (lessons.size > cap) {
                var first = if (offset == 0) lessons.indexOfFirst { now < it.end } else 0
                if (first < 0) first = 0
                val startIdx = first.coerceAtMost(lessons.size - cap)
                visible = lessons.subList(startIdx, startIdx + cap)
            }

            for (l in visible) {
                val th = themeFor(l.name)
                val row = RemoteViews(context.packageName, R.layout.list_row)
                row.setTextViewText(R.id.lemoji, th.emoji)
                row.setTextViewText(R.id.lname, l.name + (if (Homework.has(context, isoOf(day), l.n)) " 📝" else "") + roomPart(l))
                row.setTextViewText(R.id.ltime, hm(l.start) + "–" + hm(l.end))
                val lf = Look.textScale(context)
                row.setTextViewTextSize(R.id.lname, TypedValue.COMPLEX_UNIT_SP, 13f * lf)
                row.setTextViewTextSize(R.id.ltime, TypedValue.COMPLEX_UNIT_SP, 11f * lf)
                val after = lessons.firstOrNull { it.n == l.n + 1 }
                if (after != null) {
                    row.setTextViewText(R.id.lbreak, "перемена " + (after.start - l.end) + " мин")
                } else {
                    row.setViewVisibility(R.id.lbreak, View.GONE)
                }
                if (cur != null && cur.n == l.n) {
                    row.setInt(R.id.lrow, "setBackgroundResource", rowCurrentRes(context))
                }
                if (offset == 0 && now >= l.end) {
                    row.setTextColor(R.id.lname, 0x66FFFFFF)
                    row.setTextColor(R.id.ltime, 0x44FFFFFF)
                    row.setTextColor(R.id.lbreak, 0x33FFFFFF)
                }
                views.addView(R.id.list, row)
            }
        }

        /** «Живой» режим: слева текущий урок или перемена (с отсчётом), справа — что будет дальше. */
        private fun fillLive(context: Context, views: RemoteViews, cal: Calendar, now: Int, heightDp: Int) {
            views.setViewVisibility(R.id.live, View.VISIBLE)
            views.setViewVisibility(R.id.list, View.GONE)
            views.setTextViewTextSize(R.id.title, TypedValue.COMPLEX_UNIT_SP, 16f)

            val slots = ArrayList<Slot>()
            val todayIso = isoOf(cal)
            for (offset in 0..7) {
                val d = cal.clone() as Calendar
                d.add(Calendar.DAY_OF_YEAR, offset)
                for (l in Schedule.lessonsOn(d)) slots.add(Slot(offset, l))
            }

            val curIdx = slots.indexOfFirst { it.offset == 0 && now >= it.l.start && now < it.l.end }
            val nextIdx = slots.indexOfFirst { it.offset > 0 || now < it.l.start }
            val cur = if (curIdx >= 0) slots[curIdx] else null
            val next = if (nextIdx >= 0) slots[nextIdx] else null

            if (cur == null && next == null) {
                views.setTextViewText(R.id.top_label, "")
                views.setTextViewText(R.id.emoji, "🎉")
                views.setTextViewText(R.id.title, "Уроков больше нет")
                views.setViewVisibility(R.id.room, View.GONE)
                views.setTextViewText(R.id.time, "")
                views.setTextViewText(R.id.break_info, "")
                views.setTextViewText(R.id.when_, "Отдыхай!")
                views.setViewVisibility(R.id.countdown, View.GONE)
                setProgress(context, views, 0)
                return
            }

            // Перемена: сегодня, предыдущий урок уже закончился, следующий ещё не начался.
            val prev = if (cur == null && next != null && next.offset == 0)
                slots.firstOrNull { it.offset == 0 && it.l.n == next.l.n - 1 } else null
            val onBreak = prev != null && now >= prev.l.end
            val secNow = now * 60 + cal.get(Calendar.SECOND)

            // ---------- левая часть ----------
            if (cur != null) {
                val th = themeFor(cur.l.name)
                views.setInt(R.id.root, "setBackgroundResource", Glass.bg(context, th.key))
                views.setTextViewText(R.id.top_label, "СЕЙЧАС · №" + cur.l.n)
                views.setTextViewText(R.id.emoji, th.emoji)
                views.setTextViewText(R.id.title, cur.l.name + (if (Homework.has(context, isoAt(cur.offset), cur.l.n)) " 📝" else ""))
                val rp = placeRoom(views, cur.l)
                views.setTextViewText(R.id.time, hm(cur.l.start) + " – " + hm(cur.l.end))
                val afterCur = slots.firstOrNull { it.offset == 0 && it.l.n == cur.l.n + 1 }
                views.setTextViewText(
                    R.id.break_info,
                    if (afterCur != null) {
                        if (rp.isEmpty()) {
                            "перемена " + hm(cur.l.end) + "–" + hm(afterCur.l.start) + " · " + (afterCur.l.start - cur.l.end) + " мин"
                        } else {
                            rp + "перемена " + (afterCur.l.start - cur.l.end) + " мин"
                        }
                    } else {
                        rp + (if (rp.isEmpty()) "последний урок дня" else "последний урок")
                    }
                )
                setCountdown(views, cal, now, cur.l.end, "до конца")
                val total = ((cur.l.end - cur.l.start) * 60).coerceAtLeast(1)
                val passed = (secNow - cur.l.start * 60).coerceIn(0, total)
                setProgress(context, views, passed * 100 / total)
            } else if (onBreak && prev != null && next != null) {
                val th = themeFor(next.l.name)
                views.setInt(R.id.root, "setBackgroundResource", Glass.bg(context, th.key))
                views.setTextViewText(R.id.top_label, "ПЕРЕМЕНА")
                views.setTextViewText(R.id.emoji, "☕")
                views.setTextViewText(R.id.title, "Перемена")
                views.setViewVisibility(R.id.room, View.GONE)
                views.setTextViewText(R.id.time, hm(prev.l.end) + " – " + hm(next.l.start))
                views.setTextViewText(R.id.break_info, "дальше: " + th.short + roomPart(next.l))
                setCountdown(views, cal, now, next.l.start, "до урока")
                val total = ((next.l.start - prev.l.end) * 60).coerceAtLeast(1)
                val passed = (secNow - prev.l.end * 60).coerceIn(0, total)
                setProgress(context, views, passed * 100 / total)
            } else if (next != null && next.offset > 0) {
                // Сегодняшние уроки закончились (или их не было): итог дня и мелко ближайший урок.
                val th = themeFor(next.l.name)
                views.setInt(R.id.root, "setBackgroundResource", Glass.bg(context, th.key))
                views.setTextViewText(R.id.top_label, "СЕГОДНЯ")
                views.setTextViewText(R.id.emoji, "🎉")
                views.setTextViewText(
                    R.id.title,
                    if (Schedule.isOff(cal)) "Сегодня каникулы" else if (Schedule.lessonsOn(cal).isEmpty()) "Сегодня уроков нет" else "Уроки закончились"
                )
                views.setViewVisibility(R.id.room, View.GONE)
                val dayName = if (next.offset == 1) "Завтра" else DAYS_SHORT[(todayIso + next.offset) % 7]
                views.setTextViewText(R.id.time, dayName + " · " + hm(next.l.start))
                views.setTextViewText(R.id.break_info, th.short + roomPart(next.l))
                views.setTextViewText(R.id.when_, "")
                views.setViewVisibility(R.id.countdown, View.GONE)
                setProgress(context, views, 100)
            } else if (next != null) {
                // Уроки ещё не начались (или сегодня их нет): показываем ближайший урок.
                val th = themeFor(next.l.name)
                views.setInt(R.id.root, "setBackgroundResource", Glass.bg(context, th.key))
                views.setTextViewText(R.id.top_label, "СЛЕДУЮЩИЙ УРОК · №" + next.l.n)
                views.setTextViewText(R.id.emoji, th.emoji)
                views.setTextViewText(R.id.title, next.l.name + (if (Homework.has(context, isoAt(next.offset), next.l.n)) " 📝" else ""))
                val rp = placeRoom(views, next.l)
                views.setTextViewText(R.id.time, hm(next.l.start) + " – " + hm(next.l.end))
                val afterNext = slots.firstOrNull { it.offset == next.offset && it.l.n == next.l.n + 1 }
                views.setTextViewText(
                    R.id.break_info,
                    if (afterNext != null) {
                        if (rp.isEmpty()) {
                            "перемена " + hm(next.l.end) + "–" + hm(afterNext.l.start) + " · " + (afterNext.l.start - next.l.end) + " мин"
                        } else {
                            rp + "перемена " + (afterNext.l.start - next.l.end) + " мин"
                        }
                    } else {
                        rp + (if (rp.isEmpty()) "последний урок дня" else "последний урок")
                    }
                )
                if (next.offset == 0) {
                    setCountdown(views, cal, now, next.l.start, "через")
                } else {
                    views.setViewVisibility(R.id.countdown, View.GONE)
                    views.setTextViewText(R.id.when_, if (next.offset == 1) "Завтра" else "В " + DAY_ACC[(todayIso + next.offset) % 7])
                }
                setProgress(context, views, 0)
            }

            // ---------- правая панель: что будет дальше ----------
            // Справа только уроки того же дня, который показан слева (сегодня — только сегодняшние).
            if (cur == null && !onBreak && next != null && next.offset > 0) {
                addLabel(context, views, "ДАЛЬШЕ", SOFT)
                addRow(context, views, "Уроков больше нет", "отдыхай", SOFT)
                addEvent(context, views, heightDp, 1)
                return
            }
            val focusOffset = if (cur != null || onBreak) 0 else (next?.offset ?: 0)
            val upcoming: List<Slot> = when {
                cur != null -> slots.drop(curIdx + 1)
                onBreak -> slots.drop(nextIdx)
                else -> slots.drop(nextIdx + 1)
            }.filter { it.offset == focusOffset }
            val n = ((heightDp - 84 - 14) / 32).coerceIn(1, 4)
            if (upcoming.isEmpty()) {
                addLabel(context, views, "ДАЛЬШЕ", SOFT)
                addRow(context, views, "Это последний урок", if (focusOffset == 0) "на сегодня" else "в этот день", SOFT)
                addEvent(context, views, heightDp, 1)
                return
            }
            val label = when (focusOffset) {
                0 -> "ДАЛЬШЕ"
                1 -> "ЗАВТРА"
                else -> "В " + DAY_ACC[(todayIso + focusOffset) % 7].uppercase()
            }
            addLabel(context, views, label, SOFT)
            for (s in upcoming.take(n)) {
                val t = themeFor(s.l.name)
                addRow(context, views, t.emoji + " " + t.short, hm(s.l.start) + roomPart(s.l), SOFT)
            }
            addEvent(context, views, heightDp, minOf(upcoming.size, n))
        }

        /** Ближайшее событие (ОГЭ, контрольная...), если в панели хватает места. */
        private fun addEvent(context: Context, views: RemoteViews, heightDp: Int, rowsShown: Int) {
            val ev = Events.next(context) ?: return
            val used = 14 + 32 * rowsShown
            if (heightDp - 84 - used < 46) return
            addLabel(context, views, "СОБЫТИЕ", SOFT)
            addRow(context, views, "📅 " + ev.title, Events.daysText(ev.days), SOFT)
        }

        private val PROGRESS_IDS = intArrayOf(R.id.progress_0, R.id.progress_1, R.id.progress_2, R.id.progress_3, R.id.progress_4,
            R.id.progress_5, R.id.progress_6, R.id.progress_7
        )

        /** Полоска прогресса дня цвета акцента (или скрыта, если выключена в настройках). */
        private fun setProgress(context: Context, views: RemoteViews, value: Int) {
            val idx = Look.accentIndex(context).coerceIn(0, PROGRESS_IDS.size - 1)
            val show = Look.showProgress(context)
            for (i in PROGRESS_IDS.indices) {
                views.setViewVisibility(PROGRESS_IDS[i], if (show && i == idx) View.VISIBLE else View.GONE)
            }
            if (show) views.setProgressBar(PROGRESS_IDS[idx], 100, value, false)
        }

        private fun rowCurrentRes(context: Context): Int {
            val id = context.resources.getIdentifier("row_current_" + Look.accentIndex(context), "drawable", context.packageName)
            return if (id != 0) id else R.drawable.row_current
        }

        /** Цвет акцента и размер текста — по настройкам. */
        private fun applyLook(context: Context, views: RemoteViews) {
            val accent = Look.accent(context)
            val f = Look.textScale(context)
            views.setTextColor(R.id.when_, accent)
            views.setTextColor(R.id.countdown, accent)
            views.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_SP, 22f * f)
            views.setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, 17f * f)
            views.setTextViewTextSize(R.id.when_, TypedValue.COMPLEX_UNIT_SP, 12f * f)
            views.setTextViewTextSize(R.id.break_info, TypedValue.COMPLEX_UNIT_SP, 11f * f)
            views.setTextViewTextSize(R.id.nav_title, TypedValue.COMPLEX_UNIT_SP, 13f * f)
        }

        /**
         * Кабинет: у длинных названий (например, «Вероятность и статистика») шрифт меньше,
         * а кабинет уходит в нижнюю строку, чтобы всё помещалось по высоте. Возвращает префикс для нижней строки.
         */
        private fun placeRoom(views: RemoteViews, l: Lesson): String {
            val long = l.name.length > 14
            views.setTextViewTextSize(R.id.title, TypedValue.COMPLEX_UNIT_SP, if (long) 14f else 16f)
            if (l.room.isEmpty()) {
                views.setViewVisibility(R.id.room, View.GONE)
                return ""
            }
            val text = "каб. " + l.room.replace("/", ", ")
            if (long) {
                views.setViewVisibility(R.id.room, View.GONE)
                return text + " · "
            }
            views.setViewVisibility(R.id.room, View.VISIBLE)
            views.setTextViewText(R.id.room, text)
            return ""
        }

        /** Обратный отсчёт: тикает по секундам сам, даже если обновление виджета задержится. */
        private fun setCountdown(views: RemoteViews, cal: Calendar, now: Int, targetMin: Int, label: String) {
            val secNow = now * 60 + cal.get(Calendar.SECOND)
            val ms = ((targetMin * 60 - secNow) * 1000L - cal.get(Calendar.MILLISECOND)).coerceAtLeast(0L)
            views.setTextViewText(R.id.when_, label)
            views.setViewVisibility(R.id.countdown, View.VISIBLE)
            views.setChronometerCountDown(R.id.countdown, true)
            views.setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + ms, null, true)
        }

        private fun addLabel(context: Context, views: RemoteViews, text: String, color: Int) {
            val r = RemoteViews(context.packageName, R.layout.panel_label)
            r.setTextViewText(R.id.lbl, text)
            r.setTextColor(R.id.lbl, color)
            views.addView(R.id.panel, r)
        }

        private fun addRow(context: Context, views: RemoteViews, name: String, info: String, color: Int) {
            val r = RemoteViews(context.packageName, R.layout.panel_row)
            r.setTextViewText(R.id.pn, name)
            val pf = Look.textScale(context)
            r.setTextViewTextSize(R.id.pn, TypedValue.COMPLEX_UNIT_SP, 11f * pf)
            r.setTextViewTextSize(R.id.pt, TypedValue.COMPLEX_UNIT_SP, 10f * pf)
            r.setTextViewText(R.id.pt, info)
            r.setTextColor(R.id.pt, color)
            views.addView(R.id.panel, r)
        }
    }
}

package np.com.patro.offline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import np.com.patro.offline.R
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.OfficialCalendarRepository
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.ui.MainActivity

private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

private fun Context.launchDate(date: BsDate, panchang: Boolean = false): PendingIntent {
    val target = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        action = if (panchang) MainActivity.WIDGET_PANCHANG else MainActivity.WIDGET_CALENDAR
        putExtra(MainActivity.WIDGET_DATE, intArrayOf(date.year, date.month, date.day))
    }
    return PendingIntent.getActivity(this, MonthGrid.index(date) * 40 + date.day, target, FLAGS)
}

abstract class CalendarWidget : AppWidgetProvider() {
    abstract fun render(context: Context, id: Int): RemoteViews

    final override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, render(context, id))
        AlarmScheduler.scheduleDailyWidgetRefresh(context)
    }

    companion object {
        fun refresh(context: Context, manager: AppWidgetManager) {
            for (widget in listOf(MiniWidgetProvider(), DailyWidgetProvider(), AgendaWidgetProvider(), MonthWidgetProvider())) {
                val ids = manager.getAppWidgetIds(ComponentName(context, widget.javaClass))
                for (id in ids) manager.updateAppWidget(id, widget.render(context, id))
            }
        }
    }
}

private fun dayCard(context: Context, detailed: Boolean): RemoteViews {
    val prefs = AppPreferences(context)
    val np = prefs.isNepaliLanguage
    val date = BsCalendarEngine.todayBsInNepal()
    val p = PanchangEngine.calculateForDate(date, PanchangEngine.getCityById(prefs.selectedCityId), np)
    val tithi = if (np) "${p.pakshaNp} ${p.tithiNameNp}" else "${p.pakshaEn} ${p.tithiNameEn}"
    val layout = if (detailed) R.layout.widget_daily else R.layout.widget_mini
    val views = RemoteViews(context.packageName, layout)
    fun line(id: Int, text: String) = views.setTextViewText(id, text)
    views.setOnClickPendingIntent(R.id.widget_root, context.launchDate(date, true))
    val bs = NepaliNumerals.formatBsDate(date, np)
    if (!detailed) {
        line(R.id.widget_bs_day, bs.substringBefore(' '))
        line(R.id.widget_bs_month_year, bs.substringAfter(' '))
        line(R.id.widget_tithi_line, tithi)
        return views
    }
    val weekday = if (np) NepaliNumerals.WEEKDAYS_NP[p.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[p.weekdayIndex]
    line(R.id.widget_bs_month_year, "$bs • $weekday")
    val ad = p.adDate
    val shortDate = "${ad.day} ${NepaliNumerals.AD_MONTHS_SHORT_EN[ad.month - 1]} ${ad.year}"
    line(R.id.widget_weekday_ad, "$shortDate • ${if (np) p.city.nameNp else p.city.nameEn}")
    line(R.id.widget_tithi_line, "${if (np) p.lunarMonthNp else p.lunarMonthEn} $tithi")
    line(R.id.widget_end, if (np) "तिथि समाप्ति  ${p.tithiEndTime}" else "Tithi ends  ${p.tithiEndTime}")
    line(R.id.widget_star, if (np) "नक्षत्र  ${p.nakshatraNameNp} • ${p.nakshatraEndTime}" else "Nakshatra  ${p.nakshatraNameEn} • ${p.nakshatraEndTime}")
    line(R.id.widget_yoga, if (np) "योग  ${p.yogaNameNp}   •   करण  ${p.karanaNameNp}" else "Yoga  ${p.yogaNameEn}   •   Karana  ${p.karanaNameEn}")
    line(R.id.widget_moon, if (np) "चन्द्र राशि  ${p.chandraRashiNp}" else "Moon sign  ${p.chandraRashiEn}")
    line(R.id.widget_sun, if (np) "सूर्योदय ${p.sunriseTime}   •   सूर्यास्त ${p.sunsetTime}" else "Sunrise ${p.sunriseTime}   •   Sunset ${p.sunsetTime}")
    return views
}

class MiniWidgetProvider : CalendarWidget() {
    override fun render(context: Context, id: Int) = dayCard(context, false)
}

class DailyWidgetProvider : CalendarWidget() {
    override fun render(context: Context, id: Int) = dayCard(context, true)
}

class AgendaWidgetProvider : CalendarWidget() {
    override fun render(context: Context, id: Int): RemoteViews {
        val np = AppPreferences(context).isNepaliLanguage
        val today = BsCalendarEngine.todayAdInNepal()
        val entries = OfficialCalendarRepository(context).getUpcomingHolidaysAndFestivals(today, 180).take(3)
        val views = RemoteViews(context.packageName, R.layout.widget_agenda)
        views.setTextViewText(R.id.widget_heading, if (np) "आगामी चाडपर्व र बिदा" else "Festivals & holidays")
        views.setOnClickPendingIntent(R.id.widget_root, context.launchDate(BsCalendarEngine.adToBs(today)))
        listOf(R.id.widget_first, R.id.widget_second, R.id.widget_third).forEachIndexed { i, row ->
            val item = entries.getOrNull(i)
            if (item == null) {
                views.setTextViewText(row, if (i > 0) "" else if (np) "विवरण उपलब्ध छैन" else "No upcoming dates")
                views.setOnClickPendingIntent(row, null)
            } else {
                val date = NepaliNumerals.formatBsDate(item.bsDate, np).substringBeforeLast(' ')
                val title = if (np) item.entry.titleNp else item.entry.titleEn
                views.setTextViewText(row, "$date   •   $title")
                views.setOnClickPendingIntent(row, context.launchDate(item.bsDate))
            }
        }
        return views
    }
}

class MonthWidgetProvider : CalendarWidget() {
    private fun prefs(context: Context) = context.getSharedPreferences("widget_months", Context.MODE_PRIVATE)

    private fun selected(context: Context, id: Int, today: BsDate): Int {
        val current = MonthGrid.index(today)
        val store = prefs(context)
        return if (store.getInt("anchor$id", -1) == current) store.getInt("month$id", current) else current
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { edit.remove("anchor$it").remove("month$it") }
        edit.apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val delta = when (intent.action) {
            PREV -> -1
            NEXT -> 1
            TODAY -> 0
            else -> return super.onReceive(context, intent)
        }
        val manager = AppWidgetManager.getInstance(context)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        if (id !in manager.getAppWidgetIds(ComponentName(context, javaClass))) return
        val today = BsCalendarEngine.todayBsInNepal()
        val current = MonthGrid.index(today)
        val next = if (delta == 0) current else selected(context, id, today) + delta
        prefs(context).edit().putInt("anchor$id", current)
            .putInt("month$id", MonthGrid.index(MonthGrid.first(next))).apply()
        manager.updateAppWidget(id, render(context, id))
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val np = AppPreferences(context).isNepaliLanguage
        val today = BsCalendarEngine.todayBsInNepal()
        val month = MonthGrid.first(selected(context, id, today))
        val slots = MonthGrid.slots(month)
        val official = OfficialCalendarRepository(context)
        val views = RemoteViews(context.packageName, R.layout.widget_month)
        fun control(view: Int, op: String, description: String) {
            val intent = Intent(context, MonthWidgetProvider::class.java).apply {
                action = op
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            views.setContentDescription(view, description)
            views.setOnClickPendingIntent(view, PendingIntent.getBroadcast(context, id, intent, FLAGS))
        }
        control(R.id.widget_prev, PREV, if (np) "अघिल्लो महिना" else "Previous month")
        control(R.id.widget_next, NEXT, if (np) "अर्को महिना" else "Next month")
        val todayLabel = if (np) "आज" else "Today"
        control(R.id.widget_today, TODAY, todayLabel)
        views.setTextViewText(R.id.widget_today, todayLabel)
        views.setTextViewText(R.id.widget_heading, NepaliNumerals.formatBsDate(month, np).substringAfter(' '))
        views.setOnClickPendingIntent(R.id.widget_heading, context.launchDate(if (today.copy(day = 1) == month) today else month))
        weekdays.forEachIndexed { i, view ->
            views.setTextViewText(view, if (np) NepaliNumerals.WEEKDAYS_SHORT_NP[i] else NepaliNumerals.WEEKDAYS_SHORT_EN[i])
        }
        weeks.forEachIndexed { i, view ->
            views.setViewVisibility(view, if (slots[i * 7 + 6] == null && slots[i * 7] == null) View.GONE else View.VISIBLE)
        }
        slots.forEachIndexed { i, date ->
            val cell = days[i]
            views.setViewVisibility(cell, if (date == null) View.INVISIBLE else View.VISIBLE)
            if (date == null) return@forEachIndexed
            val holiday = i % 7 == 0 || i % 7 == 6 ||
                official.getEntriesForDate(date, BsCalendarEngine.bsToAd(date)).any { it.isPublicHoliday }
            val bg = when {
                date == today && holiday -> R.drawable.widget_red_today
                date == today -> R.drawable.widget_today
                holiday -> R.drawable.widget_red
                else -> 0
            }
            views.setInt(cell, "setBackgroundResource", bg)
            views.setTextViewText(cell, NepaliNumerals.localizeDigits(date.day.toString(), np))
            views.setContentDescription(cell, NepaliNumerals.formatBsDate(date, np))
            views.setOnClickPendingIntent(cell, context.launchDate(date))
        }
        return views
    }

    companion object {
        private const val PREV = "np.com.patro.offline.PREV_MONTH"
        private const val NEXT = "np.com.patro.offline.NEXT_MONTH"
        private const val TODAY = "np.com.patro.offline.THIS_MONTH"
        private val weekdays = intArrayOf(
            R.id.weekday_0, R.id.weekday_1, R.id.weekday_2, R.id.weekday_3, R.id.weekday_4, R.id.weekday_5, R.id.weekday_6,
        )
        private val weeks = intArrayOf(
            R.id.week_0, R.id.week_1, R.id.week_2, R.id.week_3, R.id.week_4, R.id.week_5,
        )
        private val days = intArrayOf(
            R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6,
            R.id.day_7, R.id.day_8, R.id.day_9, R.id.day_10, R.id.day_11, R.id.day_12, R.id.day_13,
            R.id.day_14, R.id.day_15, R.id.day_16, R.id.day_17, R.id.day_18, R.id.day_19, R.id.day_20,
            R.id.day_21, R.id.day_22, R.id.day_23, R.id.day_24, R.id.day_25, R.id.day_26, R.id.day_27,
            R.id.day_28, R.id.day_29, R.id.day_30, R.id.day_31, R.id.day_32, R.id.day_33, R.id.day_34,
            R.id.day_35, R.id.day_36, R.id.day_37, R.id.day_38, R.id.day_39, R.id.day_40, R.id.day_41,
        )
    }
}

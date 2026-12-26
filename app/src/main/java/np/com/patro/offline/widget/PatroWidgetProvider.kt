package np.com.patro.offline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import np.com.patro.offline.R
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.OfficialCalendarRepository
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.ui.MainActivity

class PatroWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
        AlarmScheduler.scheduleDailyWidgetRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_MANUAL_REFRESH ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        ) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_MANUAL_REFRESH = "np.com.patro.offline.WIDGET_MANUAL_REFRESH"

        fun updateAllWidgets(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            CalendarWidget.refresh(appCtx, manager)
            val component = ComponentName(appCtx, PatroWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(appCtx, manager, id)
                }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            appWidgetManager.updateAppWidget(appWidgetId, card(context, appWidgetId))
        }

        internal fun card(context: Context, appWidgetId: Int): RemoteViews {
            val prefs = AppPreferences(context)
            val isNp = prefs.isNepaliLanguage
            val city = PanchangEngine.getCityById(prefs.selectedCityId)

            val todayBs = BsCalendarEngine.todayBsInNepal()
            val todayAd = BsCalendarEngine.todayAdInNepal()
            val panchang = PanchangEngine.calculateForDate(todayBs, city, isNp)

            val officialRepo = OfficialCalendarRepository(context)
            val todayEntries = officialRepo.getEntriesForDate(todayBs, todayAd, panchang)
            val nextHoliday = officialRepo.getNextPublicHoliday(todayAd)
            val personalUpcoming = PersonalEventRepository(context).getUpcomingEvents(todayAd, 1).firstOrNull()

            val dayText = if (isNp) NepaliNumerals.toNepaliDigits(todayBs.day) else todayBs.day.toString()
            val monthYearText = if (isNp) {
                "${NepaliNumerals.BS_MONTHS_NP[todayBs.month - 1]} ${NepaliNumerals.toNepaliDigits(todayBs.year)}"
            } else {
                "${NepaliNumerals.BS_MONTHS_EN[todayBs.month - 1]} ${todayBs.year}"
            }
            val weekdayAndAd = if (isNp) {
                "${NepaliNumerals.WEEKDAYS_NP[panchang.weekdayIndex]} • ${NepaliNumerals.formatAdDate(todayAd, false)}"
            } else {
                "${NepaliNumerals.WEEKDAYS_EN[panchang.weekdayIndex]} • ${NepaliNumerals.formatAdDate(todayAd, false)}"
            }
            val tithiLine = if (isNp) {
                "${panchang.lunarMonthNp} ${panchang.pakshaNp} ${panchang.tithiNameNp} • सूर्योदय ${panchang.sunriseTime}"
            } else {
                "${panchang.lunarMonthEn} ${panchang.pakshaEn} ${panchang.tithiNameEn} • SR ${panchang.sunriseTime}"
            }

            val nextLine = buildString {
                val todayHoliday = todayEntries.firstOrNull()
                if (todayHoliday != null) {
                    append(if (isNp) "आज: ${todayHoliday.titleNp}" else "Today: ${todayHoliday.titleEn}")
                } else if (personalUpcoming != null && BsCalendarEngine.daysBetween(todayAd, personalUpcoming.second) <= 7L) {
                    val d = BsCalendarEngine.daysBetween(todayAd, personalUpcoming.second)
                    val whenLabel = when {
                        d == 0L -> if (isNp) "आज" else "Today"
                        d == 1L -> if (isNp) "भोलि" else "Tomorrow"
                        else -> if (isNp) "${NepaliNumerals.toNepaliDigits(d)} दिनमा" else "In $d days"
                    }
                    append("$whenLabel: ${personalUpcoming.first.title}")
                } else if (nextHoliday != null) {
                    val d = nextHoliday.daysUntil
                    val title = if (isNp) nextHoliday.entry.titleNp else nextHoliday.entry.titleEn
                    val whenStr = when (d) {
                        0L -> if (isNp) "आज" else "Today"
                        1L -> if (isNp) "भोलि" else "Tomorrow"
                        else -> if (isNp) "${NepaliNumerals.toNepaliDigits(d)} दिन पछि" else "In $d days"
                    }
                    append(if (isNp) "आगामी: $title ($whenStr)" else "Next: $title ($whenStr)")
                } else {
                    append(if (isNp) "MitiSutra नेपाली पात्रो" else "MitiSutra Patro Offline")
                }
            }

            val views = RemoteViews(context.packageName, R.layout.widget_patro)
            views.setTextViewText(R.id.widget_bs_day, dayText)
            views.setTextViewText(R.id.widget_bs_month_year, monthYearText)
            views.setTextViewText(R.id.widget_weekday_ad, weekdayAndAd)
            views.setTextViewText(R.id.widget_tithi_line, tithiLine)
            views.setTextViewText(R.id.widget_next_event, nextLine)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPi = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPi)

            val refreshIntent = Intent(context, PatroWidgetProvider::class.java).apply {
                action = ACTION_MANUAL_REFRESH
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                appWidgetId + 50_000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

            return views
        }
    }
}

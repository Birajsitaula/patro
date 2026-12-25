package np.com.patro.offline.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.EventRecurrenceEngine
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.receiver.ReminderReceiver

object AlarmScheduler {

    const val ACTION_EVENT_REMINDER = "np.com.patro.offline.ACTION_EVENT_REMINDER"
    const val ACTION_WIDGET_MIDNIGHT_TICK = "np.com.patro.offline.ACTION_WIDGET_MIDNIGHT_TICK"
    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_OCCURRENCE_AD = "extra_occurrence_ad"

    private const val MIDNIGHT_REQUEST_CODE = 909_001

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleEventReminder(context: Context, event: PersonalEvent) {
        val appCtx = context.applicationContext
        cancelEventReminder(appCtx, event.id)
        if (!event.reminderEnabled) return

        val next = EventRecurrenceEngine.nextTriggerUtcMillis(event) ?: return
        val (triggerAtMillis, occurrenceAd) = next

        val intent = Intent(appCtx, ReminderReceiver::class.java).apply {
            action = ACTION_EVENT_REMINDER
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_OCCURRENCE_AD, occurrenceAd.toIsoKey())
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            requestCodeForEvent(event.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarm(appCtx, triggerAtMillis, pi)
    }

    fun cancelEventReminder(context: Context, eventId: String) {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, ReminderReceiver::class.java).apply {
            action = ACTION_EVENT_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            requestCodeForEvent(eventId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleDailyWidgetRefresh(context: Context) {
        val appCtx = context.applicationContext
        val todayAd = BsCalendarEngine.todayAdInNepal()
        val tomorrowAd = BsCalendarEngine.addDays(todayAd, 1)
        val triggerAt = BsCalendarEngine.nepalDateTimeToUtcMillis(tomorrowAd, 0, 1)

        val intent = Intent(appCtx, ReminderReceiver::class.java).apply {
            action = ACTION_WIDGET_MIDNIGHT_TICK
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun rescheduleAll(context: Context) {
        val appCtx = context.applicationContext
        NotificationHelper.ensureChannel(appCtx)
        val repo = PersonalEventRepository(appCtx)
        for (event in repo.getAllEvents()) {
            if (event.reminderEnabled) {
                scheduleEventReminder(appCtx, event)
            } else {
                cancelEventReminder(appCtx, event.id)
            }
        }
        scheduleDailyWidgetRefresh(appCtx)
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val useExact = canScheduleExactAlarms(context)
        when {
            useExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            useExact -> {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            else -> {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun requestCodeForEvent(eventId: String): Int =
        (eventId.hashCode() and 0x0FFFFFFF) + 10_000
}

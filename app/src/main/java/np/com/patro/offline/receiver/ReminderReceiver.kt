package np.com.patro.offline.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.alarm.NotificationHelper
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.widget.PatroWidgetProvider

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            AlarmScheduler.ACTION_EVENT_REMINDER -> {
                val eventId = intent.getStringExtra(AlarmScheduler.EXTRA_EVENT_ID) ?: return
                val occurrenceAd = intent.getStringExtra(AlarmScheduler.EXTRA_OCCURRENCE_AD)
                val repo = PersonalEventRepository(context)
                val event = repo.getEventById(eventId) ?: return
                NotificationHelper.showReminderNotification(context, event, occurrenceAd)
                // Reschedule next recurring or future alert
                AlarmScheduler.scheduleEventReminder(context, event)
                PatroWidgetProvider.updateAllWidgets(context)
            }

            AlarmScheduler.ACTION_WIDGET_MIDNIGHT_TICK -> {
                PatroWidgetProvider.updateAllWidgets(context)
                AlarmScheduler.scheduleDailyWidgetRefresh(context)
            }
        }
    }
}

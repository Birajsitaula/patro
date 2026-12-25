package np.com.patro.offline.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.widget.PatroWidgetProvider

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                AlarmScheduler.rescheduleAll(context)
                PatroWidgetProvider.updateAllWidgets(context)
            }
        }
    }
}

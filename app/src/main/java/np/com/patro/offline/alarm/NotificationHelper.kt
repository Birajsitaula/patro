package np.com.patro.offline.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import np.com.patro.offline.R
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.EventCategory
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.ui.MainActivity

object NotificationHelper {

    const val CHANNEL_ID = "patro_offline_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val prefs = AppPreferences(context)
            val isNp = prefs.isNepaliLanguage
            val name = if (isNp) "पात्रो रिमाइन्डर" else "Patro Event Reminders"
            val desc = if (isNp) {
                "व्यक्तिगत कार्यक्रम, जन्मदिन तथा व्रत रिमाइन्डर सूचनाहरू"
            } else {
                "Offline reminders for birthdays, anniversaries, puja and events"
            }
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
                description = desc
                enableVibration(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun showReminderNotification(
        context: Context,
        event: PersonalEvent,
        occurrenceIsoAd: String?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val isNp = AppPreferences(context).isNepaliLanguage
        val todayBs = BsCalendarEngine.todayBsInNepal()
        val todayAd = BsCalendarEngine.todayAdInNepal()
        val dateSummary = if (isNp) {
            "${NepaliNumerals.formatBsDate(todayBs, true)} (${NepaliNumerals.formatAdDate(todayAd, false)})"
        } else {
            "${NepaliNumerals.formatBsDate(todayBs, false)} (${NepaliNumerals.formatAdDate(todayAd, false)})"
        }

        val catLabel = when (event.category) {
            EventCategory.BIRTHDAY -> if (isNp) "जन्मदिन" else "Birthday"
            EventCategory.ANNIVERSARY -> if (isNp) "वार्षिकोत्सव" else "Anniversary"
            EventCategory.PUJA_VRATA -> if (isNp) "पूजा / व्रत" else "Puja / Vrata"
            EventCategory.REMINDER -> if (isNp) "रिमाइन्डर" else "Reminder"
        }

        val isTomorrow = occurrenceIsoAd != null && occurrenceIsoAd != todayAd.toIsoKey()
        val prefix = if (isTomorrow) {
            if (isNp) "भोलि: " else "Tomorrow: "
        } else ""

        val bodyText = buildString {
            append(prefix)
            append(catLabel)
            append(" • ")
            append(dateSummary)
            if (event.notes.isNotBlank()) {
                append("\n")
                append(event.notes.trim())
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TARGET_TAB, MainActivity.TAB_EVENTS)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            event.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_patro_notification)
            .setContentTitle(event.title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(event.id.hashCode(), notification)
    }
}

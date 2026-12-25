package np.com.patro.offline.data

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode(val id: String) {
    DARK_FLOODLIGHT("dark_floodlight"),
    LIGHT_PAPER("light_paper");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            values().firstOrNull { it.id == id } ?: DARK_FLOODLIGHT
    }
}

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("patro_prefs", Context.MODE_PRIVATE)

    var isNepaliLanguage: Boolean
        get() = prefs.getBoolean(KEY_IS_NEPALI, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_NEPALI, value).apply()

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK_FLOODLIGHT.id))
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.id).apply()

    var selectedCityId: String
        get() = prefs.getString(KEY_CITY_ID, "kathmandu") ?: "kathmandu"
        set(value) = prefs.edit().putString(KEY_CITY_ID, value).apply()

    var defaultReminderHour: Int
        get() = prefs.getInt(KEY_DEFAULT_REMINDER_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_DEFAULT_REMINDER_HOUR, value).apply()

    var defaultReminderMinute: Int
        get() = prefs.getInt(KEY_DEFAULT_REMINDER_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_DEFAULT_REMINDER_MINUTE, value).apply()

    companion object {
        private const val KEY_IS_NEPALI = "is_nepali_language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CITY_ID = "selected_city_id"
        private const val KEY_DEFAULT_REMINDER_HOUR = "default_reminder_hour"
        private const val KEY_DEFAULT_REMINDER_MINUTE = "default_reminder_minute"
    }
}

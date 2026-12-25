package np.com.patro.offline.ui

import kotlinx.coroutines.flow.StateFlow
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CityPreset
import np.com.patro.offline.model.PersonalEvent

data class PatroUiState(
    val isNepali: Boolean,
    val themeMode: AppThemeMode,
    val city: CityPreset,
    val selectedBsDate: BsDate,
    val todayBsDate: BsDate,
    val eventsVersion: Int = 0
)

interface PatroHost {
    val uiState: StateFlow<PatroUiState>
    fun selectDate(bsDate: BsDate, switchToCalendar: Boolean = false)
    fun jumpToToday()
    fun openAddEventDialog(initialBsDate: BsDate, existingEvent: PersonalEvent? = null)
    fun deletePersonalEvent(eventId: String)
    fun shareDayCard(bsDate: BsDate, rashiIndex: Int? = null)
    fun requestExactAlarmPermissionIfNeeded()
    fun requestNotificationPermissionIfNeeded()
    fun refreshTodayAndEvents()
}

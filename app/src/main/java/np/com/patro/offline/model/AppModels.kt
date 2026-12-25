package np.com.patro.offline.model

enum class HolidayCategory {
    PUBLIC_HOLIDAY,
    FESTIVAL,
    VRATA,
    BANK_HOLIDAY,
    OBSERVANCE
}

data class OfficialHolidayEntry(
    val id: String = "",
    val bsYear: Int = 0,          // 0 means recurring annually on bsMonth/bsDay or adMonth/adDay
    val bsMonth: Int = 0,
    val bsDay: Int = 0,
    val adMonth: Int = 0,
    val adDay: Int = 0,
    val titleNp: String = "",
    val titleEn: String = "",
    val descriptionNp: String = "",
    val descriptionEn: String = "",
    val category: String = "FESTIVAL",
    val isPublicHoliday: Boolean = false
) {
    fun parsedCategory(): HolidayCategory = when (category.uppercase()) {
        "PUBLIC_HOLIDAY" -> HolidayCategory.PUBLIC_HOLIDAY
        "VRATA" -> HolidayCategory.VRATA
        "BANK_HOLIDAY" -> HolidayCategory.BANK_HOLIDAY
        "OBSERVANCE" -> HolidayCategory.OBSERVANCE
        else -> HolidayCategory.FESTIVAL
    }
}

data class OfficialCalendarBundle(
    val version: Int = 1,
    val source: String = "Offline Nepal Panchanga & Gazette",
    val entries: List<OfficialHolidayEntry> = emptyList()
)

enum class EventCategory {
    BIRTHDAY,
    ANNIVERSARY,
    PUJA_VRATA,
    REMINDER
}

enum class CalendarSystem {
    BS,
    AD
}

enum class RecurrenceType {
    NONE,
    YEARLY_BS,
    YEARLY_AD
}

enum class ReminderAdvance {
    SAME_DAY,
    ONE_DAY_BEFORE,
    BOTH
}

data class PersonalEvent(
    val id: String,
    val title: String,
    val notes: String = "",
    val category: EventCategory = EventCategory.REMINDER,
    val calendarSystem: CalendarSystem = CalendarSystem.BS,
    val year: Int,
    val month: Int,
    val day: Int,
    val recurrence: RecurrenceType = RecurrenceType.YEARLY_BS,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val advanceAlert: ReminderAdvance = ReminderAdvance.SAME_DAY,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ResolvedDayEvent(
    val event: PersonalEvent,
    val occurrenceBsDate: BsDate,
    val occurrenceAdDate: AdDate,
    val anniversaryNumber: Int? = null
)

data class KootScore(
    val key: String,
    val nameNp: String,
    val nameEn: String,
    val maxScore: Double,
    val obtainedScore: Double,
    val detailNp: String,
    val detailEn: String
)

data class GunaMilanResult(
    val brideNakshatraIndex: Int,
    val bridePada: Int,
    val brideRashiIndex: Int,
    val groomNakshatraIndex: Int,
    val groomPada: Int,
    val groomRashiIndex: Int,
    val kootScores: List<KootScore>,
    val totalScore: Double,
    val maxScore: Double,
    val hasNadiDosha: Boolean,
    val hasBhakootDosha: Boolean,
    val mangalNoteNp: String,
    val mangalNoteEn: String,
    val verdictNp: String,
    val verdictEn: String
)

data class RashifalItem(
    val rashiIndex: Int,
    val rashiNp: String,
    val rashiEn: String,
    val chandraHouse: Int,
    val ratingStars: Int, // 1..5
    val summaryNp: String,
    val summaryEn: String,
    val luckyColorNp: String,
    val luckyColorEn: String,
    val luckyNumber: Int
)

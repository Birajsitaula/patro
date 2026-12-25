package np.com.patro.offline.model

data class BsDate(
    val year: Int,
    val month: Int, // 1..12 (1=Baisakh, 12=Chaitra)
    val day: Int    // 1..32
) : Comparable<BsDate> {
    override fun compareTo(other: BsDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIsoKey(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toMonthDayKey(): String = "%02d-%02d".format(month, day)
}

data class AdDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<AdDate> {
    override fun compareTo(other: AdDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIsoKey(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toMonthDayKey(): String = "%02d-%02d".format(month, day)
}

data class CalendarCell(
    val bsDate: BsDate,
    val adDate: AdDate,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSaturday: Boolean,
    val isPublicHoliday: Boolean,
    val isEkadashi: Boolean,
    val isPurnima: Boolean,
    val isAunsi: Boolean,
    val hasFestival: Boolean,
    val hasPersonalEvent: Boolean,
    val tithiShortNp: String,
    val tithiShortEn: String,
    val primaryTagNp: String? = null,
    val primaryTagEn: String? = null
)

data class DateDiffResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingDays: Long,
    val isNegative: Boolean
)

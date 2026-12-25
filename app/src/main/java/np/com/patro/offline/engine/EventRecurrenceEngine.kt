package np.com.patro.offline.engine

import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CalendarSystem
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.model.RecurrenceType
import np.com.patro.offline.model.ReminderAdvance
import np.com.patro.offline.model.ResolvedDayEvent

/**
 * Pure-Kotlin recurrence & reminder scheduling calculator for personal events.
 * Handles one-time BS/AD events, YEARLY_BS (clamping day 32->31/30 if month is shorter in target year),
 * and YEARLY_AD (clamping Feb 29->28 in non-leap years).
 */
object EventRecurrenceEngine {

    fun eventBaseBsDate(event: PersonalEvent): BsDate {
        return when (event.calendarSystem) {
            CalendarSystem.BS -> clampBsDate(event.year, event.month, event.day)
            CalendarSystem.AD -> BsCalendarEngine.adToBs(clampAdDate(event.year, event.month, event.day))
        }
    }

    fun eventBaseAdDate(event: PersonalEvent): AdDate {
        return when (event.calendarSystem) {
            CalendarSystem.BS -> BsCalendarEngine.bsToAd(clampBsDate(event.year, event.month, event.day))
            CalendarSystem.AD -> clampAdDate(event.year, event.month, event.day)
        }
    }

    fun clampBsDate(year: Int, month: Int, day: Int): BsDate {
        val y = year.coerceIn(BsCalendarEngine.MIN_BS_YEAR, BsCalendarEngine.MAX_BS_YEAR)
        val m = month.coerceIn(1, 12)
        val maxDay = BsCalendarEngine.getDaysInBsMonth(y, m)
        return BsDate(y, m, day.coerceIn(1, maxDay))
    }

    fun clampAdDate(year: Int, month: Int, day: Int): AdDate {
        val m = month.coerceIn(1, 12)
        val maxDay = BsCalendarEngine.getDaysInAdMonth(year, m)
        return AdDate(year, m, day.coerceIn(1, maxDay))
    }

    /**
     * Checks whether [event] occurs on the given [bsDate] / [adDate] and returns ResolvedDayEvent if matched.
     */
    fun resolveOnDate(event: PersonalEvent, bsDate: BsDate, adDate: AdDate): ResolvedDayEvent? {
        return when (event.recurrence) {
            RecurrenceType.NONE -> {
                val targetBs = eventBaseBsDate(event)
                if (targetBs == bsDate) {
                    ResolvedDayEvent(event, bsDate, adDate, null)
                } else null
            }

            RecurrenceType.YEARLY_BS -> {
                val baseBs = eventBaseBsDate(event)
                if (bsDate.year < baseBs.year || bsDate.month != baseBs.month) return null
                val expectedDay = baseBs.day.coerceAtMost(BsCalendarEngine.getDaysInBsMonth(bsDate.year, bsDate.month))
                if (bsDate.day == expectedDay) {
                    val yearsElapsed = (bsDate.year - baseBs.year).takeIf { it > 0 }
                    ResolvedDayEvent(event, bsDate, adDate, yearsElapsed)
                } else null
            }

            RecurrenceType.YEARLY_AD -> {
                val baseAd = eventBaseAdDate(event)
                if (adDate.year < baseAd.year || adDate.month != baseAd.month) return null
                val expectedDay = baseAd.day.coerceAtMost(BsCalendarEngine.getDaysInAdMonth(adDate.year, adDate.month))
                if (adDate.day == expectedDay) {
                    val yearsElapsed = (adDate.year - baseAd.year).takeIf { it > 0 }
                    ResolvedDayEvent(event, bsDate, adDate, yearsElapsed)
                } else null
            }
        }
    }

    /**
     * Returns the next upcoming occurrence AD date on or after [fromAdDate], or null if past/out of range.
     */
    fun nextOccurrenceAdDate(event: PersonalEvent, fromAdDate: AdDate): AdDate? {
        return when (event.recurrence) {
            RecurrenceType.NONE -> {
                val baseAd = eventBaseAdDate(event)
                if (baseAd >= fromAdDate) baseAd else null
            }

            RecurrenceType.YEARLY_BS -> {
                val baseBs = eventBaseBsDate(event)
                val fromBs = BsCalendarEngine.adToBs(fromAdDate)
                val startYear = maxOf(baseBs.year, fromBs.year)
                for (yr in startYear..BsCalendarEngine.MAX_BS_YEAR) {
                    val occBs = clampBsDate(yr, baseBs.month, baseBs.day)
                    val occAd = BsCalendarEngine.bsToAd(occBs)
                    if (occAd >= fromAdDate) return occAd
                }
                null
            }

            RecurrenceType.YEARLY_AD -> {
                val baseAd = eventBaseAdDate(event)
                val startYear = maxOf(baseAd.year, fromAdDate.year)
                for (yr in startYear..BsCalendarEngine.MAX_AD_DATE.year) {
                    val occAd = clampAdDate(yr, baseAd.month, baseAd.day)
                    if (occAd >= fromAdDate && occAd <= BsCalendarEngine.MAX_AD_DATE) {
                        return occAd
                    }
                }
                null
            }
        }
    }

    /**
     * Computes the exact next UTC trigger timestamp (ms) in NST for AlarmManager,
     * considering [PersonalEvent.advanceAlert] (SAME_DAY, ONE_DAY_BEFORE, BOTH).
     */
    fun nextTriggerUtcMillis(
        event: PersonalEvent,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, AdDate>? {
        if (!event.reminderEnabled) return null
        val todayAd = BsCalendarEngine.todayAdInNepal(nowMillis)
        val candidates = mutableListOf<Pair<Long, AdDate>>()

        // Check occurrences starting from todayAd (and todayAd + 1 for 1-day-before alert!)
        val checkDays = listOf(todayAd, BsCalendarEngine.addDays(todayAd, 1))
        for (startAd in checkDays) {
            val occ = nextOccurrenceAdDate(event, startAd) ?: continue
            if (event.advanceAlert == ReminderAdvance.SAME_DAY || event.advanceAlert == ReminderAdvance.BOTH) {
                val trigger = BsCalendarEngine.nepalDateTimeToUtcMillis(occ, event.reminderHour, event.reminderMinute)
                if (trigger > nowMillis + 1_000L) {
                    candidates.add(trigger to occ)
                }
            }
            if (event.advanceAlert == ReminderAdvance.ONE_DAY_BEFORE || event.advanceAlert == ReminderAdvance.BOTH) {
                val dayBefore = BsCalendarEngine.addDays(occ, -1)
                if (dayBefore >= BsCalendarEngine.MIN_AD_DATE) {
                    val trigger = BsCalendarEngine.nepalDateTimeToUtcMillis(dayBefore, event.reminderHour, event.reminderMinute)
                    if (trigger > nowMillis + 1_000L) {
                        candidates.add(trigger to occ)
                    }
                }
            }
        }

        // Also if current year's SAME_DAY trigger already passed today, check next year's recurrence!
        if (candidates.isEmpty() && event.recurrence != RecurrenceType.NONE) {
            val tomorrow = BsCalendarEngine.addDays(todayAd, 2)
            val nextYearOcc = nextOccurrenceAdDate(event, tomorrow)
            if (nextYearOcc != null) {
                if (event.advanceAlert == ReminderAdvance.ONE_DAY_BEFORE || event.advanceAlert == ReminderAdvance.BOTH) {
                    val dayBefore = BsCalendarEngine.addDays(nextYearOcc, -1)
                    val trigger = BsCalendarEngine.nepalDateTimeToUtcMillis(dayBefore, event.reminderHour, event.reminderMinute)
                    if (trigger > nowMillis + 1_000L) candidates.add(trigger to nextYearOcc)
                }
                if (event.advanceAlert == ReminderAdvance.SAME_DAY || event.advanceAlert == ReminderAdvance.BOTH) {
                    val trigger = BsCalendarEngine.nepalDateTimeToUtcMillis(nextYearOcc, event.reminderHour, event.reminderMinute)
                    if (trigger > nowMillis + 1_000L) candidates.add(trigger to nextYearOcc)
                }
            }
        }

        return candidates.minByOrNull { it.first }
    }
}

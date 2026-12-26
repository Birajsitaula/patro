package np.com.patro.offline

import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.EventRecurrenceEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.engine.RashifalEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CalendarSystem
import np.com.patro.offline.model.EventCategory
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.model.RecurrenceType
import np.com.patro.offline.model.ReminderAdvance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventRecurrenceAndToolsTest {

    @Test
    fun yearlyBsRecurrenceClampsDay32InShorterYears() {
        // BS 2080 Jestha had 32 days; BS 2082 Jestha has 31 days
        val event = PersonalEvent(
            id = "ev_bs_32",
            title = "Annual Puja",
            category = EventCategory.PUJA_VRATA,
            calendarSystem = CalendarSystem.BS,
            year = 2080,
            month = 2,
            day = 32,
            recurrence = RecurrenceType.YEARLY_BS
        )

        val match2080 = EventRecurrenceEngine.resolveOnDate(
            event,
            BsDate(2080, 2, 32),
            BsCalendarEngine.bsToAd(BsDate(2080, 2, 32))
        )
        assertNotNull(match2080)
        assertNull(match2080!!.anniversaryNumber)

        val match2082 = EventRecurrenceEngine.resolveOnDate(
            event,
            BsDate(2082, 2, 31),
            BsCalendarEngine.bsToAd(BsDate(2082, 2, 31))
        )
        assertNotNull(match2082)
        assertEquals(2, match2082!!.anniversaryNumber)
    }

    @Test
    fun yearlyAdRecurrenceHandlesFeb29LeapDay() {
        val leapBirthday = PersonalEvent(
            id = "ev_leap",
            title = "Leap Birthday",
            category = EventCategory.BIRTHDAY,
            calendarSystem = CalendarSystem.AD,
            year = 2024,
            month = 2,
            day = 29,
            recurrence = RecurrenceType.YEARLY_AD
        )
        val nonLeapMatch = EventRecurrenceEngine.resolveOnDate(
            leapBirthday,
            BsCalendarEngine.adToBs(AdDate(2025, 2, 28)),
            AdDate(2025, 2, 28)
        )
        assertNotNull(nonLeapMatch)
        assertEquals(1, nonLeapMatch!!.anniversaryNumber)
    }

    @Test
    fun reminderTriggerCalculationSupportsOneDayBeforeAndNextYearRollover() {
        val event = PersonalEvent(
            id = "ev_rem",
            title = "Dashain Family Gathering",
            category = EventCategory.REMINDER,
            calendarSystem = CalendarSystem.BS,
            year = 2083,
            month = 9,
            day = 15,
            recurrence = RecurrenceType.YEARLY_BS,
            reminderEnabled = true,
            reminderHour = 8,
            reminderMinute = 30,
            advanceAlert = ReminderAdvance.BOTH
        )

        // Check at 2083-09-10 09:30 NST -> should trigger 1 day before (2083-09-14 08:30 NST)
        val nowMillis = BsCalendarEngine.nepalDateTimeToUtcMillis(
            BsCalendarEngine.bsToAd(BsDate(2083, 9, 10)),
            9,
            30
        )
        val next = EventRecurrenceEngine.nextTriggerUtcMillis(event, nowMillis)
        assertNotNull(next)
        val expectedOneDayBeforeAd = BsCalendarEngine.bsToAd(BsDate(2083, 9, 14))
        val expectedTrigger = BsCalendarEngine.nepalDateTimeToUtcMillis(expectedOneDayBeforeAd, 8, 30)
        assertEquals(expectedTrigger, next!!.first)

        // One-time past event returns null trigger
        val pastOnce = event.copy(recurrence = RecurrenceType.NONE, year = 2080, month = 1, day = 1)
        assertNull(EventRecurrenceEngine.nextTriggerUtcMillis(pastOnce, nowMillis))
    }

    @Test
    fun rashifalAndNepaliNumeralsProduceCompleteOutputs() {
        assertEquals("२०८३-०९-१०", NepaliNumerals.toNepaliDigits("2083-09-10"))
        val p = PanchangEngine.calculateForDate(BsDate(2083, 9, 10))
        val rashifal = RashifalEngine.generateDailyRashifal(p)
        assertEquals(12, rashifal.size)
        for (item in rashifal) {
            assertTrue(item.ratingStars in 1..5)
            assertTrue(item.chandraHouse in 1..12)
            assertEquals(1 + (p.chandraRashiIndex - item.rashiIndex + 12) % 12, item.chandraHouse)
            assertTrue(RashifalEngine.dailyLinks[item.rashiIndex].startsWith("https://www.hamropatro.com/rashifal/"))
            assertTrue(item.summaryNp.isNotBlank() && item.summaryEn.isNotBlank())
        }
    }
}

package np.com.patro.offline

import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BsCalendarEngineTest {

    @Test
    fun bsMonthLengthsValidAcross1970To2100() {
        for (year in BsCalendarEngine.MIN_BS_YEAR..BsCalendarEngine.MAX_BS_YEAR) {
            var yearTotal = 0
            for (month in 1..12) {
                val days = BsCalendarEngine.getDaysInBsMonth(year, month)
                assertTrue("Month $year-$month length $days invalid", days in 29..32)
                yearTotal += days
            }
            assertTrue("Year $year total $yearTotal invalid", yearTotal == 365 || yearTotal == 366)
            assertEquals(yearTotal, BsCalendarEngine.getDaysInBsYear(year))
        }
    }

    @Test
    fun exhaustiveBsToAdAndBackRoundTrip1970To2100() {
        var prevEpochDay: Long? = null
        var totalDaysChecked = 0
        for (year in BsCalendarEngine.MIN_BS_YEAR..BsCalendarEngine.MAX_BS_YEAR) {
            for (month in 1..12) {
                val len = BsCalendarEngine.getDaysInBsMonth(year, month)
                for (day in 1..len) {
                    val bs = BsDate(year, month, day)
                    val ad = BsCalendarEngine.bsToAd(bs)
                    val roundTripBs = BsCalendarEngine.adToBs(ad)
                    assertEquals("Round trip failed at $bs -> $ad", bs, roundTripBs)

                    val epoch = BsCalendarEngine.adToEpochDay(ad)
                    if (prevEpochDay != null) {
                        assertEquals("Non-contiguous day after $bs", prevEpochDay + 1L, epoch)
                    }
                    prevEpochDay = epoch
                    totalDaysChecked++
                }
            }
        }
        assertTrue("Expected >47000 days checked, got $totalDaysChecked", totalDaysChecked > 47_000)
    }

    @Test
    fun historicalNepaliDatesMatchExactAdDates() {
        val anchors = listOf(
            BsDate(1970, 1, 1) to AdDate(1913, 4, 13),
            BsDate(1990, 10, 2) to AdDate(1934, 1, 15),   // 1934 Earthquake
            BsDate(2007, 11, 7) to AdDate(1951, 2, 18),   // Democracy Day
            BsDate(2017, 9, 1) to AdDate(1960, 12, 15),
            BsDate(2046, 12, 26) to AdDate(1990, 4, 8),   // Jana Andolan
            BsDate(2058, 2, 19) to AdDate(2001, 6, 1),
            BsDate(2063, 1, 11) to AdDate(2006, 4, 24),   // Loktantra Diwas
            BsDate(2065, 2, 15) to AdDate(2008, 5, 28),   // Republic Day
            BsDate(2072, 1, 12) to AdDate(2015, 4, 25),   // Gorkha Earthquake
            BsDate(2072, 6, 3) to AdDate(2015, 9, 20),    // Constitution Day
            BsDate(2077, 1, 1) to AdDate(2020, 4, 13),
            BsDate(2080, 1, 1) to AdDate(2023, 4, 14),
            BsDate(2080, 7, 7) to AdDate(2023, 10, 24),   // Vijaya Dashami 2080
            BsDate(2080, 7, 29) to AdDate(2023, 11, 15),  // Bhai Tika 2080
            BsDate(2081, 1, 1) to AdDate(2024, 4, 13),
            BsDate(2081, 6, 26) to AdDate(2024, 10, 12),  // Vijaya Dashami 2081
            BsDate(2081, 7, 18) to AdDate(2024, 11, 3),   // Bhai Tika 2081
            BsDate(2082, 1, 1) to AdDate(2025, 4, 14),
            BsDate(2082, 6, 16) to AdDate(2025, 10, 2),   // Vijaya Dashami 2082
            BsDate(2083, 1, 1) to AdDate(2026, 4, 14),
            BsDate(2083, 7, 4) to AdDate(2026, 10, 21),   // Vijaya Dashami 2083
            BsDate(2083, 9, 10) to AdDate(2026, 12, 25)   // Poush 10, 2083
        )
        for ((bs, expectedAd) in anchors) {
            assertEquals("BS->AD mismatch for $bs", expectedAd, BsCalendarEngine.bsToAd(bs))
            assertEquals("AD->BS mismatch for $expectedAd", bs, BsCalendarEngine.adToBs(expectedAd))
        }
    }

    @Test
    fun nepalStandardTimeUtcPlus0545BoundaryAccuracy() {
        // 2026-12-25 23:59:59 NST == 2026-12-25 18:14:59 UTC
        val adDec25 = AdDate(2026, 12, 25)
        val nstMidnightDec26UtcMillis = BsCalendarEngine.nepalDateTimeToUtcMillis(AdDate(2026, 12, 26), 0, 0)
        val oneSecBeforeMidnight = nstMidnightDec26UtcMillis - 1_000L

        assertEquals(adDec25, BsCalendarEngine.todayAdInNepal(oneSecBeforeMidnight))
        assertEquals(BsDate(2083, 9, 10), BsCalendarEngine.todayBsInNepal(oneSecBeforeMidnight))

        assertEquals(AdDate(2026, 12, 26), BsCalendarEngine.todayAdInNepal(nstMidnightDec26UtcMillis))
        assertEquals(BsDate(2083, 9, 11), BsCalendarEngine.todayBsInNepal(nstMidnightDec26UtcMillis))
    }

    @Test
    fun adLeapYearAndDateDifferenceMath() {
        assertTrue(BsCalendarEngine.isAdLeapYear(2024))
        assertTrue(BsCalendarEngine.isAdLeapYear(2000))
        assertFalse(BsCalendarEngine.isAdLeapYear(1900))
        assertFalse(BsCalendarEngine.isAdLeapYear(2026))
        assertEquals(29, BsCalendarEngine.getDaysInAdMonth(2024, 2))
        assertEquals(28, BsCalendarEngine.getDaysInAdMonth(2025, 2))

        val diff = BsCalendarEngine.calculateAdDifference(AdDate(2000, 2, 29), AdDate(2024, 2, 29))
        assertEquals(24, diff.years)
        assertEquals(0, diff.months)
        assertEquals(0, diff.days)
        assertFalse(diff.isNegative)

        val bsDiff = BsCalendarEngine.calculateBsDifference(BsDate(2080, 1, 1), BsDate(2081, 1, 1))
        assertEquals(1, bsDiff.years)
        assertEquals(0, bsDiff.months)
        assertEquals(0, bsDiff.days)
        assertEquals(365L, bsDiff.totalDays)

        val rev = BsCalendarEngine.calculateBsDifference(BsDate(2083, 9, 10), BsDate(2083, 9, 1))
        assertTrue(rev.isNegative)
        assertEquals(-9L, rev.totalDays)
    }
}

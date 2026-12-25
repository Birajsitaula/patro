package np.com.patro.offline

import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PanchangEngineTest {

    @Test
    fun kathmanduSunriseAndSunsetSeasonalAccuracy() {
        val (winSr, winSs) = PanchangEngine.computeSunriseSunsetMinutes(AdDate(2026, 12, 25))
        // Winter in Kathmandu: Sunrise ~06:51 (411 min), Sunset ~17:15 (1035 min)
        assertTrue("Winter sunrise $winSr out of range", winSr in 400..425)
        assertTrue("Winter sunset $winSs out of range", winSs in 1025..1045)

        val (sumSr, sumSs) = PanchangEngine.computeSunriseSunsetMinutes(AdDate(2026, 6, 21))
        // Summer in Kathmandu: Sunrise ~05:08 (308 min), Sunset ~19:02 (1142 min)
        assertTrue("Summer sunrise $sumSr out of range", sumSr in 298..320)
        assertTrue("Summer sunset $sumSs out of range", sumSs in 1130..1155)
    }

    @Test
    fun knownDatesProduceAccurateTithiPakshaNakshatraAndRashi() {
        // 2026-12-25 = 2083 Poush 10, Friday -> Pausha Krishna Dwitiya (tithi 17), Punarvasu (idx 6), Mithuna (idx 2)
        val pToday = PanchangEngine.calculateForDate(BsDate(2083, 9, 10), PanchangEngine.DEFAULT_CITY, false)
        assertEquals(5, pToday.weekdayIndex) // Friday
        assertEquals(1, pToday.pakshaIndex) // Krishna
        assertEquals(17, pToday.tithiNumber) // Dwitiya
        assertEquals("Pausha", pToday.lunarMonthEn)
        assertEquals(6, pToday.nakshatraIndex) // Punarvasu
        assertEquals(2, pToday.chandraRashiIndex) // Mithuna
        assertTrue(pToday.yogaIndex in 0..26)
        assertTrue(pToday.karanaIndex in 0..10)

        // 2026-10-21 = 2083 Kartik 4, Wednesday -> Ashwin Shukla Dashami (tithi 10)
        val pDashami2083 = PanchangEngine.calculateForDate(BsDate(2083, 7, 4), PanchangEngine.DEFAULT_CITY, true)
        assertEquals(3, pDashami2083.weekdayIndex) // Wednesday
        assertEquals(0, pDashami2083.pakshaIndex) // Shukla
        assertEquals(10, pDashami2083.tithiNumber) // Dashami
        assertEquals("आश्विन", pDashami2083.lunarMonthNp)
    }

    @Test
    fun muhurtaRahuKaalBhadraAndPanchakOverLunarCycle() {
        val startBs = BsDate(2083, 9, 1)
        var sawBhadra = false
        var sawPanchak = false
        var sawEkadashi = false
        var sawPurnima = false
        var sawAunsi = false

        for (offset in 0 until 32) {
            val bs = BsCalendarEngine.addDays(startBs, offset)
            val p = PanchangEngine.calculateForDate(bs, PanchangEngine.DEFAULT_CITY, false)

            assertTrue(p.brahmaMuhurta.startMinutes < p.brahmaMuhurta.endMinutes)
            assertTrue(p.brahmaMuhurta.endMinutes <= p.sunriseMinutes)
            assertTrue(p.abhijitMuhurta.startMinutes < p.abhijitMuhurta.endMinutes)
            assertTrue(p.abhijitMuhurta.startMinutes > p.sunriseMinutes)
            assertTrue(p.abhijitMuhurta.endMinutes < p.sunsetMinutes)
            assertTrue(p.rahuKaal.startMinutes >= p.sunriseMinutes)
            assertTrue(p.rahuKaal.endMinutes <= p.sunsetMinutes + 1)

            if (p.isBhadraActive) {
                sawBhadra = true
                assertTrue(!p.bhadraWindow.isNullOrBlank())
            }
            if (p.isPanchakActive) {
                sawPanchak = true
                assertTrue(p.chandraRashiIndex in listOf(9, 10, 11)) // Dhanishta spans end of Makara -> Meena
            }
            if (p.isEkadashi) sawEkadashi = true
            if (p.isPurnima) sawPurnima = true
            if (p.isAunsi) sawAunsi = true
        }

        assertTrue("Expected Bhadra in lunar month", sawBhadra)
        assertTrue("Expected Panchak in lunar month", sawPanchak)
        assertTrue("Expected Ekadashi in lunar month", sawEkadashi)
        assertTrue("Expected Purnima in lunar month", sawPurnima)
        assertTrue("Expected Aunsi in lunar month", sawAunsi)
    }
}

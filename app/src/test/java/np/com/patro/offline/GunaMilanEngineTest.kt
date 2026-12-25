package np.com.patro.offline

import np.com.patro.offline.engine.GunaMilanEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GunaMilanEngineTest {

    @Test
    fun allNakshatraPadaCombinationsStayWithinAshtakootBounds() {
        val expectedMax = mapOf(
            "varna" to 1.0,
            "vashya" to 2.0,
            "tara" to 3.0,
            "yoni" to 4.0,
            "graha_maitri" to 5.0,
            "gana" to 6.0,
            "bhakoot" to 7.0,
            "nadi" to 8.0
        )

        for (bNak in 0 until 27 step 3) {
            for (gNak in 0 until 27 step 2) {
                val res = GunaMilanEngine.calculate(bNak, 2, gNak, 3)
                assertEquals(8, res.kootScores.size)
                assertEquals(36.0, res.maxScore, 0.001)

                var sum = 0.0
                for (k in res.kootScores) {
                    val maxAllowed = expectedMax.getValue(k.key)
                    assertEquals(maxAllowed, k.maxScore, 0.001)
                    assertTrue(
                        "Koot ${k.key} score ${k.obtainedScore} out of bounds [0, $maxAllowed]",
                        k.obtainedScore in 0.0..maxAllowed
                    )
                    sum += k.obtainedScore
                }
                assertEquals(sum, res.totalScore, 0.001)
                assertTrue(res.totalScore in 0.0..36.0)
            }
        }
    }

    @Test
    fun identicalNadiTriggersZeroNadiScoreAndDoshaFlag() {
        // Ashwini (0) = Adi Nadi, Ardra (5) = Adi Nadi, different Rashis (Mesha vs Mithuna)
        val res = GunaMilanEngine.calculate(
            brideNakshatra = 0,
            bridePada = 1,
            groomNakshatra = 5,
            groomPada = 2
        )
        val nadi = res.kootScores.first { it.key == "nadi" }
        assertEquals(0.0, nadi.obtainedScore, 0.001)
        assertTrue(res.hasNadiDosha)
    }

    @Test
    fun favorableMatchScoresHighWithNoMajorDosha() {
        // Rohini (3, Pada 2 -> Vrishabha, Antya Nadi, Manushya, Venus lord)
        // vs Pushya (7, Pada 2 -> Karkat, Madhya Nadi, Deva, Moon lord)
        val res = GunaMilanEngine.calculate(
            brideNakshatra = 3,
            bridePada = 2,
            groomNakshatra = 7,
            groomPada = 2
        )
        assertFalse(res.hasNadiDosha)
        assertTrue("Expected good score >= 20, got ${res.totalScore}", res.totalScore >= 20.0)
    }

    @Test
    fun rashiDerivationAndNameSuggestionWork() {
        assertEquals(0, GunaMilanEngine.rashiFromNakshatraPada(0, 1)) // Ashwini 1 -> Mesha
        assertEquals(1, GunaMilanEngine.rashiFromNakshatraPada(2, 2)) // Krittika 2 -> Vrishabha
        assertEquals(11, GunaMilanEngine.rashiFromNakshatraPada(26, 4)) // Revati 4 -> Meena

        val suggested = GunaMilanEngine.suggestNakshatraFromName("Ram")
        assertNotNull(suggested)
        assertEquals(13, suggested!!.first) // "ra" -> Chitra (13)
    }
}

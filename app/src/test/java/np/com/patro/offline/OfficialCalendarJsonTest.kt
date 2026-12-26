package np.com.patro.offline

import com.google.gson.Gson
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.model.OfficialCalendarBundle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfficialCalendarJsonTest {

    @Test
    fun bundledOfficialJsonParsesCleanlyAndAllDatesAreValid() {
        val candidates = listOf(
            File("src/main/assets/patro/official.json"),
            File("app/src/main/assets/patro/official.json")
        )
        val jsonFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate assets/patro/official.json from ${File(".").absolutePath}")

        val bundle = Gson().fromJson(jsonFile.readText(Charsets.UTF_8), OfficialCalendarBundle::class.java)
        assertTrue("Bundle should contain entries", bundle.entries.isNotEmpty())

        val seenIds = mutableSetOf<String>()
        for (entry in bundle.entries) {
            assertTrue("Duplicate or blank id: ${entry.id}", entry.id.isNotBlank() && seenIds.add(entry.id))
            assertFalse("Blank titleNp for ${entry.id}", entry.titleNp.isBlank())
            assertFalse("Blank titleEn for ${entry.id}", entry.titleEn.isBlank())

            assertTrue("Missing Nepali details: ${entry.id}", entry.descriptionNp.length > 80)
            assertTrue("Missing English details: ${entry.id}", entry.descriptionEn.length > 80)
            val hasBs = entry.bsMonth > 0 && entry.bsDay > 0
            val hasAd = entry.adMonth > 0 && entry.adDay > 0
            assertTrue("Entry ${entry.id} must specify BS or AD date", hasBs || hasAd)

            if (hasBs) {
                val testYear = if (entry.bsYear == 0) 2083 else entry.bsYear
                assertTrue(
                    "Invalid BS date in ${entry.id}: $testYear-${entry.bsMonth}-${entry.bsDay}",
                    BsCalendarEngine.isBsDateValid(testYear, entry.bsMonth, entry.bsDay)
                )
            }
            if (hasAd) {
                assertTrue(
                    "Invalid AD date in ${entry.id}: ${entry.adMonth}-${entry.adDay}",
                    BsCalendarEngine.isAdDateValid(2024, entry.adMonth, entry.adDay)
                )
            }
        }
    }
}

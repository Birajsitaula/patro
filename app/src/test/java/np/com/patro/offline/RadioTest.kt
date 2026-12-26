package np.com.patro.offline

import java.io.File
import np.com.patro.offline.data.Radio
import org.junit.Assert.*
import org.junit.Test

class RadioTest {
    private val all = File("src/main/assets/nepal_radio.tsv").useLines { Radio.load(it) }
    private fun nepali(query: String = "", province: Int = 0) =
        Radio.list(all, Radio.Filter.NEPALI, emptySet(), query, province)

    @Test fun directoryHasDistinctPagesAndKeys() {
        assertEquals(559, nepali().size)
        assertEquals(10, Radio.list(all, Radio.Filter.HINDI, emptySet()).size)
        assertEquals(all.size, all.map { it.url }.distinct().size)
        assertEquals(all.size, all.map { it.id }.distinct().size)
        all.forEach {
            assertTrue(it.url.matches(Regex("https://(onlineradiobox[.]com/(np|in)/[a-z0-9]+/|www[.]hamropatro[.]com/radio/[A-Za-z0-9._%()-]+)")))
            assertTrue(it.name.isNotBlank())
        }
    }

    @Test fun provincesAndBilingualSearch() {
        assertEquals(listOf(72,70,159,61,95,37,65), (1..7).map { nepali(province = it).size })
        assertEquals(nepali("96.1"), nepali("९६.१"))
        assertEquals("np/kantipur", nepali("कान्तिपुर ९६.१").single().id)
        assertTrue(nepali("Sunsari", 1).isNotEmpty())
        assertTrue(nepali("Kantipur", 7).none { it.id == "np/kantipur" })
    }

    @Test fun favoritesKeepExistingIdsAlongsideNewStations() {
        val ids = setOf("np/nepal", "in/airgold", "np/hp145", "removed")
        val result = Radio.list(all, Radio.Filter.SAVED, ids)
        assertEquals(ids - "removed", result.map { it.id }.toSet())
        assertTrue(Radio.list(all, Radio.Filter.SAVED, emptySet()).isEmpty())
    }
}

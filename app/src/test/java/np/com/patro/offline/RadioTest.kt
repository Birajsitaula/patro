package np.com.patro.offline

import java.io.File
import np.com.patro.offline.data.Radio
import org.junit.Assert.*
import org.junit.Test

class RadioTest {
    private val all = File("src/main/assets/nepal_radio.tsv").useLines { nepal ->
        File("src/main/assets/radio_extra.tsv").useLines { Radio.load(nepal, it) }
    }
    private fun nepali(query: String = "", province: Int = 0) =
        Radio.list(all, Radio.Filter.NEPALI, emptySet(), query, province)

    @Test fun directoryHasFeedsAndDistinctKeys() {
        assertEquals(559, nepali().size)
        assertEquals(10, Radio.list(all, Radio.Filter.HINDI, emptySet()).size)
        val policy = File("src/main/res/xml/radio_network.xml").readText()
        assertEquals(all.size, all.map { it.id }.distinct().size)
        all.forEach { station ->
            assertTrue(station.streams.isNotEmpty())
            station.streams.forEach { url ->
                val uri = java.net.URI(url)
                assertTrue(url, uri.scheme in setOf("http", "https") && uri.host != null)
                assertNull(uri.userInfo)
                assertFalse(url.contains("/en/radio/") || url.contains("onlineradiobox.com"))
                if (uri.scheme == "http") assertTrue(policy.contains("<domain includeSubdomains=\"false\">${uri.host}</domain>"))
            }
            assertTrue(station.name.isNotBlank())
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

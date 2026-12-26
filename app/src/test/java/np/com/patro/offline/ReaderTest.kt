package np.com.patro.offline

import np.com.patro.offline.engine.RashifalEngine
import np.com.patro.offline.engine.TransitDetail
import np.com.patro.offline.ui.publisher
import org.junit.Assert.*
import org.junit.Test

class ReaderTest {
    @Test fun readerOnlyAcceptsPublisherPages() {
        assertEquals("Setopati", publisher("https://www.setopati.com/news/1"))
        assertEquals("Onlinekhabar", publisher("https://www.onlinekhabar.com/2026/12/1"))
        assertNull(publisher("https://www.hamropatro.com/other"))
        assertNull(publisher("http://www.setopati.com/news"))
        assertNull(publisher("https://www.onlinekhabar.com.example.com"))
        assertNull(publisher("file:///data"))
        assertEquals(12, RashifalEngine.dailyLinks.distinct().size)
        RashifalEngine.dailyLinks.forEach { assertEquals("Hamro Patro", publisher(it)) }
    }

    @Test fun eachHouseHasItsOwnBilingualReading() {
        for (np in listOf(true, false)) {
            val readings = (1..12).map { TransitDetail.explain(it, np) }
            assertEquals(12, readings.distinct().size)
            assertTrue(readings.all { it.any { c -> c in 'अ'..'ह' } == np })
        }
    }
}

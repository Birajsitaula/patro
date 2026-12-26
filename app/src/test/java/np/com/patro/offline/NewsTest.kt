package np.com.patro.offline

import np.com.patro.offline.data.newsSource
import org.junit.Assert.*
import org.junit.Test

class NewsTest {
    @Test fun acceptsOnlyPublisherLinks() {
        assertEquals("Setopati", newsSource("https://www.setopati.com/blog/123"))
        assertEquals("Onlinekhabar", newsSource("https://www.onlinekhabar.com/news"))
        assertNull(newsSource("http://www.setopati.com/blog/123"))
        assertNull(newsSource("https://www.setopati.com.fake.example"))
        assertNull(newsSource("https://bad.example@www.setopati.com/"))
        assertNull(newsSource("intent://example.com"))
    }
}

package np.com.patro.offline.data

import android.content.Context
import org.json.JSONObject
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class NewsItem(val title: String, val url: String, val published: Long, val source: String)
data class NewsFeed(val items: List<NewsItem>, val partial: Boolean, val fetched: Long)

internal fun newsSource(url: String): String? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.userInfo != null || uri.port != -1) return null
    return when (uri.host) {
        "www.onlinekhabar.com" -> "Onlinekhabar"
        "www.setopati.com" -> "Setopati"
        else -> null
    }
}

class NewsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("news", Context.MODE_PRIVATE)

    private fun parse(raw: String, fetched: Long): NewsFeed {
        val response = JSONObject(raw)
        val articles = response.getJSONArray("articles")
        val items = (0 until minOf(articles.length(), 40)).mapNotNull { index ->
            val row = articles.optJSONObject(index) ?: return@mapNotNull null
            val url = row.optString("url")
            val source = newsSource(url) ?: return@mapNotNull null
            val title = row.optString("title").trim()
            val published = row.optLong("published")
            if (title.isBlank() || published <= 0) return@mapNotNull null
            NewsItem(title, url, published, source)
        }.distinctBy { it.url }
        require(items.isNotEmpty())
        return NewsFeed(items, response.optBoolean("partial"), fetched)
    }

    fun cached(): NewsFeed? = runCatching {
        parse(prefs.getString("raw", null) ?: return null, prefs.getLong("time", 0))
    }.getOrNull()

    fun refresh(): NewsFeed {
        val connection = URL("https://mitisutra-news.vercel.app/api/news").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8000
            connection.readTimeout = 18000
            connection.instanceFollowRedirects = false
            check(connection.responseCode == 200)
            val raw = connection.inputStream.bufferedReader().use { it.readText() }
            val feed = parse(raw, System.currentTimeMillis())
            prefs.edit().putString("raw", raw).putLong("time", feed.fetched).apply()
            return feed
        } finally {
            connection.disconnect()
        }
    }
}

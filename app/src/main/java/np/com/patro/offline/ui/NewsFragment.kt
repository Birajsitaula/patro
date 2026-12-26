package np.com.patro.offline.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import np.com.patro.offline.R
import np.com.patro.offline.data.NewsFeed
import np.com.patro.offline.data.NewsItem
import np.com.patro.offline.data.NewsRepository
import np.com.patro.offline.databinding.FragmentNewsBinding
import np.com.patro.offline.databinding.ItemNewsBinding
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal fun View.openPublisher(url: String, nepali: Boolean) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, if (nepali) "ब्राउजर भेटिएन" else "No browser installed", Toast.LENGTH_SHORT).show()
    }
}

class NewsFragment : Fragment(R.layout.fragment_news) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentNewsBinding.bind(view)
        val repo = NewsRepository(requireContext())
        val state = (requireActivity() as PatroHost).uiState
        val scope = viewLifecycleOwner.lifecycleScope
        val date = SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kathmandu")
        }
        binding.articles.layoutManager = LinearLayoutManager(requireContext())
        var feed: NewsFeed? = null
        var loading = true
        var failed = false
        fun render() {
            val np = state.value.isNepali
            val current = feed
            binding.newsTitle.text = if (np) "ताजा समाचार" else "Nepal news"
            binding.refresh.text = if (np) "ताजा बनाउनुहोस्" else "Refresh"
            binding.refresh.isEnabled = !loading
            binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
            binding.status.text = when {
                loading -> if (np) "समाचार लोड हुँदैछ…" else "Updating headlines…"
                current == null -> if (np) "समाचार आएन। इन्टरनेट जाँचेर फेरि प्रयास गर्नुहोस्।" else "Unable to load news. Check your connection and retry."
                failed -> (if (np) "सुरक्षित समाचार • " else "Saved headlines • ") + date.format(current.fetched)
                current.partial -> if (np) "केही समाचार अपडेट हुन सकेनन्।" else "Some sources could not refresh."
                else -> if (np) "पूरा पढ्न शीर्षक थिच्नुहोस्" else "Tap a headline to read at the source"
            }
            binding.articles.adapter = NewsAdapter(current?.items.orEmpty(), date, np)
        }
        fun refresh() {
            loading = true
            render()
            scope.launch {
                if (feed == null) {
                    feed = withContext(Dispatchers.IO) { repo.cached() }
                    render()
                }
                val latest = withContext(Dispatchers.IO) { runCatching { repo.refresh() }.getOrNull() }
                failed = latest == null
                feed = latest ?: feed
                loading = false
                render()
            }
        }
        binding.refresh.setOnClickListener { refresh() }
        scope.launch { state.collect { render() } }
        refresh()
    }
}

private class NewsAdapter(
    private val items: List<NewsItem>,
    private val date: SimpleDateFormat,
    private val nepali: Boolean
) : RecyclerView.Adapter<NewsAdapter.Row>() {
    class Row(val binding: ItemNewsBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount() = items.size
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Row(ItemNewsBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Row, position: Int) {
        val item = items[position]
        with(holder.binding) {
            byline.text = "${item.source}   •   ${date.format(item.published)}   ↗"
            headline.text = item.title
            root.setOnClickListener { it.openPublisher(item.url, nepali) }
        }
    }
}

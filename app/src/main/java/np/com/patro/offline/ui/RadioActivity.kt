package np.com.patro.offline.ui

import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import np.com.patro.offline.engine.NepaliNumerals
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout
import np.com.patro.offline.R
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.data.Radio
import np.com.patro.offline.data.Station
import np.com.patro.offline.databinding.ActivityRadioBinding
import np.com.patro.offline.databinding.ItemStationBinding

class RadioActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRadioBinding
    private val prefs by lazy { getSharedPreferences("radio", MODE_PRIVATE) }
    private val saved by lazy { prefs.getStringSet("saved", emptySet()).orEmpty().toMutableSet() }
    private var np = true
    private var all: List<Station>? = null
    private var filter = Radio.Filter.NEPALI
    private val rows = StationAdapter()
    private var connection: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var activeId: String? = null
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = updatePlayer()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = AppPreferences(this)
        if (app.themeMode == AppThemeMode.LIGHT_PAPER) setTheme(R.style.Theme_Patro_LightPaper)
        super.onCreate(savedInstanceState)
        np = app.isNepaliLanguage
        binding = ActivityRadioBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.back.contentDescription = if (np) "पछाडि" else "Back"
        binding.back.setOnClickListener { finish() }
        binding.titleRadio.text = if (np) "रेडियो" else "Radio"
        binding.stations.layoutManager = LinearLayoutManager(this)
        binding.stations.adapter = rows
        binding.stations.itemAnimator = null
        rows.stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        binding.playingName.isSelected = true
        binding.togglePlay.setOnClickListener { controller?.currentMediaItem?.let { toggle(it.mediaId) } }
        binding.stopRadio.contentDescription = if (np) "बन्द गर्नुहोस्" else "Stop"
        binding.stopRadio.setOnClickListener {
            controller?.apply { stop(); clearMediaItems() }
        }
        binding.nextStation.contentDescription = if (np) "अर्को स्टेशन" else "Next station"
        binding.nextStation.setOnClickListener {
            val list = rows.items
            if (list.isNotEmpty()) tune(list[(list.indexOfFirst { it.id == activeId } + 1) % list.size].id)
        }
        binding.search.hint = if (np) "नाम, ठाउँ वा FM" else "Name, place or FM"
        binding.search.doAfterTextChanged { render() }
        binding.province.prompt = if (np) "प्रदेश छान्नुहोस्" else "Choose province"
        binding.province.contentDescription = binding.province.prompt
        binding.province.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
            if (np) Radio.provincesNp else Radio.provinces).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.province.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) = render()
            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        lifecycleScope.launch {
            all = withContext(Dispatchers.IO) {
                Radio.directory(applicationContext)
            }
            render()
        }
        with(binding.tabs) {
            val labels = if (np) listOf("नेपाली", "हिन्दी", "★ मनपर्ने") else listOf("Nepali", "Hindi", "★ Saved")
            labels.forEach { addTab(newTab().setText(it), false) }
            addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    prefs.edit().putInt("tab", tab.position).apply()
                    filter = Radio.Filter.values()[tab.position]
                    binding.province.visibility = if (filter == Radio.Filter.NEPALI) View.VISIBLE else View.GONE
                    binding.search.text.clear()
                    render()
                }
                override fun onTabUnselected(tab: TabLayout.Tab) = Unit
                override fun onTabReselected(tab: TabLayout.Tab) = Unit
            })
            getTabAt(prefs.getInt("tab", 0).coerceIn(labels.indices))?.select()
        }
    }

    private fun render(reset: Boolean = true) {
        val directory = all ?: return
        val stations = Radio.list(directory, filter, saved, binding.search.text.toString(),
            binding.province.selectedItemPosition.coerceAtLeast(0))
        val count = NepaliNumerals.localizeDigits(stations.size.toString(), np)
        binding.titleRadio.text = if (np) "रेडियो  •  $count स्टेशन" else "Radio  •  $count stations"
        binding.hint.text = when {
            filter == Radio.Filter.SAVED && saved.isEmpty() ->
                if (np) "मनपर्ने स्टेशन थप्न ☆ थिच्नुहोस्।" else "Tap ☆ beside a station to save it here."
            stations.isEmpty() -> if (np) "स्टेशन भेटिएन। खोजी बदल्नुहोस्।" else "No stations found. Try a different search."
            controller == null -> if (np) "प्लेयर तयार हुँदैछ…" else "Connecting player…"
            np -> "सुन्न स्टेशन थिच्नुहोस्। इन्टरनेट चाहिन्छ।"
            else -> "Tap a station to listen. Internet required."
        }
        binding.nextStation.isEnabled = stations.isNotEmpty()
        rows.items = stations
        rows.notifyDataSetChanged()
        if (reset) binding.stations.scrollToPosition(0)
    }

    private class Holder(val row: ItemStationBinding) : RecyclerView.ViewHolder(row.root)

    private inner class StationAdapter : RecyclerView.Adapter<Holder>() {
        var items = emptyList<Station>()
        override fun getItemCount() = items.size
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemStationBinding.inflate(layoutInflater, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val station = items[position]
            val row = holder.row
            val title = if (np) station.local else station.name
            row.stationName.text = title
            row.location.text = station.subtitle
            val active = station.id == activeId
            row.indicator.text = if (active && controller?.isPlaying == true) "Ⅱ" else "▶"
            row.stationName.setTextColor(if (active) com.google.android.material.color.MaterialColors.getColor(row.root, R.attr.patroAccentTeal) else com.google.android.material.color.MaterialColors.getColor(row.root, R.attr.patroInkPrimary))
            row.open.isEnabled = controller != null
            row.open.setOnClickListener { toggle(station.id) }
            fun updateStar() {
                val selected = station.id in saved
                row.star.text = if (selected) "★" else "☆"
                row.star.isSelected = selected
                row.star.contentDescription = when {
                    np && selected -> "$title मनपर्नेबाट हटाउनुहोस्"
                    np -> "$title मनपर्नेमा राख्नुहोस्"
                    selected -> "Remove $title from favorites"
                    else -> "Save $title to favorites"
                }
            }
            updateStar()
            row.star.setOnClickListener {
                if (!saved.add(station.id)) saved.remove(station.id)
                prefs.edit().putStringSet("saved", saved.toSet()).apply()
                if (filter == Radio.Filter.SAVED) render(reset = false) else updateStar()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connect()
    }

    private fun connect() {
        val token = SessionToken(this, ComponentName(this, RadioService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        connection = future
        future.addListener({
            if (connection !== future) return@addListener
            binding.hint.setOnClickListener(null)
            controller = runCatching { future.get() }.getOrNull()
            controller?.addListener(listener)
            render(false)
            updatePlayer()
            if (controller == null) {
                binding.hint.text = if (np) "प्लेयर खुलेन। फेरि प्रयास गर्न थिच्नुहोस्।" else "Player unavailable. Tap to retry."
                binding.hint.setOnClickListener { connect() }
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        controller?.removeListener(listener)
        controller = null
        connection?.let { MediaController.releaseFuture(it) }
        connection = null
        super.onStop()
    }

    private fun toggle(id: String) {
        val player = controller ?: return
        if (player.currentMediaItem?.mediaId == id && player.playWhenReady &&
            player.playbackState in listOf(Player.STATE_BUFFERING, Player.STATE_READY)) {
            player.pause()
        } else tune(id)
    }

    private fun tune(id: String) {
        controller?.apply {
            setMediaItem(MediaItem.Builder().setMediaId(id).build())
            prepare()
            play()
        }
    }

    private fun updatePlayer() {
        val player = controller ?: return
        val old = activeId
        activeId = player.currentMediaItem?.mediaId
        rows.items.forEachIndexed { index, station ->
            if (station.id == old || station.id == activeId) rows.notifyItemChanged(index)
        }
        binding.playerBar.visibility = if (activeId == null) View.GONE else View.VISIBLE
        if (activeId == null) return
        val station = all?.find { it.id == activeId }
        binding.playingName.text = (if (np) station?.local else station?.name) ?: player.mediaMetadata.title
        val failed = player.playerError != null || player.playbackState == Player.STATE_ENDED
        val pause = !failed && player.playWhenReady && player.playbackState != Player.STATE_IDLE
        binding.togglePlay.setImageResource(if (pause) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        binding.togglePlay.contentDescription = when {
            failed -> if (np) "फेरि प्रयास" else "Retry"
            pause -> if (np) "रोक्नुहोस्" else "Pause"
            else -> if (np) "सुन्नुहोस्" else "Play"
        }
        binding.playStatus.text = when {
            failed -> if (np) "बजेन • फेरि ▶ थिच्नुहोस्" else "Unavailable • Retry ▶"
            player.isPlaying -> if (np) "● प्रत्यक्ष" else "● LIVE"
            !player.playWhenReady -> if (np) "रोकिएको छ" else "Paused"
            else -> if (np) "जोडिँदैछ…" else "Connecting…"
        }
    }
}

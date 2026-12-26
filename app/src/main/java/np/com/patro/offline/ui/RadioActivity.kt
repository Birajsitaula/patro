package np.com.patro.offline.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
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
                assets.open("nepal_radio.tsv").bufferedReader().useLines { Radio.load(it) }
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
            np -> "सुन्न स्टेशन छानेर खुलेको पेजमा ▶ थिच्नुहोस्।"
            else -> "Choose a station, then tap ▶ on its page to listen."
        }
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
            row.open.setOnClickListener { openStation(station) }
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

    private fun openStation(station: Station) {
        // Request a browser Custom Tab. Ordinary browsers can handle the same HTTPS intent.
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(station.url)).apply {
            putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, if (np) "रेडियो खोल्न ब्राउजर चाहिन्छ।" else "A browser is required.", Toast.LENGTH_LONG).show()
        }
    }
}

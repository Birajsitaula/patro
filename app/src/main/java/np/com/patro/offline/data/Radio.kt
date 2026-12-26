package np.com.patro.offline.data

import android.content.Context

internal data class Station(val id: String, val name: String, val local: String, val subtitle: String,
    val province: Int = 0, val streams: List<String> = emptyList()
) {
    val searchText = searchable("$name $local $subtitle")
}

private fun searchable(text: String) = buildString {
    for (c in text.lowercase()) when {
        c in '०'..'९' -> append(c - '०')
        c.isLetterOrDigit() || c in 'ँ'..'्' -> append(c)
    }
}

internal object Radio {
    // Original Online Radio Box entries keep their saved IDs.
    private val original = listOf(
        Station("np/nepal", "Radio Nepal", "रेडियो नेपाल", "Kathmandu • AM 792"),
        Station("np/kantipur", "Radio Kantipur", "रेडियो कान्तिपुर", "Pulchowk • FM 96.1"),
        Station("np/ujyaalo90network", "Ujyaalo 90 Network", "उज्यालो ९० नेटवर्क", "Kathmandu • FM 90.0"),
        Station("np/kalika", "Kalika FM", "कालिका एफएम", "Bharatpur • FM 95.2"),
        Station("np/image979", "Image FM", "इमेज एफएम", "Kathmandu • FM 97.9"),
        Station("np/audio", "Radio Audio", "रेडियो अडियो", "Kathmandu • FM 106.3"),
        Station("np/annapurnanepal", "Radio Annapurna Nepal", "रेडियो अन्नपूर्ण नेपाल", "Kathmandu • FM 94.0"),
        Station("np/capital", "Capital FM", "क्यापिटल एफएम", "Kathmandu • FM 92.4"),
        Station("np/cinkhabar", "CIN Khabar", "सीआईएन खबर", "Patan"),
        Station("np/classic", "Classic FM", "क्लासिक एफएम", "Kathmandu • FM 101.2"),
        Station("in/airgold", "AIR FM Gold", "आकाशवाणी एफएम गोल्ड", "Delhi • FM 100.1"),
        Station("in/clubmirchi", "Club Mirchi", "क्लब मिर्ची", "Mumbai"),
        Station("in/radiocity", "Radio City", "रेडियो सिटी", "Patna • FM 91.1"),
        Station("in/retrobollywood", "Radio Retro Bollywood", "रेट्रो बॉलीवुड", "Gulbarga"),
        Station("in/hitsofbollywood", "Hits of Bollywood", "हिट्स ऑफ बॉलीवुड", "Mumbai"),
        Station("in/bollywood90s", "Radio Bollywood 90s", "बॉलीवुड ९० के दशक", "Surat"),
        Station("in/bollywood2010s", "Bollywood 2010s", "बॉलीवुड २०१० के दशक", "Mumbai"),
        Station("in/madhursangeet", "Madhur Sangeet", "मधुर संगीत", "Noida"),
        Station("in/namkin", "Radio Namkin", "रेडियो नमकीन", "Mumbai"),
        Station("in/bhaktiradio", "Bhakti Radio", "भक्ति रेडियो", "New Delhi")
    )

    enum class Filter { NEPALI, HINDI, SAVED }

    val provinces = listOf("All provinces", "Koshi", "Madhesh", "Bagmati", "Gandaki", "Lumbini", "Karnali", "Sudurpashchim")
    val provincesNp = listOf("सबै प्रदेश", "कोशी", "मधेस", "बागमती", "गण्डकी", "लुम्बिनी", "कर्णाली", "सुदूरपश्चिम")

    // Retain the original favorite key for each overlapping station.
    private val existing = mapOf(
        "154" to "np/nepal", "37" to "np/kantipur", "32" to "np/ujyaalo90network",
        "38" to "np/kalika", "9" to "np/image979", "16" to "np/audio",
        "34" to "np/annapurnanepal", "3" to "np/capital", "5630818481340416" to "np/cinkhabar"
    )

    @Volatile private var cached: List<Station>? = null
    fun directory(context: Context): List<Station> = cached ?: synchronized(this) {
        cached ?: context.assets.open("nepal_radio.tsv").bufferedReader().useLines { nepal ->
            context.assets.open("radio_extra.tsv").bufferedReader().useLines { extra ->
                load(nepal, extra)
            }
        }.also { cached = it }
    }

    fun load(lines: Sequence<String>, additional: Sequence<String>): List<Station> {
        val feeds = additional.associate { line ->
            val fields = line.split('\t')
            fields.first() to fields.drop(1)
        }.toMutableMap()
        val extra = lines.mapNotNull { line ->
            val fields = line.split('\t')
            val key = fields[0]
            val streams = fields.drop(5)
            existing[key]?.let {
                feeds[it] = streams
                return@mapNotNull null
            }
            val province = fields[1].toInt()
            val name = fields[2]
            val detail = listOf(fields[3], fields[4], provinces[province])
                .filter { it.isNotBlank() && !name.contains(it, ignoreCase = true) }
                .joinToString(" • ")
            Station("np/hp$key", name, name, detail, province, streams)
        }.sortedBy { it.name.lowercase() }.toList()
        return original.map {
            it.copy(province = if (it.id.startsWith("np/")) 3 else 0, streams = feeds.getValue(it.id))
        } + extra
    }

    fun list(all: List<Station>, filter: Filter, saved: Set<String>, query: String = "", province: Int = 0): List<Station> {
        val words = query.trim().split(Regex("""\s+""")).map(::searchable)
        return all.filter { station ->
            val inTab = when (filter) {
                Filter.NEPALI -> station.id.startsWith("np/") && (province == 0 || province == station.province)
                Filter.HINDI -> station.id.startsWith("in/")
                Filter.SAVED -> station.id in saved
            }
            inTab && words.all { word ->
                station.searchText.contains(word) ||
                    (station.province > 0 && (provinces[station.province].contains(word, true) ||
                        provincesNp[station.province].contains(word)))
            }
        }
    }
}

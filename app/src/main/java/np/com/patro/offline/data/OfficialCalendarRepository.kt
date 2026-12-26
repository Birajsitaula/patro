package np.com.patro.offline.data

import android.content.Context
import com.google.gson.Gson
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.OfficialCalendarBundle
import np.com.patro.offline.model.OfficialHolidayEntry
import np.com.patro.offline.model.PanchangInfo
import java.io.InputStreamReader

data class UpcomingOfficialItem(
    val bsDate: BsDate,
    val adDate: AdDate,
    val entry: OfficialHolidayEntry,
    val daysUntil: Long
)

class OfficialCalendarRepository(private val context: Context) {

    private val gson = Gson()
    private val bundle: OfficialCalendarBundle by lazy { loadBundle() }

    private fun loadBundle(): OfficialCalendarBundle {
        return try {
            context.assets.open("patro/official.json").use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    gson.fromJson(reader, OfficialCalendarBundle::class.java) ?: OfficialCalendarBundle()
                }
            }
        } catch (_: Exception) {
            OfficialCalendarBundle()
        }
    }

    fun getEntriesForDate(
        bsDate: BsDate,
        adDate: AdDate,
        panchang: PanchangInfo? = null
    ): List<OfficialHolidayEntry> {
        val result = mutableListOf<OfficialHolidayEntry>()
        for (entry in bundle.entries) {
            val matchesBs = entry.bsMonth > 0 && entry.bsDay > 0 &&
                entry.bsMonth == bsDate.month && entry.bsDay == bsDate.day &&
                (entry.bsYear == 0 || entry.bsYear == bsDate.year)
            val matchesAd = entry.adMonth > 0 && entry.adDay > 0 &&
                entry.adMonth == adDate.month && entry.adDay == adDate.day
            if (matchesBs || matchesAd) {
                result.add(entry)
            }
        }

        // Dynamic Sankranti / Ekadashi / Purnima / Aunsi entries for any year (1970..2100)
        if (bsDate.day == 1 && bsDate.month != 1 && bsDate.month != 10) {
            result.add(
                OfficialHolidayEntry(
                    id = "sankranti_${bsDate.toIsoKey()}",
                    bsYear = bsDate.year,
                    bsMonth = bsDate.month,
                    bsDay = 1,
                    titleNp = "${NepaliNumerals.BS_MONTHS_NP[bsDate.month - 1]} संक्रान्ति",
                    titleEn = "${NepaliNumerals.BS_MONTHS_EN[bsDate.month - 1]} Sankranti",
                    descriptionNp = "संक्रान्ति सूर्यले एक राशिबाट अर्को राशिमा प्रवेश गर्ने समय हो। नेपाली सौर पात्रोमा यस दिनबाट नयाँ महिना सुरु हुन्छ।",
                    descriptionEn = "Sankranti marks the passage of the Sun from one zodiac sign to the next. It begins a new month in the Nepali solar calendar.",
                    category = "OBSERVANCE",
                    isPublicHoliday = false
                )
            )
        }

        if (panchang != null) {
            if (panchang.isEkadashi) {
                result.add(
                    OfficialHolidayEntry(
                        id = "ekadashi_${bsDate.toIsoKey()}",
                        bsYear = bsDate.year,
                        bsMonth = bsDate.month,
                        bsDay = bsDate.day,
                        titleNp = "${panchang.lunarMonthNp} ${panchang.pakshaNp} एकादशी व्रत",
                        titleEn = "${panchang.lunarMonthEn} ${panchang.pakshaEn} Ekadashi Vrata",
                        descriptionNp = "चन्द्रमासको प्रत्येक पक्षको एघारौँ तिथिलाई एकादशी भनिन्छ। यस दिन धेरै भक्तजन विष्णुको पूजा, भजन र व्रत गर्छन्।",
                        descriptionEn = "Ekadashi is the eleventh lunar day of each half of the lunar month. Many devotees honour Vishnu through prayer, singing and fasting.",
                        category = "VRATA",
                        isPublicHoliday = false
                    )
                )
            } else if (panchang.isPurnima && result.none { it.titleEn.contains("Purnima", true) || it.titleEn.contains("Jayanti", true) || it.titleEn.contains("Holi", true) || it.titleEn.contains("Punhi", true) }) {
                result.add(
                    OfficialHolidayEntry(
                        id = "purnima_${bsDate.toIsoKey()}",
                        bsYear = bsDate.year,
                        bsMonth = bsDate.month,
                        bsDay = bsDate.day,
                        titleNp = "${panchang.lunarMonthNp} पूर्णिमा",
                        titleEn = "${panchang.lunarMonthEn} Purnima",
                        descriptionNp = "शुक्ल पक्षको अन्तिम तिथिमा चन्द्रमा पूर्ण देखिन्छ। ठाउँ र परम्पराअनुसार पूर्णिमामा पूजा, तीर्थस्नान र दान गर्ने चलन छ।",
                        descriptionEn = "Purnima closes the waxing half of the lunar month. Families may mark the full moon with prayers, ritual bathing or charitable gifts.",
                        category = "VRATA",
                        isPublicHoliday = false
                    )
                )
            } else if (panchang.isAunsi && result.none { it.titleEn.contains("Laxmi", true) || it.titleEn.contains("Jatra", true) }) {
                result.add(
                    OfficialHolidayEntry(
                        id = "aunsi_${bsDate.toIsoKey()}",
                        bsYear = bsDate.year,
                        bsMonth = bsDate.month,
                        bsDay = bsDate.day,
                        titleNp = "${panchang.lunarMonthNp} औंसी (अमावस्या)",
                        titleEn = "${panchang.lunarMonthEn} Aunsi (New Moon)",
                        descriptionNp = "औंसी कृष्ण पक्षको अन्तिम तिथि हो। यस समय रातमा चन्द्रमा देखिँदैन। धेरै परिवारले पितृको सम्झनामा तर्पण वा दान गर्छन्।",
                        descriptionEn = "Aunsi ends the waning half of the lunar month, when the Moon is not visible in the night sky. Many families remember their ancestors with offerings of water or gifts to others.",
                        category = "VRATA",
                        isPublicHoliday = false
                    )
                )
            }
        }

        return result
    }

    fun getUpcomingHolidaysAndFestivals(
        fromAdDate: AdDate,
        horizonDays: Int = 120,
        includeNonPublic: Boolean = true
    ): List<UpcomingOfficialItem> {
        val items = mutableListOf<UpcomingOfficialItem>()
        for (offset in 0..horizonDays) {
            val ad = BsCalendarEngine.addDays(fromAdDate, offset)
            if (ad > BsCalendarEngine.MAX_AD_DATE) break
            val bs = BsCalendarEngine.adToBs(ad)
            val entries = getEntriesForDate(bs, ad, null)
            for (entry in entries) {
                if (includeNonPublic || entry.isPublicHoliday) {
                    if (entry.parsedCategory() != np.com.patro.offline.model.HolidayCategory.OBSERVANCE || entry.isPublicHoliday) {
                        items.add(UpcomingOfficialItem(bs, ad, entry, offset.toLong()))
                    }
                }
            }
        }
        return items
    }

    fun getNextPublicHoliday(fromAdDate: AdDate): UpcomingOfficialItem? {
        for (offset in 0..366) {
            val ad = BsCalendarEngine.addDays(fromAdDate, offset)
            if (ad > BsCalendarEngine.MAX_AD_DATE) break
            val bs = BsCalendarEngine.adToBs(ad)
            val holiday = getEntriesForDate(bs, ad, null).firstOrNull { it.isPublicHoliday }
            if (holiday != null) {
                return UpcomingOfficialItem(bs, ad, holiday, offset.toLong())
            }
        }
        return null
    }

    fun getEntriesInBsMonth(bsYear: Int, bsMonth: Int): Map<Int, List<OfficialHolidayEntry>> {
        val daysInMonth = BsCalendarEngine.getDaysInBsMonth(bsYear, bsMonth)
        val map = mutableMapOf<Int, MutableList<OfficialHolidayEntry>>()
        for (day in 1..daysInMonth) {
            val bs = BsDate(bsYear, bsMonth, day)
            val ad = BsCalendarEngine.bsToAd(bs)
            val panchang = PanchangEngine.calculateForDate(bs)
            val entries = getEntriesForDate(bs, ad, panchang)
            if (entries.isNotEmpty()) {
                map[day] = entries.toMutableList()
            }
        }
        return map
    }
}

package np.com.patro.offline.model

data class CityPreset(
    val id: String,
    val nameNp: String,
    val nameEn: String,
    val provinceNp: String,
    val provinceEn: String,
    val latitude: Double,
    val longitude: Double
)

data class TimeWindow(
    val startMinutes: Int, // Minutes from 00:00 NPT (can be < 0 or >= 1440 normalized on display)
    val endMinutes: Int
)

data class PanchangInfo(
    val bsDate: BsDate,
    val adDate: AdDate,
    val weekdayIndex: Int, // 0=Sunday .. 6=Saturday
    val lunarMonthNp: String,
    val lunarMonthEn: String,
    val pakshaIndex: Int, // 0=Shukla, 1=Krishna
    val pakshaNp: String,
    val pakshaEn: String,
    val tithiNumber: Int, // 1..30 (1..15 Shukla, 16..30 Krishna)
    val tithiNameNp: String,
    val tithiNameEn: String,
    val tithiEndTime: String,
    val nakshatraIndex: Int, // 0..26
    val nakshatraNameNp: String,
    val nakshatraNameEn: String,
    val nakshatraPada: Int, // 1..4
    val nakshatraEndTime: String,
    val yogaIndex: Int, // 0..26
    val yogaNameNp: String,
    val yogaNameEn: String,
    val karanaIndex: Int, // 0..10
    val karanaNameNp: String,
    val karanaNameEn: String,
    val chandraRashiIndex: Int, // 0..11
    val chandraRashiNp: String,
    val chandraRashiEn: String,
    val suryaRashiIndex: Int, // 0..11
    val suryaRashiNp: String,
    val suryaRashiEn: String,
    val sunriseTime: String,
    val sunsetTime: String,
    val sunriseMinutes: Int,
    val sunsetMinutes: Int,
    val brahmaMuhurta: TimeWindow,
    val abhijitMuhurta: TimeWindow,
    val godhuliMuhurta: TimeWindow,
    val rahuKaal: TimeWindow,
    val yamaganda: TimeWindow,
    val gulikaKaal: TimeWindow,
    val isBhadraActive: Boolean,
    val bhadraWindow: String?,
    val isPanchakActive: Boolean,
    val panchakTypeNp: String?,
    val panchakTypeEn: String?,
    val isEkadashi: Boolean,
    val isPurnima: Boolean,
    val isAunsi: Boolean,
    val moonIlluminationPercent: Int,
    val city: CityPreset
)

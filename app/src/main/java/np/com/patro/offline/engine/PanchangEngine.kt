package np.com.patro.offline.engine

import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CityPreset
import np.com.patro.offline.model.PanchangInfo
import np.com.patro.offline.model.TimeWindow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure-offline astronomical Panchang & Muhurta calculation engine.
 * Computes Sunrise/Sunset (NOAA solar equations), Sidereal Sun & Moon longitudes
 * (Meeus ELP2000-82 periodic terms + Chitrapaksha/Lahiri Ayanamsa), Tithi, Nakshatra,
 * Yoga, Karana, Chandra/Surya Rashi, Muhurtas, Rahu Kaal, Bhadra, and Panchak.
 */
object PanchangEngine {

    val CITY_PRESETS = listOf(
        CityPreset("kathmandu", "काठमाडौं", "Kathmandu", "बागमती", "Bagmati", 27.7172, 85.3240),
        CityPreset("lalitpur", "ललितपुर", "Lalitpur", "बागमती", "Bagmati", 27.6588, 85.3247),
        CityPreset("pokhara", "पोखरा", "Pokhara", "गण्डकी", "Gandaki", 28.2096, 83.9856),
        CityPreset("biratnagar", "विराटनगर", "Biratnagar", "कोशी", "Koshi", 26.4525, 87.2718),
        CityPreset("bharatpur", "भरतपुर", "Bharatpur", "बागमती", "Bagmati", 27.6766, 84.4325),
        CityPreset("birgunj", "वीरगञ्ज", "Birgunj", "मधेश", "Madhesh", 27.0104, 84.8777),
        CityPreset("butwal", "बुटवल", "Butwal", "लुम्बिनी", "Lumbini", 27.7006, 83.4484),
        CityPreset("dharan", "धरान", "Dharan", "कोशी", "Koshi", 26.8065, 87.2846),
        CityPreset("janakpur", "जनकपुर", "Janakpur", "मधेश", "Madhesh", 26.7271, 85.9407),
        CityPreset("nepalgunj", "नेपालगञ्ज", "Nepalgunj", "लुम्बिनी", "Lumbini", 28.0500, 81.6167),
        CityPreset("dhangadhi", "धनगढी", "Dhangadhi", "सुदूरपश्चिम", "Sudurpashchim", 28.6852, 80.6216),
        CityPreset("namche", "नाम्चे बजार", "Namche Bazaar", "कोशी", "Koshi", 27.8069, 86.7140)
    )

    val DEFAULT_CITY: CityPreset = CITY_PRESETS[0]

    fun getCityById(id: String?): CityPreset =
        CITY_PRESETS.firstOrNull { it.id == id } ?: DEFAULT_CITY

    val TITHIS_NP = arrayOf(
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी",
        "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी",
        "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा",
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी",
        "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी",
        "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "औंसी"
    )

    val TITHIS_SHORT_NP = arrayOf(
        "प्रति.", "द्वि.", "तृती.", "चतु.", "पञ्च.",
        "षष्ठी", "सप्त.", "अष्ट.", "नवमी", "दशमी",
        "एका.", "द्वाद.", "त्रयो.", "चतुर्द.", "पूर्णि.",
        "प्रति.", "द्वि.", "तृती.", "चतु.", "पञ्च.",
        "षष्ठी", "सप्त.", "अष्ट.", "नवमी", "दशमी",
        "एका.", "द्वाद.", "त्रयो.", "चतुर्द.", "औंसी"
    )

    val TITHIS_EN = arrayOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima",
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Aunsi (Amavasya)"
    )

    val TITHIS_SHORT_EN = arrayOf(
        "Prat", "Dwit", "Trit", "Chat", "Panch",
        "Shas", "Sapt", "Asht", "Nava", "Dash",
        "Ekad", "Dwad", "Tray", "Ch14", "Purn",
        "Prat", "Dwit", "Trit", "Chat", "Panch",
        "Shas", "Sapt", "Asht", "Nava", "Dash",
        "Ekad", "Dwad", "Tray", "Ch14", "Aunsi"
    )

    val YOGAS_NP = arrayOf(
        "विष्कुम्भ", "प्रीति", "आयुष्मान्", "सौभाग्य", "शोभन", "अतिगण्ड", "सुकर्मा", "धृति", "शूल",
        "गण्ड", "वृद्धि", "ध्रुव", "व्याघात", "हर्षण", "वज्र", "सिद्धि", "व्यतीपात", "वरीयान्",
        "परिघ", "शिव", "सिद्ध", "साध्य", "शुभ", "शुक्ल", "ब्रह्म", "ऐन्द्र", "वैधृति"
    )

    val YOGAS_EN = arrayOf(
        "Vishkumbha", "Preeti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma", "Dhriti", "Shoola",
        "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata", "Variyana",
        "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti"
    )

    // 11 Karanas: 0..6 movable, 7..10 fixed
    val KARANAS_NP = arrayOf(
        "बव", "बालव", "कौलव", "तैतिल", "गर", "वणिज", "विष्टि (भद्रा)",
        "शकुनि", "चतुष्पाद", "नाग", "किंस्तुघ्न"
    )

    val KARANAS_EN = arrayOf(
        "Bava", "Balava", "Kaulava", "Taitila", "Gara", "Vanija", "Vishti (Bhadra)",
        "Shakuni", "Chatushpada", "Naga", "Kimstughna"
    )

    // Rahu Kaal 1/8th segment (0..7) by weekday (0=Sun..6=Sat)
    private val RAHU_SEGMENT = intArrayOf(7, 1, 6, 4, 5, 3, 2)
    private val YAMAGANDA_SEGMENT = intArrayOf(4, 3, 2, 1, 0, 6, 5)
    private val GULIKA_SEGMENT = intArrayOf(6, 5, 4, 3, 2, 1, 0)

    private fun toRad(deg: Double): Double = deg * PI / 180.0
    private fun toDeg(rad: Double): Double = rad * 180.0 / PI
    private fun norm360(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    fun julianDayZeroUt(ad: AdDate): Double {
        var y = ad.year
        var m = ad.month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + ad.day + b - 1524.5
    }

    /**
     * Computes Sunrise & Sunset in Nepal Standard Time (minutes from 00:00 NPT).
     */
    fun computeSunriseSunsetMinutes(ad: AdDate, city: CityPreset = DEFAULT_CITY): Pair<Int, Int> {
        val jd = julianDayZeroUt(ad) + 0.25 // ~06:00 NPT
        val t = (jd - 2451545.0) / 36525.0
        val l0 = norm360(280.46646 + t * (36000.76983 + 0.0003032 * t))
        val mDeg = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val mRad = toRad(mDeg)
        val c = sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * mRad) * (0.019993 - 0.000101 * t) +
            sin(3 * mRad) * 0.000289
        val sunTrue = l0 + c
        val omega = 125.04 - 1934.136 * t
        val sunApp = sunTrue - 0.00569 - 0.00478 * sin(toRad(omega))
        val obliq0 = 23.0 + (26.0 + (21.448 - t * (46.8150 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliq = obliq0 + 0.00256 * cos(toRad(omega))
        val decl = asin(sin(toRad(obliq)) * sin(toRad(sunApp)))

        val yVar = tan(toRad(obliq / 2.0)).let { it * it }
        val l0Rad = toRad(l0)
        val eqTime = 4.0 * toDeg(
            yVar * sin(2 * l0Rad) -
                2 * e * sin(mRad) +
                4 * e * yVar * sin(mRad) * cos(2 * l0Rad) -
                0.5 * yVar * yVar * sin(4 * l0Rad) -
                1.25 * e * e * sin(2 * mRad)
        )

        val latRad = toRad(city.latitude)
        val cosHa = ((cos(toRad(90.833)) - sin(latRad) * sin(decl)) / (cos(latRad) * cos(decl)))
            .coerceIn(-1.0, 1.0)
        val haDeg = toDeg(acos(cosHa))
        val sunriseUtcMin = 720.0 - 4.0 * (city.longitude + haDeg) - eqTime
        val sunsetUtcMin = 720.0 - 4.0 * (city.longitude - haDeg) - eqTime

        return (sunriseUtcMin + 345.0).roundToInt() to (sunsetUtcMin + 345.0).roundToInt()
    }

    /**
     * Returns Sidereal (SunLon, MoonLon) in degrees [0, 360) for a UT Julian Day.
     */
    fun computeSiderealSunMoon(jdUt: Double): Pair<Double, Double> {
        val t = (jdUt - 2451545.0) / 36525.0
        val l0 = norm360(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val ms = toRad(norm360(357.52911 + 35999.05029 * t - 0.0001537 * t * t))
        val sunC = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(ms) +
            (0.019993 - 0.000101 * t) * sin(2 * ms) +
            0.000289 * sin(3 * ms)
        val omega = toRad(125.04 - 1934.136 * t)
        val sunTrop = l0 + sunC - 0.00569 - 0.00478 * sin(omega)

        val lp = norm360(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t + t * t * t / 538841.0)
        val d = toRad(norm360(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t))
        val mp = toRad(norm360(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t))
        val f = toRad(norm360(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t))
        val a1 = toRad(norm360(119.75 + 131.849 * t))
        val e = 1.0 - 0.002516 * t - 0.0000074 * t * t

        val dl = (
            6288774 * sin(mp) +
                1274027 * sin(2 * d - mp) +
                658314 * sin(2 * d) +
                213618 * sin(2 * mp) -
                185116 * e * sin(ms) -
                114332 * sin(2 * f) +
                58793 * sin(2 * d - 2 * mp) +
                57066 * e * sin(2 * d - ms - mp) +
                53322 * sin(2 * d + mp) +
                45758 * e * sin(2 * d - ms) -
                40923 * e * sin(ms - mp) -
                34720 * sin(d) -
                30383 * e * sin(ms + mp) +
                15327 * sin(2 * d - 2 * f) -
                12528 * sin(mp + 2 * f) +
                10980 * sin(mp - 2 * f) +
                10675 * sin(4 * d - mp) +
                10034 * sin(3 * mp) +
                8548 * sin(4 * d - 2 * mp) -
                7888 * e * sin(2 * d + ms - mp) -
                6766 * e * sin(2 * d + ms) -
                5163 * sin(d - mp) +
                4987 * e * sin(d + ms) +
                4036 * e * sin(2 * d - ms + mp) +
                3994 * sin(2 * d + 2 * mp) +
                3861 * sin(4 * d) +
                3665 * sin(2 * d - 3 * mp) +
                3958 * sin(a1) +
                1962 * sin(toRad(lp) - f)
            ) / 1_000_000.0

        val moonTrop = lp + dl - 0.00478 * sin(omega)
        val ayanamsa = 23.85305556 + 1.396971278 * t + 0.0003088 * t * t
        return norm360(sunTrop - ayanamsa) to norm360(moonTrop - ayanamsa)
    }

    private fun karanaFromHalfTithi(halfTithiIndex: Int): Int {
        return when (halfTithiIndex) {
            0 -> 10 // Kimstughna
            57 -> 7 // Shakuni
            58 -> 8 // Chatushpada
            59 -> 9 // Naga
            else -> (halfTithiIndex - 1) % 7 // 0..6 (6 = Vishti/Bhadra)
        }
    }

    private fun jdUtForNptMinutes(jdZeroUt: Double, nptMinutes: Double): Double =
        jdZeroUt + (nptMinutes - 345.0) / 1440.0

    private fun findTransitionNptMinutes(
        jdZeroUt: Double,
        startNptMin: Double,
        maxHours: Double,
        targetFn: (Double) -> Int
    ): Double? {
        val initial = targetFn(jdUtForNptMinutes(jdZeroUt, startNptMin))
        val stepMin = 20.0
        var cur = startNptMin
        val endMin = startNptMin + maxHours * 60.0
        while (cur < endMin) {
            val next = min(cur + stepMin, endMin)
            if (targetFn(jdUtForNptMinutes(jdZeroUt, next)) != initial) {
                var lo = cur
                var hi = next
                repeat(12) {
                    val mid = 0.5 * (lo + hi)
                    if (targetFn(jdUtForNptMinutes(jdZeroUt, mid)) == initial) {
                        lo = mid
                    } else {
                        hi = mid
                    }
                }
                return hi
            }
            cur = next
        }
        return null
    }

    private fun findLunarMonthIndex(jdSunriseUt: Double, tithiNumber: Int): Int {
        val (sun0, moon0) = computeSiderealSunMoon(jdSunriseUt)
        val diff = norm360(moon0 - sun0)
        // Approximate days since preceding New Moon
        var jdCursor = jdSunriseUt - (diff / 12.190749)
        // Refine new moon where (moon - sun) crosses 0
        repeat(6) {
            val (s, m) = computeSiderealSunMoon(jdCursor)
            var d = norm360(m - s)
            if (d > 180.0) d -= 360.0
            jdCursor -= d / 12.190749
        }
        val (sunAtNewMoon, _) = computeSiderealSunMoon(jdCursor)
        val amantaIdx = (floor(sunAtNewMoon / 30.0).toInt()) % 12
        return if (tithiNumber <= 15) amantaIdx else (amantaIdx + 1) % 12
    }

    fun calculateForDate(
        bsDate: BsDate,
        city: CityPreset = DEFAULT_CITY,
        isNepaliLanguage: Boolean = false
    ): PanchangInfo {
        val adDate = BsCalendarEngine.bsToAd(bsDate)
        return calculateForAdAndBs(bsDate, adDate, city, isNepaliLanguage)
    }

    fun calculateForAdDate(
        adDate: AdDate,
        city: CityPreset = DEFAULT_CITY,
        isNepaliLanguage: Boolean = false
    ): PanchangInfo {
        val bsDate = BsCalendarEngine.adToBs(adDate)
        return calculateForAdAndBs(bsDate, adDate, city, isNepaliLanguage)
    }

    private fun calculateForAdAndBs(
        bsDate: BsDate,
        adDate: AdDate,
        city: CityPreset,
        isNepali: Boolean
    ): PanchangInfo {
        val weekday = BsCalendarEngine.weekdayIndex(adDate)
        val jdZero = julianDayZeroUt(adDate)
        val (srMin, ssMin) = computeSunriseSunsetMinutes(adDate, city)
        val jdSunriseUt = jdUtForNptMinutes(jdZero, srMin.toDouble())

        val (sunLon, moonLon) = computeSiderealSunMoon(jdSunriseUt)
        val phaseDiff = norm360(moonLon - sunLon)
        val tithiIdx0 = floor(phaseDiff / 12.0).toInt().coerceIn(0, 29)
        val tithiNum = tithiIdx0 + 1
        val pakshaIdx = if (tithiNum <= 15) 0 else 1

        val nakWidth = 360.0 / 27.0
        val padaWidth = nakWidth / 4.0
        val nakIdx = floor(moonLon / nakWidth).toInt().coerceIn(0, 26)
        val nakPada = (floor((moonLon - nakIdx * nakWidth) / padaWidth).toInt() + 1).coerceIn(1, 4)

        val yogaIdx = floor(norm360(sunLon + moonLon) / nakWidth).toInt().coerceIn(0, 26)
        val halfTithi = floor(phaseDiff / 6.0).toInt().coerceIn(0, 59)
        val karanaIdx = karanaFromHalfTithi(halfTithi)

        val chandraRashi = floor(moonLon / 30.0).toInt().coerceIn(0, 11)
        val suryaRashi = floor(sunLon / 30.0).toInt().coerceIn(0, 11)

        val lunarMonthIdx = findLunarMonthIndex(jdSunriseUt, tithiNum)

        val tithiEndMin = findTransitionNptMinutes(jdZero, srMin.toDouble(), 36.0) { jd ->
            val (s, m) = computeSiderealSunMoon(jd)
            floor(norm360(m - s) / 12.0).toInt().coerceIn(0, 29)
        }
        val nakEndMin = findTransitionNptMinutes(jdZero, srMin.toDouble(), 36.0) { jd ->
            val (_, m) = computeSiderealSunMoon(jd)
            floor(m / nakWidth).toInt().coerceIn(0, 26)
        }

        val tithiEndStr = formatTransitionTime(tithiEndMin, isNepali)
        val nakEndStr = formatTransitionTime(nakEndMin, isNepali)

        // Muhurtas & Inauspicious Windows
        val dayLen = max(1, ssMin - srMin)
        val solarNoon = (srMin + ssMin) / 2
        val muhurtaWidth = (dayLen / 15.0).roundToInt().coerceAtLeast(36)
        val abhijit = TimeWindow(solarNoon - muhurtaWidth / 2, solarNoon + muhurtaWidth / 2)
        val brahma = TimeWindow(srMin - 96, srMin - 48)
        val godhuli = TimeWindow(ssMin - 24, ssMin + 24)

        fun segmentWindow(segIndex: Int): TimeWindow {
            val segLen = dayLen / 8.0
            val start = srMin + (segIndex * segLen).roundToInt()
            val end = srMin + ((segIndex + 1) * segLen).roundToInt()
            return TimeWindow(start, end)
        }

        val rahuKaal = segmentWindow(RAHU_SEGMENT[weekday])
        val yamaganda = segmentWindow(YAMAGANDA_SEGMENT[weekday])
        val gulikaKaal = segmentWindow(GULIKA_SEGMENT[weekday])

        // Check Bhadra (Vishti Karana == 6) over [00:00, 24:00] NPT
        val bhadraWindow = computeBhadraWindow(jdZero, isNepali)

        // Check Panchak (Moon in 300..360 degrees at sunrise or midday)
        val (_, moonMidday) = computeSiderealSunMoon(jdUtForNptMinutes(jdZero, 720.0))
        val isPanchak = moonLon >= 300.0 || moonMidday >= 300.0
        val (panchakNp, panchakEn) = if (isPanchak) panchakType(weekday) else null to null

        // Illumination percentage: 0% at Aunsi, 100% at Purnima
        val illumination = ((1.0 - cos(toRad(phaseDiff))) * 50.0).roundToInt().coerceIn(0, 100)

        return PanchangInfo(
            bsDate = bsDate,
            adDate = adDate,
            weekdayIndex = weekday,
            lunarMonthNp = NepaliNumerals.LUNAR_MONTHS_NP[lunarMonthIdx],
            lunarMonthEn = NepaliNumerals.LUNAR_MONTHS_EN[lunarMonthIdx],
            pakshaIndex = pakshaIdx,
            pakshaNp = if (pakshaIdx == 0) "शुक्ल पक्ष" else "कृष्ण पक्ष",
            pakshaEn = if (pakshaIdx == 0) "Shukla Paksha" else "Krishna Paksha",
            tithiNumber = tithiNum,
            tithiNameNp = TITHIS_NP[tithiIdx0],
            tithiNameEn = TITHIS_EN[tithiIdx0],
            tithiEndTime = tithiEndStr,
            nakshatraIndex = nakIdx,
            nakshatraNameNp = GunaMilanEngine.NAKSHATRAS_NP[nakIdx],
            nakshatraNameEn = GunaMilanEngine.NAKSHATRAS_EN[nakIdx],
            nakshatraPada = nakPada,
            nakshatraEndTime = nakEndStr,
            yogaIndex = yogaIdx,
            yogaNameNp = YOGAS_NP[yogaIdx],
            yogaNameEn = YOGAS_EN[yogaIdx],
            karanaIndex = karanaIdx,
            karanaNameNp = KARANAS_NP[karanaIdx],
            karanaNameEn = KARANAS_EN[karanaIdx],
            chandraRashiIndex = chandraRashi,
            chandraRashiNp = GunaMilanEngine.RASHIS_NP[chandraRashi],
            chandraRashiEn = GunaMilanEngine.RASHIS_EN[chandraRashi],
            suryaRashiIndex = suryaRashi,
            suryaRashiNp = GunaMilanEngine.RASHIS_NP[suryaRashi],
            suryaRashiEn = GunaMilanEngine.RASHIS_EN[suryaRashi],
            sunriseTime = NepaliNumerals.formatTimeMinutes(srMin, isNepali),
            sunsetTime = NepaliNumerals.formatTimeMinutes(ssMin, isNepali),
            sunriseMinutes = srMin,
            sunsetMinutes = ssMin,
            brahmaMuhurta = brahma,
            abhijitMuhurta = abhijit,
            godhuliMuhurta = godhuli,
            rahuKaal = rahuKaal,
            yamaganda = yamaganda,
            gulikaKaal = gulikaKaal,
            isBhadraActive = bhadraWindow != null,
            bhadraWindow = bhadraWindow,
            isPanchakActive = isPanchak,
            panchakTypeNp = panchakNp,
            panchakTypeEn = panchakEn,
            isEkadashi = tithiNum == 11 || tithiNum == 26,
            isPurnima = tithiNum == 15,
            isAunsi = tithiNum == 30,
            moonIlluminationPercent = illumination,
            city = city
        )
    }

    private fun computeBhadraWindow(jdZero: Double, isNepali: Boolean): String? {
        fun isVishti(minNpt: Double): Boolean {
            val (s, m) = computeSiderealSunMoon(jdUtForNptMinutes(jdZero, minNpt))
            val ht = floor(norm360(m - s) / 6.0).toInt().coerceIn(0, 59)
            return karanaFromHalfTithi(ht) == 6
        }

        var firstTrue: Double? = null
        var lastTrue: Double? = null
        var m = 0.0
        while (m <= 1440.0) {
            if (isVishti(m)) {
                if (firstTrue == null) firstTrue = m
                lastTrue = m
            }
            m += 15.0
        }
        val firstMatch = firstTrue ?: return null
        val lastMatch = lastTrue ?: return null

        // Refine start & end
        var startMin: Double = firstMatch
        if (firstMatch > 0.0) {
            var lo: Double = max(0.0, firstMatch - 15.0)
            var hi: Double = firstMatch
            repeat(10) {
                val mid = 0.5 * (lo + hi)
                if (isVishti(mid)) hi = mid else lo = mid
            }
            startMin = hi
        }

        var endMin: Double = lastMatch
        if (lastMatch < 1440.0) {
            var lo: Double = lastMatch
            var hi: Double = min(1440.0, lastMatch + 15.0)
            repeat(10) {
                val mid = 0.5 * (lo + hi)
                if (isVishti(mid)) lo = mid else hi = mid
            }
            endMin = lo
        } else {
            // Check beyond midnight up to +12h
            val extra = findTransitionNptMinutes(jdZero, 1440.0, 14.0) { jd ->
                val (s, mn) = computeSiderealSunMoon(jd)
                val ht = floor(norm360(mn - s) / 6.0).toInt().coerceIn(0, 59)
                if (karanaFromHalfTithi(ht) == 6) 1 else 0
            }
            if (extra != null) endMin = extra
        }

        val startStr = NepaliNumerals.formatTimeMinutes(startMin.roundToInt(), isNepali)
        val endStr = if (endMin >= 1440.0) {
            val base = NepaliNumerals.formatTimeMinutes(endMin.roundToInt(), isNepali)
            if (isNepali) "$base (+१ दिन)" else "$base (+1d)"
        } else {
            NepaliNumerals.formatTimeMinutes(endMin.roundToInt(), isNepali)
        }
        return "$startStr – $endStr"
    }

    private fun panchakType(weekdayIndex: Int): Pair<String, String> = when (weekdayIndex) {
        0 -> "रोग पञ्चक (शुभ कार्यमा सावधानी)" to "Rog Panchak (Caution on new ventures)"
        1 -> "राज पञ्चक (शुभ/प्रशासनिक अनुकूल)" to "Raj Panchak (Favorable / Administrative)"
        2 -> "अग्नि पञ्चक (अग्नि/निर्माण सावधानी)" to "Agni Panchak (Fire & construction caution)"
        5 -> "चोर पञ्चक (यात्रा/धन सावधानी)" to "Chor Panchak (Travel & valuables caution)"
        6 -> "मृत्यु पञ्चक (दक्षिण यात्रा वर्जित)" to "Mrityu Panchak (Avoid risky undertakings)"
        else -> "पञ्चक चालु (सामान्य)" to "Panchak Active (Normal)"
    }

    private fun formatTransitionTime(minutesNpt: Double?, isNepali: Boolean): String {
        if (minutesNpt == null) return if (isNepali) "पूरा दिन" else "Full Day"
        val rounded = minutesNpt.roundToInt()
        val timeStr = NepaliNumerals.formatTimeMinutes(rounded, isNepali)
        return if (rounded >= 1440) {
            if (isNepali) "भोलि $timeStr सम्म" else "Till $timeStr (+1d)"
        } else {
            if (isNepali) "$timeStr सम्म" else "Till $timeStr"
        }
    }
}

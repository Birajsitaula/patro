package np.com.patro.offline.engine

import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate

object NepaliNumerals {

    private val NEPALI_DIGITS = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

    val BS_MONTHS_NP = arrayOf(
        "वैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कार्तिक", "मंसिर", "पुष", "माघ", "फागुन", "चैत"
    )

    val BS_MONTHS_EN = arrayOf(
        "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
    )

    val AD_MONTHS_NP = arrayOf(
        "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
        "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर"
    )

    val AD_MONTHS_EN = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val AD_MONTHS_SHORT_EN = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val WEEKDAYS_NP = arrayOf(
        "आइतबार", "सोमबार", "मंगलबार", "बुधबार", "बिहीबार", "शुक्रबार", "शनिबार"
    )

    val WEEKDAYS_SHORT_NP = arrayOf(
        "आइत", "सोम", "मंगल", "बुध", "बिही", "शुक्र", "शनि"
    )

    val WEEKDAYS_EN = arrayOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    val WEEKDAYS_SHORT_EN = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    val LUNAR_MONTHS_NP = arrayOf(
        "वैशाख", "जेष्ठ", "आषाढ", "श्रावण", "भाद्रपद", "आश्विन",
        "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुण", "चैत्र"
    )

    val LUNAR_MONTHS_EN = arrayOf(
        "Vaishakha", "Jyeshtha", "Ashadha", "Shravana", "Bhadrapada", "Ashwin",
        "Kartik", "Margashirsha", "Pausha", "Magha", "Phalguna", "Chaitra"
    )

    fun toNepaliDigits(number: Int): String = toNepaliDigits(number.toString())

    fun toNepaliDigits(number: Long): String = toNepaliDigits(number.toString())

    fun toNepaliDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(NEPALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun localizeDigits(text: String, isNepali: Boolean): String =
        if (isNepali) toNepaliDigits(text) else text

    fun formatBsDate(bs: BsDate, isNepali: Boolean): String {
        return if (isNepali) {
            "${toNepaliDigits(bs.day)} ${BS_MONTHS_NP[bs.month - 1]} ${toNepaliDigits(bs.year)}"
        } else {
            "${bs.day} ${BS_MONTHS_EN[bs.month - 1]} ${bs.year}"
        }
    }

    fun formatAdDate(ad: AdDate, isNepali: Boolean): String {
        return if (isNepali) {
            "${toNepaliDigits(ad.day)} ${AD_MONTHS_NP[ad.month - 1]} ${toNepaliDigits(ad.year)}"
        } else {
            "${ad.day} ${AD_MONTHS_EN[ad.month - 1]} ${ad.year}"
        }
    }

    fun formatTimeMinutes(minutes: Int, isNepali: Boolean): String {
        val norm = ((minutes % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        val raw = "%02d:%02d".format(h, m)
        return localizeDigits(raw, isNepali)
    }
}

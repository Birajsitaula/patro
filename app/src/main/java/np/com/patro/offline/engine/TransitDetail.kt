package np.com.patro.offline.engine

// Traditional interpretations of the Moon's position relative to the birth sign.
object TransitDetail {
    private val themes = listOf(
        "आफ्नो मन र दिनचर्या" to "Mood and daily routines",
        "बोली र पारिवारिक खर्च" to "Speech and household spending",
        "साहस र संवाद" to "Initiative and communication",
        "घर र मनको शान्ति" to "Home and emotional comfort",
        "सिकाइ र सिर्जना" to "Learning and creativity",
        "दैनिक काम र चुनौती" to "Daily tasks and challenges",
        "साझेदारी र सम्बन्ध" to "Relationships and cooperation",
        "परिवर्तन र अनिश्चितता" to "Change and uncertainty",
        "अध्ययन र मार्गदर्शन" to "Study and mentorship",
        "काम र जिम्मेवारी" to "Work and responsibility",
        "मित्रता र सामूहिक लक्ष्य" to "Friends and shared goals",
        "विश्राम र आत्मचिन्तन" to "Rest and reflection"
    )

    fun explain(house: Int, np: Boolean): String {
        val theme = themes[house - 1]
        return if (np) {
            "जन्मराशिलाई पहिलो भाव मानेर गन्दा यस दिन चन्द्रमा ${NepaliNumerals.toNepaliDigits(house)} नम्बर भावमा पर्छ। परम्परागत ज्योतिषमा यस भावलाई ${theme.first}सँग जोडिन्छ।"
        } else {
            "Counting your birth sign as the first house places the Moon in house $house on this date. Traditional astrology associates this house with ${theme.second.lowercase()}."
        }
    }
}

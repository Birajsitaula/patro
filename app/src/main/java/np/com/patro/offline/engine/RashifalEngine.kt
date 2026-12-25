package np.com.patro.offline.engine

import np.com.patro.offline.model.PanchangInfo
import np.com.patro.offline.model.RashifalItem

object RashifalEngine {

    private val COLORS_NP = arrayOf("रातो", "सेतो", "हरियो", "चम्किलो पहेँलो", "सुन्तला", "नीलो", "गुलाबी")
    private val COLORS_EN = arrayOf("Crimson", "Ivory White", "Emerald", "Golden Yellow", "Saffron", "Royal Blue", "Rose")

    // Traditional Chandra Gochar house meanings (house 1..12 from natal Rashi)
    // Good houses: 1, 3, 6, 7, 10, 11; Moderate: 2, 5, 9; Caution: 4, 8, 12
    fun generateDailyRashifal(panchang: PanchangInfo): List<RashifalItem> {
        val moonRashi = panchang.chandraRashiIndex // 0..11
        val seed = panchang.bsDate.year * 17 + panchang.bsDate.month * 31 + panchang.bsDate.day + panchang.weekdayIndex

        return (0 until 12).map { natalRashi ->
            val house = ((moonRashi - natalRashi + 12) % 12) + 1
            val (stars, npText, enText) = guidanceForHouse(house, panchang.weekdayIndex)
            val colorIdx = (natalRashi + panchang.weekdayIndex + house) % COLORS_NP.size
            val luckyNumber = ((natalRashi + house + seed) % 9) + 1
            RashifalItem(
                rashiIndex = natalRashi,
                rashiNp = GunaMilanEngine.RASHIS_NP[natalRashi],
                rashiEn = GunaMilanEngine.RASHIS_EN[natalRashi],
                chandraHouse = house,
                ratingStars = stars,
                summaryNp = npText,
                summaryEn = enText,
                luckyColorNp = COLORS_NP[colorIdx],
                luckyColorEn = COLORS_EN[colorIdx],
                luckyNumber = luckyNumber
            )
        }
    }

    private fun guidanceForHouse(house: Int, weekdayIndex: Int): Triple<Int, String, String> {
        val isBeneficDay = weekdayIndex in setOf(1, 3, 4, 5)
        return when (house) {
            1 -> Triple(
                5,
                "चन्द्रमा लग्नमा गोचर गर्नाले आत्मविश्वास, उत्साह र मन प्रसन्न रहनेछ। नयाँ कार्य थालनीका लागि शुभ समय छ।",
                "Moon transits your sign, boosting confidence, clarity, and energy for fresh starts."
            )
            2 -> Triple(
                if (isBeneficDay) 4 else 3,
                "आर्थिक लेनदेन र पारिवारिक संवादमा संयम अपनाउँदा लाभ मिल्नेछ। वाणीमा मिठास राख्नुहोला।",
                "Thoughtful speech and steady financial planning bring supportive family outcomes."
            )
            3 -> Triple(
                5,
                "पराक्रम र साहस बढ्ने दिन छ। दाजुभाइ तथा सहकर्मीको सहयोगले रोकिएका काम पूरा हुनेछन्।",
                "Courage and initiative shine today; siblings and colleagues help finish pending tasks."
            )
            4 -> Triple(
                2,
                "घरेलु कामकाजमा व्यस्तता बढ्न सक्छ। मन शान्त राख्दै आमाबुबाको स्वास्थ्य र विश्राममा ध्यान दिनुहोस्।",
                "Domestic responsibilities keep you busy; prioritize calm rest and family care."
            )
            5 -> Triple(
                4,
                "अध्ययन, सिर्जनात्मक सोच र सन्तान पक्षबाट सुखद समाचार प्राप्त हुनेछ। बुद्धि-विवेकले साथ दिनेछ।",
                "Strong focus for study, creative plans, and joyful news around loved ones."
            )
            6 -> Triple(
                5,
                "प्रतिस्पर्धा र कार्यक्षेत्रमा विजय प्राप्त हुनेछ। स्वास्थ्यमा सुधार आउने तथा शत्रु पक्ष कमजोर बन्ने योग छ।",
                "Favorable day for overcoming obstacles, health recovery, and work achievements."
            )
            7 -> Triple(
                4,
                "साझेदारी व्यवसाय, यात्रा र दाम्पत्य जीवनमा मधुरता रहनेछ। आपसी सल्लाहबाट फाइदा पुग्नेछ।",
                "Partnerships, short journeys, and mutual collaboration bring positive results."
            )
            8 -> Triple(
                2,
                "अनावश्यक जोखिम र हतारका निर्णयबाट जोगिनुहोस्। नियमित दिनचर्या र इष्टदेवको स्मरण लाभदायक हुनेछ।",
                "Avoid rushed decisions or risky commitments; stick to steady routines and patience."
            )
            9 -> Triple(
                4,
                "भाग्यको साथ मिल्ने तथा धार्मिक वा सामाजिक कार्यमा मन लाग्नेछ। गुरुजनबाट उचित मार्गदर्शन पाइनेछ।",
                "Fortunate alignment for learning, spiritual reflection, and guidance from mentors."
            )
            10 -> Triple(
                5,
                "कर्मक्षेत्रमा मान-सम्मान र पद-प्रतिष्ठा बढ्ने समय छ। वरिष्ठ व्यक्तिहरूको प्रशंसा प्राप्त हुनेछ।",
                "Career momentum rises with recognition from seniors and productive leadership."
            )
            11 -> Triple(
                5,
                "आयआर्जनका नयाँ स्रोत खुल्ने र मित्रजनसँगको भेटघाट फलदायी रहने उत्तम योग छ।",
                "Strong gains, rewarding friendships, and fulfillment of practical goals."
            )
            else -> Triple(
                2,
                "खर्चमा नियन्त्रण राख्दै आवश्यक योजना मात्रै अघि बढाउनुहोला। साँझपछि मन हल्का हुनेछ।",
                "Keep expenses disciplined and focus on quiet preparation; clarity improves by evening."
            )
        }
    }
}

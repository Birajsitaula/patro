package np.com.patro.offline.engine

import np.com.patro.offline.model.GunaMilanResult
import np.com.patro.offline.model.KootScore
import java.util.Locale

object GunaMilanEngine {

    // 27 Nakshatra names (0..26)
    val NAKSHATRAS_NP = arrayOf(
        "अश्विनी", "भरणी", "कृत्तिका", "रोहिणी", "मृगशिरा", "आर्द्रा",
        "पुनर्वसु", "पुष्य", "आश्लेषा", "मघा", "पूर्वफाल्गुनी", "उत्तरफाल्गुनी",
        "हस्त", "चित्रा", "स्वाती", "विशाखा", "अनुराधा", "ज्येष्ठा",
        "मूल", "पूर्वाषाढा", "उत्तराषाढा", "श्रवण", "धनिष्ठा", "शतभिषा",
        "पूर्वभाद्रपद", "उत्तरभाद्रपद", "रेवती"
    )

    val NAKSHATRAS_EN = arrayOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra",
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha",
        "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )

    val RASHIS_NP = arrayOf(
        "मेष", "वृषभ", "मिथुन", "कर्कट", "सिंह", "कन्या",
        "तुला", "वृश्चिक", "धनु", "मकर", "कुम्भ", "मीन"
    )

    val RASHIS_EN = arrayOf(
        "Mesha (Aries)", "Vrishabha (Taurus)", "Mithuna (Gemini)", "Karkata (Cancer)",
        "Simha (Leo)", "Kanya (Virgo)", "Tula (Libra)", "Vrishchika (Scorpio)",
        "Dhanu (Sagittarius)", "Makara (Capricorn)", "Kumbha (Aquarius)", "Meena (Pisces)"
    )

    // Pada-to-Nakshatra syllable hint prefixes (English phonetic prefixes for Naam Akshara)
    private val SYLLABLE_TO_NAKSHATRA = listOf(
        listOf("chu", "che", "cho", "la") to 0,
        listOf("li", "lu", "le", "lo") to 1,
        listOf("a", "i", "u", "e") to 2,
        listOf("o", "va", "vi", "vu", "wa", "wi", "wu") to 3,
        listOf("ve", "vo", "ka", "ki", "we", "wo") to 4,
        listOf("ku", "gha", "nga", "chha") to 5,
        listOf("ke", "ko", "ha", "hi") to 6,
        listOf("hu", "he", "ho", "da") to 7,
        listOf("di", "du", "de", "do") to 8,
        listOf("ma", "mi", "mu", "me") to 9,
        listOf("mo", "ta", "ti", "tu") to 10,
        listOf("te", "to", "pa", "pi") to 11,
        listOf("pu", "sha", "na", "tha") to 12,
        listOf("pe", "po", "ra", "ri") to 13,
        listOf("ru", "re", "ro", "taa") to 14,
        listOf("ti", "tu", "te", "to") to 15,
        listOf("na", "ni", "nu", "ne") to 16,
        listOf("no", "ya", "yi", "yu") to 17,
        listOf("ye", "yo", "bha", "bhi") to 18,
        listOf("bhu", "dha", "pha", "fa") to 19,
        listOf("bhe", "bho", "ja", "ji") to 20,
        listOf("ju", "je", "jo", "kha") to 21,
        listOf("ga", "gi", "gu", "ge") to 22,
        listOf("go", "sa", "si", "su") to 23,
        listOf("se", "so", "da", "di") to 24,
        listOf("du", "tha", "jha", "nya") to 25,
        listOf("de", "do", "cha", "chi") to 26
    )

    // Rashi Varna ranks: 4=Brahmin(3,7,11), 3=Kshatriya(0,4,8), 2=Vaishya(1,5,9), 1=Shudra(2,6,10)
    private val RASHI_VARNA = intArrayOf(3, 2, 1, 4, 3, 2, 1, 4, 3, 2, 1, 4)
    private val VARNA_NAMES_NP = arrayOf("", "शूद्र", "वैश्य", "क्षत्रिय", "ब्राह्मण")
    private val VARNA_NAMES_EN = arrayOf("", "Shudra", "Vaishya", "Kshatriya", "Brahmin")

    // Vashya categories: 0=Chatushpada, 1=Manava(Dwipada), 2=Jalachara, 3=Vanachara, 4=Keeta
    // Per Rashi 0..11 (for Dhanu/Makara standard predominant / split by Pada handled in rashiVashya)
    private fun getVashya(rashiIndex: Int, nakshatraIndex: Int, pada: Int): Int {
        return when (rashiIndex) {
            0, 1 -> 0       // Mesha, Vrishabha -> Chatushpada
            2, 5, 6, 10 -> 1 // Mithuna, Kanya, Tula, Kumbha -> Manava
            3, 11 -> 2      // Karkat, Meena -> Jalachara
            4 -> 3          // Simha -> Vanachara
            7 -> 4          // Vrishchik -> Keeta
            8 -> {          // Dhanu: first half Manava, second half Chatushpada
                val globalPada = nakshatraIndex * 4 + (pada - 1)
                val posInRashi = globalPada % 9
                if (posInRashi < 4) 1 else 0
            }
            9 -> {          // Makara: first half Chatushpada, second half Jalachara
                val globalPada = nakshatraIndex * 4 + (pada - 1)
                val posInRashi = globalPada % 9
                if (posInRashi < 4) 0 else 2
            }
            else -> 1
        }
    }

    private val VASHYA_MATRIX = arrayOf(
        // Chatush, Manava, Jalachara, Vanachara, Keeta (Bride row vs Groom col)
        doubleArrayOf(2.0, 1.0, 1.0, 0.0, 1.0), // Chatushpada
        doubleArrayOf(1.0, 2.0, 0.5, 0.0, 1.0), // Manava
        doubleArrayOf(1.0, 0.5, 2.0, 1.0, 1.0), // Jalachara
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, 0.0), // Vanachara
        doubleArrayOf(1.0, 1.0, 1.0, 0.0, 2.0)  // Keeta
    )

    // Yoni (0..13) for each of the 27 Nakshatras
    // 0:Ashwa, 1:Gaja, 2:Mesha, 3:Sarpa, 4:Shwana, 5:Marjara, 6:Mushaka,
    // 7:Gau, 8:Mahisha, 9:Vyaghra, 10:Mriga, 11:Vanara, 12:Nakula, 13:Simha
    private val NAKSHATRA_YONI = intArrayOf(
        0, 1, 2, 3, 3, 4, 5, 2, 5,
        6, 6, 7, 8, 9, 8, 9, 10, 10,
        4, 11, 12, 11, 13, 0, 13, 7, 1
    )

    private val YONI_NAMES_NP = arrayOf(
        "अश्व", "गज", "मेष", "सर्प", "श्वान", "मार्जार", "मूषक",
        "गौ", "महिष", "व्याघ्र", "मृग", "वानर", "नकुल", "सिंह"
    )
    private val YONI_NAMES_EN = arrayOf(
        "Ashwa (Horse)", "Gaja (Elephant)", "Mesha (Sheep)", "Sarpa (Serpent)",
        "Shwana (Dog)", "Marjara (Cat)", "Mushaka (Rat)", "Gau (Cow)",
        "Mahisha (Buffalo)", "Vyaghra (Tiger)", "Mriga (Deer)", "Vanara (Monkey)",
        "Nakula (Mongoose)", "Simha (Lion)"
    )

    // Sworn enemy Yoni pairs (score = 0)
    private val YONI_ENEMIES = setOf(
        0 to 8, 8 to 0,   // Horse - Buffalo
        1 to 13, 13 to 1, // Elephant - Lion
        2 to 11, 11 to 2, // Sheep - Monkey
        3 to 12, 12 to 3, // Serpent - Mongoose
        4 to 10, 10 to 4, // Dog - Deer
        5 to 6, 6 to 5,   // Cat - Rat
        7 to 9, 9 to 7    // Cow - Tiger
    )

    // Rashi Lords: 0:Sun, 1:Moon, 2:Mars, 3:Mercury, 4:Jupiter, 5:Venus, 6:Saturn
    private val RASHI_LORD = intArrayOf(2, 5, 3, 1, 0, 3, 5, 2, 4, 6, 6, 4)

    // Natural planetary relationship: 1=Friend, 0=Neutral, -1=Enemy
    private val PLANET_REL = arrayOf(
        // Sun, Moon, Mars, Merc, Jup, Ven, Sat
        intArrayOf(1, 1, 1, 0, 1, -1, -1),   // Sun
        intArrayOf(1, 1, 0, 1, 0, 0, 0),     // Moon
        intArrayOf(1, 1, 1, -1, 1, 0, 0),    // Mars
        intArrayOf(1, -1, 0, 1, 0, 1, 0),    // Mercury
        intArrayOf(1, 1, 1, -1, 1, -1, 0),   // Jupiter
        intArrayOf(-1, -1, 0, 1, 0, 1, 1),   // Venus
        intArrayOf(-1, -1, -1, 1, 0, 1, 1)   // Saturn
    )

    // Gana: 0=Deva, 1=Manushya, 2=Rakshasa
    private val NAKSHATRA_GANA = intArrayOf(
        0, 1, 2, 1, 0, 1, 0, 0, 2,
        2, 1, 1, 0, 2, 0, 2, 0, 2,
        2, 1, 1, 0, 2, 2, 1, 1, 0
    )
    private val GANA_NAMES_NP = arrayOf("देव", "मनुष्य", "राक्षस")
    private val GANA_NAMES_EN = arrayOf("Deva", "Manushya", "Rakshasa")

    // Nadi: 0=Adi, 1=Madhya, 2=Antya
    private val NAKSHATRA_NADI = intArrayOf(
        0, 1, 2, 2, 1, 0, 0, 1, 2,
        2, 1, 0, 0, 1, 2, 2, 1, 0,
        0, 1, 2, 2, 1, 0, 0, 1, 2
    )
    private val NADI_NAMES_NP = arrayOf("आदि", "मध्य", "अन्त्य")
    private val NADI_NAMES_EN = arrayOf("Adi", "Madhya", "Antya")

    fun rashiFromNakshatraPada(nakshatraIndex: Int, pada: Int): Int {
        val clampedNak = nakshatraIndex.coerceIn(0, 26)
        val clampedPada = pada.coerceIn(1, 4)
        val totalPadas = clampedNak * 4 + (clampedPada - 1)
        return (totalPadas / 9) % 12
    }

    fun suggestNakshatraFromName(name: String): Pair<Int, Int>? {
        val cleaned = name.trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return null
        // Check Devanagari initial syllables too, or Latin prefixes longest match first
        for ((prefixes, nak) in SYLLABLE_TO_NAKSHATRA) {
            prefixes.forEachIndexed { pIdx, prefix ->
                if (cleaned.startsWith(prefix)) {
                    return nak to (pIdx + 1)
                }
            }
        }
        return null
    }

    fun calculate(
        brideNakshatra: Int,
        bridePada: Int,
        groomNakshatra: Int,
        groomPada: Int
    ): GunaMilanResult {
        val bNak = brideNakshatra.coerceIn(0, 26)
        val bPada = bridePada.coerceIn(1, 4)
        val gNak = groomNakshatra.coerceIn(0, 26)
        val gPada = groomPada.coerceIn(1, 4)

        val bRashi = rashiFromNakshatraPada(bNak, bPada)
        val gRashi = rashiFromNakshatraPada(gNak, gPada)

        // 1. Varna (max 1)
        val bVarna = RASHI_VARNA[bRashi]
        val gVarna = RASHI_VARNA[gRashi]
        val varnaScore = if (gVarna >= bVarna) 1.0 else 0.0
        val varnaKoot = KootScore(
            key = "varna",
            nameNp = "वर्ण",
            nameEn = "Varna",
            maxScore = 1.0,
            obtainedScore = varnaScore,
            detailNp = "वर: ${VARNA_NAMES_NP[gVarna]}, वधू: ${VARNA_NAMES_NP[bVarna]}",
            detailEn = "Groom: ${VARNA_NAMES_EN[gVarna]}, Bride: ${VARNA_NAMES_EN[bVarna]}"
        )

        // 2. Vashya (max 2)
        val bVashya = getVashya(bRashi, bNak, bPada)
        val gVashya = getVashya(gRashi, gNak, gPada)
        val vashyaScore = VASHYA_MATRIX[bVashya][gVashya]
        val vashyaKoot = KootScore(
            key = "vashya",
            nameNp = "वश्य",
            nameEn = "Vashya",
            maxScore = 2.0,
            obtainedScore = vashyaScore,
            detailNp = if (vashyaScore >= 1.5) "अनुकूल आकर्षण" else if (vashyaScore > 0) "सामान्य सामञ्जस्य" else "प्रतिकूल वश्य",
            detailEn = if (vashyaScore >= 1.5) "Harmonious bond" else if (vashyaScore > 0) "Moderate harmony" else "Low Vashya resonance"
        )

        // 3. Tara (max 3)
        val bToGTara = ((gNak - bNak + 27) % 27) % 9 + 1
        val gToBTara = ((bNak - gNak + 27) % 27) % 9 + 1
        val badTaras = setOf(3, 5, 7)
        val bGood = bToGTara !in badTaras
        val gGood = gToBTara !in badTaras
        val taraScore = when {
            bGood && gGood -> 3.0
            bGood || gGood -> 1.5
            else -> 0.0
        }
        val taraKoot = KootScore(
            key = "tara",
            nameNp = "तारा",
            nameEn = "Tara",
            maxScore = 3.0,
            obtainedScore = taraScore,
            detailNp = "तारा गणना: ${NepaliNumerals.toNepaliDigits(bToGTara)} / ${NepaliNumerals.toNepaliDigits(gToBTara)}",
            detailEn = "Tara counts: $bToGTara / $gToBTara"
        )

        // 4. Yoni (max 4)
        val bYoni = NAKSHATRA_YONI[bNak]
        val gYoni = NAKSHATRA_YONI[gNak]
        val yoniScore = when {
            bYoni == gYoni -> 4.0
            (bYoni to gYoni) in YONI_ENEMIES -> 0.0
            (bYoni + gYoni) % 3 == 0 -> 3.0
            (bYoni + gYoni) % 2 == 0 -> 2.0
            else -> 1.0
        }
        val yoniKoot = KootScore(
            key = "yoni",
            nameNp = "योनि",
            nameEn = "Yoni",
            maxScore = 4.0,
            obtainedScore = yoniScore,
            detailNp = "${YONI_NAMES_NP[gYoni]} × ${YONI_NAMES_NP[bYoni]}",
            detailEn = "${YONI_NAMES_EN[gYoni]} × ${YONI_NAMES_EN[bYoni]}"
        )

        // 5. Graha Maitri (max 5)
        val bLord = RASHI_LORD[bRashi]
        val gLord = RASHI_LORD[gRashi]
        val relBG = PLANET_REL[bLord][gLord]
        val relGB = PLANET_REL[gLord][bLord]
        val maitriScore = when {
            bLord == gLord -> 5.0
            relBG == 1 && relGB == 1 -> 5.0
            (relBG == 1 && relGB == 0) || (relBG == 0 && relGB == 1) -> 4.0
            relBG == 0 && relGB == 0 -> 3.0
            (relBG == 1 && relGB == -1) || (relBG == -1 && relGB == 1) -> 1.0
            (relBG == 0 && relGB == -1) || (relBG == -1 && relGB == 0) -> 0.5
            else -> 0.0
        }
        val maitriKoot = KootScore(
            key = "graha_maitri",
            nameNp = "ग्रह मैत्री",
            nameEn = "Graha Maitri",
            maxScore = 5.0,
            obtainedScore = maitriScore,
            detailNp = if (maitriScore >= 4.0) "राशीश मित्रता उत्तम" else if (maitriScore >= 3.0) "सम राशीश सम्बन्ध" else "राशीश भेद",
            detailEn = if (maitriScore >= 4.0) "Friendly Rashi Lords" else if (maitriScore >= 3.0) "Neutral Lords" else "Challenging Rashi Lords"
        )

        // 6. Gana (max 6)
        val bGana = NAKSHATRA_GANA[bNak]
        val gGana = NAKSHATRA_GANA[gNak]
        val ganaScore = when {
            bGana == gGana -> 6.0
            gGana == 0 && bGana == 1 -> 6.0
            gGana == 1 && bGana == 0 -> 5.0
            gGana == 0 && bGana == 2 -> 1.0
            else -> 0.0
        }
        val ganaKoot = KootScore(
            key = "gana",
            nameNp = "गण",
            nameEn = "Gana",
            maxScore = 6.0,
            obtainedScore = ganaScore,
            detailNp = "वर: ${GANA_NAMES_NP[gGana]}, वधू: ${GANA_NAMES_NP[bGana]}",
            detailEn = "Groom: ${GANA_NAMES_EN[gGana]}, Bride: ${GANA_NAMES_EN[bGana]}"
        )

        // 7. Bhakoot (max 7)
        val rashiDiff = ((gRashi - bRashi + 12) % 12) + 1
        val isDoshaBhakoot = rashiDiff in setOf(2, 5, 6, 8, 9, 12)
        val bhakootScore = if (isDoshaBhakoot) 0.0 else 7.0
        val bhakootDoshaCancelled = isDoshaBhakoot && (bLord == gLord || maitriScore >= 4.0)
        val bhakootKoot = KootScore(
            key = "bhakoot",
            nameNp = "भकूट",
            nameEn = "Bhakoot",
            maxScore = 7.0,
            obtainedScore = bhakootScore,
            detailNp = when {
                !isDoshaBhakoot -> "राशि अन्तर ${NepaliNumerals.toNepaliDigits(rashiDiff)} (शुभ)"
                bhakootDoshaCancelled -> "भकूट दोष भए तापनि ग्रह मैत्रीले परिहार"
                else -> "भकूट दोष (${NepaliNumerals.toNepaliDigits(rashiDiff)}/${NepaliNumerals.toNepaliDigits(14 - rashiDiff)})"
            },
            detailEn = when {
                !isDoshaBhakoot -> "Rashi position $rashiDiff (Auspicious)"
                bhakootDoshaCancelled -> "Bhakoot Dosha mitigated by Graha Maitri"
                else -> "Bhakoot Dosha ($rashiDiff axis)"
            }
        )

        // 8. Nadi (max 8)
        val bNadi = NAKSHATRA_NADI[bNak]
        val gNadi = NAKSHATRA_NADI[gNak]
        val hasRawNadiDosha = bNadi == gNadi
        val nadiScore = if (hasRawNadiDosha) 0.0 else 8.0
        val nadiMitigated = hasRawNadiDosha && (bRashi != gRashi && bNak == gNak && bPada != gPada)
        val nadiKoot = KootScore(
            key = "nadi",
            nameNp = "नाडी",
            nameEn = "Nadi",
            maxScore = 8.0,
            obtainedScore = nadiScore,
            detailNp = "वर: ${NADI_NAMES_NP[gNadi]}, वधू: ${NADI_NAMES_NP[bNadi]}" +
                if (hasRawNadiDosha) " (नाडी दोष)" else "",
            detailEn = "Groom: ${NADI_NAMES_EN[gNadi]}, Bride: ${NADI_NAMES_EN[bNadi]}" +
                if (hasRawNadiDosha) if (nadiMitigated) " (Nadi Dosha - Pada exception)" else " (Nadi Dosha)" else ""
        )

        val scores = listOf(varnaKoot, vashyaKoot, taraKoot, yoniKoot, maitriKoot, ganaKoot, bhakootKoot, nadiKoot)
        val total = scores.sumOf { it.obtainedScore }

        val mangalNoteNp = buildString {
            append("पूर्ण कुण्डलीमा लग्न/चन्द्र/शुक्रबाट १, ४, ७, ८, १२ भावमा मंगल स्थिति जाँच गर्नुपर्दछ। ")
            if (isDoshaBhakoot || hasRawNadiDosha) {
                append("भकूट/नाडी दोषको परिहारका लागि लग्न-कुण्डली र ग्रह-दशा पनि मिलान गर्न उपयुक्त हुन्छ।")
            } else {
                append("नाडी र भकूट दुवै अनुकूल छन्।")
            }
        }
        val mangalNoteEn = buildString {
            append("Verify Mars placement in houses 1, 4, 7, 8, or 12 of full birth charts for Mangal Dosha. ")
            if (isDoshaBhakoot || hasRawNadiDosha) {
                append("Consult full lagna chart exceptions for Bhakoot/Nadi Dosha.")
            } else {
                append("Both Nadi and Bhakoot alignments are favorable.")
            }
        }

        val (verdictNp, verdictEn) = when {
            total >= 28.0 -> "अति उत्तम मिलान" to "Excellent Compatibility"
            total >= 24.0 -> "उत्तम मिलान" to "Very Good Compatibility"
            total >= 18.0 -> "मध्यम / स्वीकार्य मिलान" to "Acceptable / Moderate Match"
            else -> "निम्न मिलान (ज्योतिष परामर्श आवश्यक)" to "Low Match (Chart Review Advised)"
        }

        return GunaMilanResult(
            brideNakshatraIndex = bNak,
            bridePada = bPada,
            brideRashiIndex = bRashi,
            groomNakshatraIndex = gNak,
            groomPada = gPada,
            groomRashiIndex = gRashi,
            kootScores = scores,
            totalScore = total,
            maxScore = 36.0,
            hasNadiDosha = hasRawNadiDosha && !nadiMitigated,
            hasBhakootDosha = isDoshaBhakoot && !bhakootDoshaCancelled,
            mangalNoteNp = mangalNoteNp,
            mangalNoteEn = mangalNoteEn,
            verdictNp = verdictNp,
            verdictEn = verdictEn
        )
    }
}

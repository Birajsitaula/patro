package np.com.patro.offline.keyboard

/** Converts only the current Roman word. No dictionary downloads or typing history. */
object RomanNepali {
    private val words = mapOf(
        "ma" to "म", "maa" to "मा", "malai" to "मलाई", "mero" to "मेरो",
        "hami" to "हामी", "hamro" to "हाम्रो", "timi" to "तिमी", "timro" to "तिम्रो",
        "tapai" to "तपाईं", "hajur" to "हजुर", "yo" to "यो", "tyo" to "त्यो",
        "ho" to "हो", "cha" to "छ", "chha" to "छ", "chu" to "छु", "chhu" to "छु",
        "chhaun" to "छौँ", "huncha" to "हुन्छ", "hunxa" to "हुन्छ", "xa" to "छ",
        "xaina" to "छैन", "chaina" to "छैन", "ke" to "के", "k" to "के",
        "aaja" to "आज", "aja" to "आज", "bholi" to "भोलि", "hijo" to "हिजो",
        "ramro" to "राम्रो", "namaste" to "नमस्ते", "nepal" to "नेपाल", "nepali" to "नेपाली",
        "patro" to "पात्रो", "miti" to "मिति", "sathi" to "साथी", "pani" to "पनि",
        "dhanyabad" to "धन्यवाद", "dhanyavad" to "धन्यवाद", "kathmandu" to "काठमाडौं",
        "garna" to "गर्न", "milcha" to "मिल्छ", "milxa" to "मिल्छ", "kasari" to "कसरी",
        "chaun" to "छौँ", "chhau" to "छौ", "kasto" to "कस्तो", "thik" to "ठीक"
    )
    private val consonants = mapOf(
        "ksh" to "क्ष", "chh" to "छ", "gya" to "ज्ञ", "sh" to "श", "kh" to "ख",
        "gh" to "घ", "ng" to "ङ", "ch" to "च", "jh" to "झ", "ny" to "ञ",
        "th" to "थ", "dh" to "ध", "ph" to "फ", "bh" to "भ",
        "k" to "क", "g" to "ग", "c" to "च", "j" to "ज", "t" to "त",
        "d" to "द", "n" to "न", "p" to "प", "b" to "ब", "m" to "म",
        "y" to "य", "r" to "र", "l" to "ल", "v" to "व", "w" to "व",
        "s" to "स", "h" to "ह", "x" to "छ", "f" to "फ", "q" to "क", "z" to "ज"
    )
    private val vowels = mapOf(
        "aa" to ("आ" to "ा"), "ee" to ("ई" to "ी"), "ii" to ("ई" to "ी"),
        "oo" to ("ऊ" to "ू"), "uu" to ("ऊ" to "ू"), "ai" to ("ऐ" to "ै"),
        "au" to ("औ" to "ौ"), "a" to ("अ" to ""), "i" to ("इ" to "ि"),
        "u" to ("उ" to "ु"), "e" to ("ए" to "े"), "o" to ("ओ" to "ो")
    )

    // Longest digraph/trigraph first, indexed once rather than scanning the alphabet on every tap.
    private val tokens = (vowels.keys + consonants.keys).sortedByDescending { it.length }.groupBy { it[0] }

    fun convert(word: String): String {
        words[word]?.let { return it }
        val output = StringBuilder()
        var i = 0
        var consonant = false
        while (i < word.length) {
            val key = tokens[word[i]]?.firstOrNull { word.startsWith(it, i) } ?: return word
            val forms = vowels[key]
            if (forms != null) {
                output.append(if (consonant) forms.second else forms.first)
                consonant = false
                i += key.length
            } else {
                if (consonant) output.append('्')
                output.append(consonants.getValue(key))
                consonant = true
                i += key.length
            }
        }
        return output.toString()
    }
}

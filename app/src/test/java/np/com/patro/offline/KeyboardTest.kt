package np.com.patro.offline

import np.com.patro.offline.keyboard.RomanNepali
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardTest {
    @Test fun commonRomanWords() {
        assertEquals("नमस्ते नेपाल नेपाली मिति राम्रो छ", "namaste nepal nepali miti ramro xa"
            .split(" ").joinToString(" ") { RomanNepali.convert(it) })
    }

    @Test fun vowelsAndConjuncts() {
        assertEquals("आ", RomanNepali.convert("aa"))
        assertEquals("कि", RomanNepali.convert("ki"))
        assertEquals("खी", RomanNepali.convert("khee"))
        assertEquals("क्र", RomanNepali.convert("kra"))
        assertEquals("भक्त", RomanNepali.convert("bhakta"))
        assertEquals("क्षेत्र", RomanNepali.convert("kshetra"))
        assertEquals("शिव", RomanNepali.convert("shiva"))
    }

    @Test fun recomputesWhenAPrefixChanges() {
        assertEquals("के", RomanNepali.convert("k"))
        assertEquals("ख", RomanNepali.convert("kh"))
        assertEquals("खा", RomanNepali.convert("khaa"))
        assertEquals("ख", RomanNepali.convert("kh"))
        assertEquals("", RomanNepali.convert(""))
    }
}

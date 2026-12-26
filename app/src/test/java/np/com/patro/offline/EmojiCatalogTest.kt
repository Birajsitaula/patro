package np.com.patro.offline

import java.io.File
import np.com.patro.offline.keyboard.RomanNepali
import org.junit.Assert.*
import org.junit.Test

class EmojiCatalogTest {
    @Test fun offlineCatalogIncludesWholeSequencesAndNames() {
        val directory = File("src/main/assets/emoji")
        val glyphs = (0..9).flatMap { group ->
            File(directory, "$group.tsv").readLines().map {
                val (glyph, name) = it.split('\t')
                assertTrue(name.isNotBlank() && glyph.isNotBlank())
                glyph
            }
        }
        assertEquals(3972, glyphs.size)
        assertEquals(glyphs.size, glyphs.toSet().size)
        assertTrue(glyphs.containsAll(listOf("🇳🇵", "👩🏽‍💻", "👍🏿", "❤️")))
    }

    @Test fun romanPrefixesUseLongestAvailableMatch() {
        assertEquals("ख", RomanNepali.convert("kh"))
        assertEquals("क्ष", RomanNepali.convert("ksh"))
        assertEquals("क्षी", RomanNepali.convert("kshee"))
        assertEquals("ज्ञ", RomanNepali.convert("gya"))
    }
}

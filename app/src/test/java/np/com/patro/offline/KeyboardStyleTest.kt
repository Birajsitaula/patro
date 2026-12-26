package np.com.patro.offline

import np.com.patro.offline.keyboard.KeyboardStyle
import np.com.patro.offline.keyboard.Palette
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class KeyboardStyleTest {
    @Test fun automaticFollowsNightModeAndManualChoiceStaysFixed() {
        val auto = KeyboardStyle()
        assertEquals(Palette.MIDNIGHT, auto.colors(true))
        assertEquals(Palette.PEARL, auto.colors(false))
        for (palette in Palette.values()) {
            val manual = auto.copy(palette = palette)
            assertEquals(palette, manual.colors(false))
            assertEquals(palette, manual.colors(true))
        }
    }

    @Test fun capsRowsOnSmallScreens() {
        val large = KeyboardStyle(height = 56)
        assertEquals(56, large.rowHeight(820))
        assertEquals(46, large.rowHeight(660))
        assertEquals(30, large.rowHeight(360))
        assertEquals(38, large.copy(height = 38).rowHeight(820))
    }

    @Test fun textHasContrastOnKeysAndToolbar() {
        fun luminance(rgb: Int): Double {
            fun channel(shift: Int): Double {
                val value = ((rgb shr shift) and 255) / 255.0
                return if (value <= .04045) value / 12.92 else ((value + .055) / 1.055).pow(2.4)
            }
            return .2126 * channel(16) + .7152 * channel(8) + .0722 * channel(0)
        }
        for (palette in Palette.values()) {
            for (surface in listOf(palette.key, palette.start, palette.end)) {
                val foreground = luminance(palette.ink)
                val background = luminance(surface)
                val contrast = (maxOf(foreground, background) + .05) / (minOf(foreground, background) + .05)
                assertTrue("Low contrast for $palette", contrast >= 4.5)
            }
        }
    }
}

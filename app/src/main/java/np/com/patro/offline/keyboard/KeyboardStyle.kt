package np.com.patro.offline.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

internal enum class Palette(
    val title: String, val nepali: String,
    val start: Int, val end: Int, val key: Int, val ink: Int, val accent: Int
) {
    MIDNIGHT("Midnight", "मध्यरात", 0x212226, 0x191A1D, 0x44454A, 0xFAFAFC, 0x90B7FF),
    PEARL("Pearl", "मोती", 0xE7E8EC, 0xDADCE1, 0xFFFFFF, 0x1B1C20, 0x225FCA),
    IRIS("Iris", "बैजनी", 0x382452, 0x171327, 0x4B3964, 0xFBF5FF, 0xDBB7FF),
    ROSE("Rose", "गुलाब", 0xFFE8ED, 0xEFC9D7, 0xFFF8FA, 0x542139, 0xA42053),
    FOREST("Forest", "वन", 0x113D35, 0x091F22, 0x235147, 0xEEFFF5, 0xA0E8AC),
    SAND("Sand", "बालुवा", 0xF9EFDC, 0xEAD4B5, 0xFFFBF1, 0x472E23, 0x934515),
    GLACIER("Glacier", "हिमाल", 0xD6F3FA, 0xAECCE8, 0xF2FBFF, 0x123552, 0x1B529A),
    NOIR("Noir", "कालो", 0x000000, 0x000000, 0x202022, 0xFAFAFA, 0xFFD78D);

    fun label(np: Boolean) = if (np) nepali else title
}

internal val Int.opaque get() = this or 0xff000000.toInt()

internal data class KeyboardStyle(
    val palette: Palette? = null,
    val hue: Int = -1,
    val height: Int = 48,
    val size: Int = 19,
    val radius: Int = 7,
    val gap: Int = 2,
    val bold: Boolean = false,
    val borders: Boolean = true,
    val numbers: Boolean = true,
    val haptic: Boolean = true,
    val sound: Boolean = false
) {
    fun colors(night: Boolean) = palette ?: if (night) Palette.MIDNIGHT else Palette.PEARL

    fun accent(p: Palette): Int {
        if (hue < 0) return p.accent.opaque
        val lightKeys = Color.luminance(p.key.opaque) > 0.5f
        return Color.HSVToColor(floatArrayOf(hue.toFloat(), if (lightKeys) .84f else .44f, if (lightKeys) .54f else 1f))
    }

    fun rowHeight(screenDp: Int): Int {
        val max = when {
            screenDp < 420 -> 30
            screenDp < 570 -> 38
            screenDp < 680 -> 46
            else -> 56
        }
        return height.coerceAtMost(max)
    }

    fun save(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("palette", palette?.name).putInt("hue", hue)
            .putInt("height", height).putInt("size", size).putInt("radius", radius)
            .putInt("gap", gap).putBoolean("bold", bold).putBoolean("borders", borders)
            .putBoolean("numbers", numbers).putBoolean("haptic", haptic)
            .putBoolean("sound", sound).apply()
    }

    companion object {
        private const val FILE = "keyboard_style"
        fun load(context: Context): KeyboardStyle {
            val defaults = KeyboardStyle()
            val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            return with(prefs) {
                KeyboardStyle(
                    Palette.values().find { it.name == getString("palette", null) },
                    getInt("hue", defaults.hue).coerceIn(-1, 359),
                    getInt("height", defaults.height).coerceIn(38, 56),
                    getInt("size", defaults.size).coerceIn(15, 24),
                    getInt("radius", defaults.radius).coerceIn(0, 26),
                    getInt("gap", defaults.gap).coerceIn(1, 4),
                    getBoolean("bold", defaults.bold), getBoolean("borders", defaults.borders),
                    getBoolean("numbers", defaults.numbers), getBoolean("haptic", defaults.haptic),
                    getBoolean("sound", defaults.sound)
                )
            }
        }
    }
}

internal val Context.nightMode: Boolean
    get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

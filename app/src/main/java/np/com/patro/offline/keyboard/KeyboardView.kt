package np.com.patro.offline.keyboard

import android.content.Context
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.HapticFeedbackConstants
import android.widget.ImageButton
import androidx.core.graphics.ColorUtils
import np.com.patro.offline.R
import np.com.patro.offline.data.AppPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

internal enum class Mode(val label: String) {
    NEPALI("नेपाली"), ROMAN("Roman"), ENGLISH("ABC"), SYMBOLS("१२३")
}

internal class KeyboardView(
    context: Context,
    private val connection: () -> InputConnection?,
    private val enter: () -> Unit
) : LinearLayout(context) {
    private var mode = Mode.NEPALI
    private var shifted = false
    private val latinKeys = mutableMapOf<TextView, String>()
    private var shiftButton: ImageButton? = null
    private var pendingSpace: View? = null
    private var roman = ""
    private var preferred = Mode.NEPALI
    private var language = Mode.NEPALI
    private var emojis = false
    private var privateField = false
    private var style = KeyboardStyle.load(context)
    private val palette get() = style.colors(context.nightMode)
    private val ink get() = palette.ink.opaque
    private val accent get() = style.accent(palette)
    private val np = AppPreferences(context).isNepaliLanguage
    private var galleryOpen = false
    var onStyleChanged: ((KeyboardStyle) -> Unit)? = null

    fun applyStyle(newStyle: KeyboardStyle) {
        style = newStyle
        galleryOpen = false
        render()
    }

    private val preview = TextView(context)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    init {
        orientation = VERTICAL
        isMotionEventSplittingEnabled = true
        layoutDirection = LAYOUT_DIRECTION_LTR
        setPadding(dp(3), dp(3), dp(3), dp(5))
        render()
    }

    fun start(type: Int) {
        style = KeyboardStyle.load(context)
        galleryOpen = false
        clearWord()
        emojis = false
        shifted = false
        val variation = type and InputType.TYPE_MASK_VARIATION
        val kind = type and InputType.TYPE_MASK_CLASS
        privateField = kind == InputType.TYPE_CLASS_TEXT && variation in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        ) || (kind == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        mode = when {
            kind == InputType.TYPE_CLASS_NUMBER || kind == InputType.TYPE_CLASS_PHONE ||
                kind == InputType.TYPE_CLASS_DATETIME -> Mode.SYMBOLS
            privateField || variation in listOf(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_URI) -> Mode.ENGLISH
            else -> preferred
        }
        language = if (mode == Mode.SYMBOLS) Mode.ENGLISH else mode
        render()
    }

    fun clearWord() {
        if (roman.isEmpty() && preview.text == "Roman → नेपाली") return
        roman = ""
        preview.text = "Roman → नेपाली"
    }

    fun finishWord() {
        if (roman.isNotEmpty()) connection()?.finishComposingText()
        clearWord()
    }

    private fun compose(value: String) {
        roman = value
        val converted = RomanNepali.convert(value)
        connection()?.setComposingText(converted, 1)
        if (value.isEmpty()) {
            connection()?.finishComposingText()
            clearWord()
        } else preview.text = "$value  →  $converted"
    }

    private fun type(value: String) {
        if (mode == Mode.ROMAN && value.length == 1 && value[0] in 'a'..'z') {
            if (roman.length >= 40) finishWord()
            compose(roman + value)
        } else {
            finishWord()
            connection()?.commitText(value, 1)
            if (shifted && mode == Mode.ENGLISH) setEnglishShift(false)
        }
    }

    private fun setEnglishShift(enabled: Boolean) {
        shifted = enabled
        latinKeys.forEach { (button, lower) ->
            val letter = if (enabled) lower.uppercase() else lower
            button.text = letter
            button.contentDescription = letter
        }
        shiftButton?.apply {
            isSelected = enabled
            setColorFilter(if (enabled) accent else ink)
        }
    }

    // Resolve an overlapping space before the next finger's letter, while retaining swipes.
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            pendingSpace?.performClick()
            pendingSpace = null
        }
        return super.dispatchTouchEvent(event)
    }

    private fun delete() {
        if (roman.isNotEmpty()) {
            compose(roman.dropLast(1))
        } else {
            connection()?.apply {
                sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
                sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            }
        }
    }

    private val rowDp get() = style.rowHeight(resources.configuration.screenHeightDp)

    private fun switchMode(next: Mode) {
        finishWord()
        emojis = false
        shifted = false
        galleryOpen = false
        mode = next
        if (next != Mode.SYMBOLS) {
            language = next
            if (!privateField) preferred = next
        }
        render()
    }

    private fun row(toolbar: Boolean = false, digits: Boolean = false): LinearLayout {
        val line = LinearLayout(context).apply {
            orientation = HORIZONTAL
            isBaselineAligned = false
        }
        val height = if (toolbar || digits) minOf(40, rowDp) else rowDp
        addView(line, LayoutParams(LayoutParams.MATCH_PARENT, dp(height)))
        return line
    }

    private fun LinearLayout.key(
        label: String, weight: Float = 1f, active: Boolean = false,
        description: String = label, icon: Int = 0, toolbar: Boolean = false,
        special: Boolean = false, space: Boolean = false, immediate: Boolean = false, click: () -> Unit
    ) {
        val surface = palette.key.opaque
        val fill = when {
            active -> accent
            toolbar -> android.graphics.Color.TRANSPARENT
            special -> ColorUtils.blendARGB(surface, palette.end.opaque, .9f)
            else -> surface
        }
        val textInk = if (active) {
            if (android.graphics.Color.luminance(accent) > .179f) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        } else ink
        val radius = dp(if (toolbar) 22 else style.radius).toFloat()
        fun shape(color: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
        val gap = dp(style.gap)
        val depth = if (style.borders && !toolbar) dp(1) else 0
        val cap = shape(fill)
        if (depth > 0) cap.setStroke(1, ColorUtils.setAlphaComponent(ink, 30))
        val normal = if (depth > 0) LayerDrawable(arrayOf(
            shape(ColorUtils.blendARGB(fill, 0xff000000.toInt(), .22f)),
            InsetDrawable(cap, 0, 0, 0, depth)
        )) else cap
        val states = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(ColorUtils.blendARGB(
                if (toolbar && !active) surface else fill, textInk, .16f)))
            addState(intArrayOf(), normal)
        }
        val button: android.view.View = if (icon != 0) {
            ImageButton(context, null, 0).apply {
                setImageResource(icon)
                setColorFilter(textInk)
            }
        } else {
            android.widget.Button(context, null, 0).apply {
                text = label
                isAllCaps = false
                gravity = Gravity.CENTER
                minWidth = 0
                minHeight = 0
                setSingleLine()
                includeFontPadding = false
                val font = when {
                    toolbar -> 13
                    space -> 12
                    label.length > 2 -> 14
                    else -> style.size.coerceAtMost(rowDp / 2 + 1)
                }
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, font.toFloat())
                setTextColor(textInk)
                typeface = Typeface.create("sans-serif-medium",
                    if (style.bold || active) Typeface.BOLD else Typeface.NORMAL)
            }
        }
        button.apply {
            background = InsetDrawable(states, gap, gap, gap, gap)
            setPadding(0, 0, 0, depth)
            minimumWidth = 0
            minimumHeight = 0
            contentDescription = description
            isSoundEffectsEnabled = style.sound
            isSelected = active
            setOnClickListener {
                if (style.haptic) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                click()
            }
        }
        if (icon == R.drawable.ic_key_shift) shiftButton = button as ImageButton
        if (immediate) {
            if (mode == Mode.ENGLISH && label.length == 1 && label[0].isLetter()) {
                latinKeys[button as TextView] = label.lowercase()
            }
            // Preserve press order when two thumbs overlap, without posting an extra click on UP.
            button.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        v.performClick()
                    }
                    MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> v.isPressed = false
                }
                true
            }
        }
        if (space) {
            var startX = 0f
            button.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pendingSpace = v
                        startX = event.x
                        v.isPressed = true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        pendingSpace = null
                        v.isPressed = false
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        if (pendingSpace !== v) return@setOnTouchListener true
                        pendingSpace = null
                        val dx = event.x - startX
                        if (kotlin.math.abs(dx) < dp(34)) {
                            v.performClick()
                        } else {
                            val choices = if (privateField) listOf(Mode.NEPALI, Mode.ENGLISH)
                                else listOf(Mode.NEPALI, Mode.ROMAN, Mode.ENGLISH)
                            val step = if (dx < 0) 1 else -1
                            switchMode(choices[(choices.indexOf(language) + choices.size + step) % choices.size])
                        }
                    }
                }
                true
            }
        }
        if (icon == R.drawable.ic_key_delete) {
            button.setOnLongClickListener { v ->
                val repeat = object : Runnable {
                    override fun run() {
                        if (!v.isPressed || !v.isShown || !v.isAttachedToWindow) return
                        delete()
                        v.postDelayed(this, 75L)
                    }
                }
                repeat.run()
                true
            }
        }
        // Only the drawable is inset. The full cell remains touchable.
        addView(button, LayoutParams(0, LayoutParams.MATCH_PARENT, weight))
    }

    private fun render() {
        pendingSpace = null
        latinKeys.clear()
        shiftButton = null
        removeAllViews()
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.start.opaque, palette.end.opaque)).apply {
            cornerRadii = FloatArray(8) { if (it < 4) dp(18).toFloat() else 0f }
        }
        row(toolbar = true).apply {
            key("", icon = R.drawable.ic_key_palette, active = galleryOpen, toolbar = true,
                description = if (np) "थिम" else "Themes") {
                galleryOpen = !galleryOpen
                render()
            }
            for (option in listOf(Mode.NEPALI, Mode.ROMAN, Mode.ENGLISH)) {
                if (privateField && option == Mode.ROMAN) continue
                key(option.label, 1.45f, option == mode && !emojis, toolbar = true) {
                    switchMode(option)
                }
            }
            key("", icon = R.drawable.ic_key_emoji, toolbar = true, active = emojis,
                description = if (np) "इमोजी" else "Emoji") {
                finishWord()
                galleryOpen = false
                emojis = !emojis
                render()
            }
        }
        if (galleryOpen) {
            val gallery = ThemeGallery(context, np) { choice ->
                val next = style.copy(palette = choice, hue = -1)
                next.save(context)
                applyStyle(next)
                onStyleChanged?.invoke(next)
            }
            addView(gallery)
            gallery.select(style.palette)
        }
        if (emojis) {
            addView(EmojiPanel(context, style, np, privateField, dp(rowDp), ::type))
            row().apply {
                key(language.label, 2f, special = true) { switchMode(language) }
                key("Space", 4f) { type(" ") }
                deleteKey()
            }
            return
        }
        if (mode == Mode.ROMAN) {
            preview.apply {
                setTextColor(ink)
                gravity = Gravity.CENTER
                setSingleLine()
                textSize = 14f
                if (roman.isEmpty()) clearWord()
            }
            addView(preview, LayoutParams(LayoutParams.MATCH_PARENT, dp(28)))
        }
        val rows = when (mode) {
            Mode.NEPALI -> if (shifted) listOf(
                "अ आ इ ई उ ऊ ऋ ए ऐ ओ औ", "अं अः अँ ॐ ँ ं ः ़ ्", "क्ष त्र ज्ञ श्र क्र प्र ग्र द्य द्व",
                "र् रु रू ऱ ृ ै ौ ङ ञ", "१ २ ३ ४ ५ ६ ७ ८ ९ ०"
            ) else listOf(
                "ा ि ी ु ू े ै ो ौ ्", "क ख ग घ ङ च छ ज झ ञ", "ट ठ ड ढ ण त थ द ध न",
                "प फ ब भ म य र ल व", "श ष स ह क्ष त्र ज्ञ ं ँ"
            )
            Mode.SYMBOLS -> if (shifted) listOf(
                "१ २ ३ ४ ५ ६ ७ ८ ९ ०", "₹ रु ॐ % + − × ÷ =", "[ ] { } < > ^ ~ |", "… ‘ ’ “ ” : ; ? !"
            ) else listOf(
                "1 2 3 4 5 6 7 8 9 0", "@ # $ % & - + ( ) /", "* \" ' : ; ! ? _ =", "[ ] { } < > \\ | ~"
            )
            else -> listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").map {
                (if (shifted) it.uppercase() else it).toList().joinToString(" ")
            }
        }
        if (style.numbers && mode != Mode.SYMBOLS && !(shifted && mode == Mode.NEPALI)) {
            val digits = if (mode == Mode.NEPALI) "१२३४५६७८९०" else "1234567890"
            row(digits = true).apply { digits.forEach { digit -> key(digit.toString(), immediate = true) { type(digit.toString()) } } }
        }
        for ((index, line) in rows.withIndex()) {
            row().apply {
                val latin = mode == Mode.ENGLISH || mode == Mode.ROMAN
                if (latin && index == 1) spacer()
                if (index == rows.lastIndex) {
                    when (mode) {
                        Mode.ENGLISH -> key("", 1.5f, description = "Shift", icon = R.drawable.ic_key_shift,
                            special = true, immediate = true) {
                            setEnglishShift(!shifted)
                        }
                        Mode.ROMAN -> key("ABC", 1.5f, special = true) { switchMode(Mode.ENGLISH) }
                        Mode.NEPALI, Mode.SYMBOLS -> {
                            val toggle = if (mode == Mode.NEPALI) {
                                if (shifted) "क ख" else "अ आ"
                            } else if (shifted) "123" else "१२३"
                            key(toggle, 1.45f, shifted, special = true) { shifted = !shifted; render() }
                        }
                    }
                }
                for (value in line.split(" ")) {
                    val label = if (value.length == 1 && value[0] in 'ँ'..'ः' ||
                        value.length == 1 && value[0] in '़'..'्') "◌$value" else value
                    key(label, immediate = true) {
                        type(if (mode == Mode.ENGLISH && !shifted) value.lowercase()
                            else if (mode == Mode.ENGLISH) value.uppercase() else value)
                    }
                }
                if (latin && index == 1) spacer()
                if (index == rows.lastIndex) deleteKey()
            }
        }
        if (mode == Mode.ENGLISH && shifted) setEnglishShift(true)
        row().apply {
            val symbols = mode == Mode.SYMBOLS
            key(if (symbols) language.label else "!#1", 1.5f, special = true) {
                switchMode(if (symbols) language else Mode.SYMBOLS)
            }
            key(",", immediate = true) { type(",") }
            key("", icon = R.drawable.ic_key_globe, special = true,
                description = if (np) "किबोर्ड बदल्नुहोस्" else "Switch keyboard") {
                finishWord()
                context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            }
            val name = if (language == Mode.ENGLISH) "English" else language.label
            key("‹   $name   ›", 4f, space = true, description = "Space • $name") { type(" ") }
            val stop = if (mode == Mode.NEPALI || mode == Mode.ROMAN) "।" else "."
            key(stop, immediate = true) { type(stop) }
            key("", 1.5f, true, "Enter", icon = R.drawable.ic_key_enter) { finishWord(); enter() }
        }
    }

    private fun LinearLayout.spacer() {
        addView(View(context), LayoutParams(0, 1, .5f))
    }

    private fun LinearLayout.deleteKey() {
        key("", 1.5f, description = "Delete", icon = R.drawable.ic_key_delete, special = true) { delete() }
    }
}

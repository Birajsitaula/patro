package np.com.patro.offline.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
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
    private var roman = ""
    private var preferred = Mode.NEPALI
    private var privateField = false
    private val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    private val keyColor = Color.parseColor(if (dark) "#304357" else "#FFFFFF")
    private val ink = Color.parseColor(if (dark) "#F5F9FF" else "#122D43")
    private val accent = Color.parseColor("#07675F")
    private val preview = TextView(context)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    init {
        orientation = VERTICAL
        layoutDirection = LAYOUT_DIRECTION_LTR
        setPadding(dp(3), dp(3), dp(3), dp(5))
        setBackgroundColor(Color.parseColor(if (dark) "#122232" else "#DBE6ED"))
        render()
    }

    fun start(type: Int) {
        clearWord()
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
        render()
    }

    fun clearWord() {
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
            if (shifted && mode == Mode.ENGLISH) {
                shifted = false
                render()
            }
        }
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

    private fun row(): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            isBaselineAligned = false
        }
        val available = resources.configuration.screenHeightDp
        val height = when {
            available < 420 -> 29
            available < 570 -> 36
            else -> 46
        }
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, dp(height)))
        return row
    }

    private fun LinearLayout.key(
        label: String, weight: Float = 1f, active: Boolean = false,
        description: String = label, click: () -> Unit
    ) {
        fun shape(color: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(8).toFloat()
        }
        val key = android.widget.Button(context, null, 0).apply {
            text = label
            isAllCaps = false
            contentDescription = description
            gravity = Gravity.CENTER
            minWidth = 0
            minHeight = 0
            setPadding(0, 0, 0, 0)
            setSingleLine()
            includeFontPadding = false
            textSize = (if (label.length > 2) 14f else 19f) /
                resources.configuration.fontScale.coerceAtLeast(1f)
            setTextColor(if (active) Color.WHITE else ink)
            if (active) setTypeface(typeface, Typeface.BOLD)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), shape(if (active) 0xff13504b.toInt() else 0xff75b9ae.toInt()))
                addState(intArrayOf(), shape(if (active) accent else keyColor))
            }
            setOnClickListener { click() }
        }
        addView(key, LayoutParams(0, LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        })
    }

    private fun render() {
        removeAllViews()
        row().apply {
            for (option in Mode.values()) {
                if (privateField && option == Mode.ROMAN) continue
                key(option.label, 1.5f, option == mode) {
                    finishWord()
                    shifted = false
                    mode = option
                    if (!privateField && mode != Mode.SYMBOLS) preferred = mode
                    render()
                }
            }
            key("⌨", description = "किबोर्ड बदल्नुहोस्") {
                finishWord()
                context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            }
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
        for (line in rows) {
            row().apply {
                for (value in line.split(" ")) {
                    val label = if (value.length == 1 && value[0] in 'ँ'..'ः' ||
                        value.length == 1 && value[0] in '़'..'्') "◌$value" else value
                    key(label) { type(value) }
                }
            }
        }
        row().apply {
            if (mode != Mode.ROMAN) {
                val toggle = when (mode) {
                    Mode.NEPALI -> if (shifted) "क ख" else "अ आ"
                    Mode.SYMBOLS -> if (shifted) "123" else "१२३"
                    else -> "⇧"
                }
                key(toggle, 1.35f, shifted) { shifted = !shifted; render() }
            }
            key(",") { type(",") }
            key("Space", 2.7f) { type(" ") }
            val stop = if (mode == Mode.NEPALI || mode == Mode.ROMAN) "।" else "."
            key(stop) { type(stop) }
            key("⌫", 1.25f, description = "Delete") { delete() }
            key("↵", 1.25f, true, "Enter") { finishWord(); enter() }
        }
    }
}

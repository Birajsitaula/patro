package np.com.patro.offline.keyboard

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import np.com.patro.offline.R

internal class KeyboardControls(
    private val panel: LinearLayout,
    private val keyboard: KeyboardView,
    private val np: Boolean
) {
    private val context = panel.context
    private var style = KeyboardStyle.load(context)
    private val gallery = ThemeGallery(context, np) { choose(it) }
    private var syncing = false
    private val refresh = mutableListOf<() -> Unit>()

    private fun label(n: String, e: String) = if (np) n else e
    private fun dp(value: Int) = context.px(value)

    init {
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(context).apply {
            text = label("किबोर्ड थिम", "Keyboard themes")
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(MaterialButton(context, null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label("रिसेट", "Reset")
            setOnClickListener { update(KeyboardStyle(), sync = true) }
        })
        panel.addView(header)
        panel.addView(gallery, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        val sizes = card()
        sizes.slider(label("मुख्य रङ", "Accent colour"), -1..359, { hue }) { copy(hue = it) }
        sizes.slider(label("बटनको उचाइ", "Key height"), 38..56, { height }) { copy(height = it) }
        sizes.slider(label("अक्षरको आकार", "Text size"), 15..24, { size }) { copy(size = it) }
        sizes.slider(label("कुनाको गोलाइ", "Corner radius"), 0..26, { radius }) { copy(radius = it) }
        sizes.slider(label("बटनको दूरी", "Key spacing"), 1..4, { gap }) { copy(gap = it) }
        val options = card()
        options.toggle(label("बाक्लो अक्षर", "Bold letters"), { bold }) { copy(bold = it) }
        options.toggle(label("बटनको किनारा र छाया", "Key outlines and shadows"), { borders }) { copy(borders = it) }
        options.toggle(label("अंकको पङ्क्ति", "Number row"), { numbers }) { copy(numbers = it) }
        options.toggle(label("कम्पन", "Haptic feedback"), { haptic }) { copy(haptic = it) }
        options.toggle(label("बटनको आवाज", "Key sounds"), { sound }) { copy(sound = it) }
        keyboard.onStyleChanged = { style = it; syncControls() }
        syncControls()
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        val backgroundId = android.util.TypedValue()
        context.theme.resolveAttribute(R.attr.patroCardDrawable, backgroundId, true)
        setBackgroundResource(backgroundId.resourceId)
        panel.addView(this, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
    }

    private fun choose(palette: Palette?) {
        update(style.copy(palette = palette, hue = -1), sync = true)
    }

    private fun update(next: KeyboardStyle, sync: Boolean = false) {
        if (syncing) return
        style = next
        style.save(context)
        keyboard.applyStyle(style)
        if (sync) syncControls()
    }

    private fun syncControls() {
        syncing = true
        gallery.select(style.palette)
        refresh.forEach { it() }
        syncing = false
    }

    private fun LinearLayout.toggle(
        title: String, read: KeyboardStyle.() -> Boolean, write: KeyboardStyle.(Boolean) -> KeyboardStyle
    ) {
        val button = MaterialSwitch(context).apply {
            text = title
            textSize = 15f
            minHeight = dp(48)
            setOnCheckedChangeListener { _, checked -> update(style.write(checked)) }
        }
        addView(button, MATCH_PARENT, WRAP_CONTENT)
        refresh += { button.isChecked = style.read() }
    }

    private fun LinearLayout.slider(
        title: String, range: IntRange, read: KeyboardStyle.() -> Int, write: KeyboardStyle.(Int) -> KeyboardStyle
    ) {
        val hue = range.first < 0
        val line = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        line.addView(TextView(context).apply { text = title; textSize = 15f },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        val value = TextView(context).apply { textSize = 14f }
        line.addView(value)
        addView(line, MATCH_PARENT, WRAP_CONTENT)
        val bar = SeekBar(context).apply {
            contentDescription = title
            max = range.last - range.first
            if (hue) {
                progressTintList = null
                progressDrawable = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    IntArray(13) { Color.HSVToColor(floatArrayOf(it * 30f, .65f, .9f)) }
                ).apply { cornerRadius = dp(6).toFloat() }
            }
        }
        fun show(n: Int) {
            value.text = when {
                n < 0 -> label("थिम अनुसार", "Theme default")
                hue -> "$n°"
                else -> n.toString()
            }
            if (hue) bar.thumbTintList = ColorStateList.valueOf(style.accent(style.colors(context.nightMode)))
        }
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seek: SeekBar, progress: Int, user: Boolean) {
                if (!user) return
                val n = progress + range.first
                update(style.write(n))
                show(n)
            }
            override fun onStartTrackingTouch(seek: SeekBar) {}
            override fun onStopTrackingTouch(seek: SeekBar) {}
        })
        addView(bar, MATCH_PARENT, dp(42))
        refresh += {
            val current = style.read()
            bar.progress = current - range.first
            show(current)
        }
    }
}

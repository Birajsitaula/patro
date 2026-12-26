package np.com.patro.offline.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import kotlin.math.roundToInt

internal fun Context.px(value: Int) = (resources.displayMetrics.density * value).roundToInt()

/** Draw the same key, background and accent colours as the live keyboard. */
private class ThemeTile(
    context: Context, val themeChoice: Palette?, np: Boolean
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val title = themeChoice?.label(np) ?: if (np) "स्वचालित" else "Auto"
    private val palette = themeChoice ?: KeyboardStyle().colors(context.nightMode)
    private val gradient = LinearGradient(0f, 0f, context.px(102).toFloat(), context.px(80).toFloat(),
        palette.start.opaque, palette.end.opaque, Shader.TileMode.CLAMP)

    init {
        contentDescription = title
        isFocusable = true
    }

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        canvas.scale(d, d)
        paint.style = Paint.Style.FILL
        paint.shader = gradient
        canvas.drawRoundRect(2f, 2f, 100f, 78f, 14f, 14f, paint)
        paint.shader = null
        if (isSelected || isFocused) {
            paint.style = Paint.Style.STROKE
            paint.color = palette.accent.opaque
            paint.strokeWidth = 2.5f
            canvas.drawRoundRect(3.5f, 3.5f, 98.5f, 76.5f, 13f, 13f, paint)
            paint.style = Paint.Style.FILL
        }
        for (row in 0..2) {
            val count = if (row == 1) 6 else 7
            for (col in 0 until count) {
                if (row == 2 && col in 2..4) continue
                val x = 11f + col * 11.7f + if (row == 1) 5.8f else 0f
                val y = 12f + row * 12f
                paint.color = if (row == 2 && col == 6) palette.accent.opaque else palette.key.opaque
                val w = if (row == 2 && col == 1) 44.5f else 9.4f
                canvas.drawRoundRect(x, y, x + w, y + 9f, 2.3f, 2.3f, paint)
            }
        }
        paint.color = palette.ink.opaque
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 12f
        canvas.drawText(if (isSelected) "✓ $title" else title, 51f, 65f, paint)
    }
}

internal class ThemeGallery(context: Context, np: Boolean, choose: (Palette?) -> Unit) :
    HorizontalScrollView(context) {
    private val strip = LinearLayout(context)
    private val tiles = (listOf(null) + Palette.values()).map { choice ->
        ThemeTile(context, choice, np).also { tile ->
            tile.setOnClickListener { choose(choice) }
            strip.addView(tile, LinearLayout.LayoutParams(context.px(102), context.px(80)).apply {
                marginEnd = context.px(5)
            })
        }
    }

    init {
        isHorizontalScrollBarEnabled = false
        addView(strip)
    }

    fun select(choice: Palette?) {
        for (tile in tiles) {
            tile.isSelected = choice == tile.themeChoice
            tile.invalidate()
            if (tile.isSelected) post { smoothScrollTo(tile.left - (width - tile.width) / 2, 0) }
        }
    }
}

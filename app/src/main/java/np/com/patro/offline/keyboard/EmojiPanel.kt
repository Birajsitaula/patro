package np.com.patro.offline.keyboard

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PEOPLE = 1

private data class Emoji(val glyph: String, val name: String)

private object EmojiCatalog {
    val groups = listOf(
        "😃" to "Smileys", "👋" to "People", "🏻" to "Components", "🐾" to "Animals",
        "🍎" to "Food", "🚗" to "Places", "⚽" to "Activities", "💡" to "Objects",
        "💟" to "Symbols", "🚩" to "Flags"
    )
    val local = listOf(
        "🇳🇵", "🙏", "🏔️", "🪔", "🛕", "☸️", "🕉️", "📿", "🌺", "🥟", "🍚", "☕", "🌾", "🪁", "🎊", "🪷",
        "🙏🇳🇵", "❤️🇳🇵", "🏔️🇳🇵", "🪔🌼", "🌾🍚", "🥟🌶️", "🎂🎉", "💐🙏",
        "नमस्ते 🙏", "धन्यवाद 💐", "शुभ प्रभात 🌅", "शुभ रात्रि 🌙",
        "शुभकामना 🎉", "माया छ ❤️", "जय नेपाल 🇳🇵", "बधाई छ 🎊"
    ).map { Emoji(it, it) }

    private val loaded = mutableMapOf<Int, List<Emoji>>()
    private var people: Map<Int, List<Emoji>>? = null

    @Synchronized fun read(context: Context, group: Int, tone: Int): List<Emoji> {
        val rows = readGroup(context, group)
        if (group != PEOPLE) return rows
        // Multi-person sequences belong to the first person's tone.
        val buckets = people ?: rows.groupBy { emoji ->
            val firstTone = emoji.glyph.codePoints()
                .filter { it in 0x1f3fb..0x1f3ff }.findFirst().orElse(0x1f3fa)
            firstTone - 0x1f3fa
        }.also { people = it }
        return buckets[tone].orEmpty()
    }

    private fun readGroup(context: Context, group: Int): List<Emoji> = loaded.getOrPut(group) {
        context.assets.open("emoji/$group.tsv").bufferedReader().useLines { lines ->
            lines.map { Emoji(it.substringBefore('\t'), it.substringAfter('\t')) }.toList()
        }
    }
}

internal class EmojiPanel(
    context: Context,
    style: KeyboardStyle,
    private val np: Boolean,
    private val privateField: Boolean,
    private val rowHeight: Int,
    private val send: (String) -> Unit
) : LinearLayout(context) {
    private val ink = style.colors(context.nightMode).ink.opaque
    private val selected = ColorUtils.setAlphaComponent(style.accent(style.colors(context.nightMode)), 55)
    private val prefs = context.getSharedPreferences("keyboard_favorites", Context.MODE_PRIVATE)
    private val grid = GridView(context)
    private val frame = android.widget.FrameLayout(context)
    private val tabs = LinearLayout(context)
    private val tones = LinearLayout(context)
    private var tone = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var current = 0
    private var entries = emptyList<Emoji>()
    private val cells = object : BaseAdapter() {
        override fun getCount() = entries.size
        override fun getItem(position: Int) = entries[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val cell = convertView as? TextView ?: TextView(context).apply {
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT
                setTextColor(ink)
                includeFontPadding = false
                setSingleLine()
                layoutParams = android.widget.AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, rowHeight)
            }
            val emoji = getItem(position)
            cell.text = emoji.glyph
            cell.contentDescription = emoji.name
            val size = when {
                emoji.glyph.contains(' ') -> 14f
                current == LOCAL || current == FAVORITES -> 19f
                else -> 24f
            }
            cell.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size)
            return cell
        }
    }

    init {
        orientation = VERTICAL
        if (!privateField) tab(FAVORITES, "★", if (np) "मनपर्ने" else "Favorites")
        tab(LOCAL, "🇳🇵", "नेपाल")
        EmojiCatalog.groups.forEachIndexed { i, pair -> tab(i, pair.first, pair.second) }
        addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabs)
        }, LayoutParams.MATCH_PARENT, rowHeight)
        listOf("👋", "👋🏻", "👋🏼", "👋🏽", "👋🏾", "👋🏿").forEachIndexed { index, icon ->
            tones.addView(TextView(context).apply {
                text = icon
                gravity = Gravity.CENTER
                textSize = 19f
                setOnClickListener {
                    tone = index
                    showGroup(PEOPLE)
                }
            }, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        addView(tones, LayoutParams.MATCH_PARENT, rowHeight)
        grid.apply {
            adapter = cells
            isSoundEffectsEnabled = style.sound
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            isVerticalScrollBarEnabled = true
            setOnItemClickListener { _, _, position, _ ->
                if (style.haptic) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                send(entries[position].glyph)
            }
            if (!privateField) setOnItemLongClickListener { _, _, position, _ ->
                val favorites = favorites().toMutableSet()
                val glyph = entries[position].glyph
                val added = favorites.add(glyph)
                if (!added) favorites.remove(glyph)
                prefs.edit().putStringSet("pinned", favorites).apply()
                if (current == FAVORITES) showGroup(FAVORITES)
                val label = if (added) {
                    if (np) "मनपर्नेमा थपियो" else "Added to favorites"
                } else if (np) "मनपर्नेबाट हटाइयो" else "Removed from favorites"
                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                true
            }
        }
        frame.addView(grid)
        val empty = TextView(context).apply {
            gravity = Gravity.CENTER
            setTextColor(ink)
            text = if (np) "मनपर्नेमा राख्न इमोजी थिचिराख्नुहोस्" else "Hold an emoji to add it to favorites"
        }
        frame.addView(empty)
        grid.emptyView = empty
        addView(frame, LayoutParams.MATCH_PARENT, rowHeight * 4)
        showGroup(0)
    }

    private fun favorites() = prefs.getStringSet("pinned", emptySet()).orEmpty()

    private fun tab(index: Int, icon: String, name: String) {
        val item = TextView(context).apply {
            text = icon
            tag = index
            contentDescription = name
            setTextColor(ink)
            textSize = 20f
            gravity = Gravity.CENTER
            isFocusable = true
            setOnClickListener { showGroup(index) }
        }
        tabs.addView(item, context.px(44), LayoutParams.MATCH_PARENT)
    }

    private fun showGroup(index: Int) {
        current = index
        tones.visibility = if (index == PEOPLE) View.VISIBLE else View.GONE
        for (i in 0 until tones.childCount) {
            val item = tones.getChildAt(i)
            item.isSelected = i == tone
            item.setBackgroundColor(if (item.isSelected) selected else 0)
        }
        for (i in 0 until tabs.childCount) {
            val item = tabs.getChildAt(i)
            item.isSelected = item.tag == index
            item.background = if (item.isSelected) GradientDrawable().apply {
                setColor(selected)
                cornerRadius = context.px(14).toFloat()
            } else null
        }
        grid.visibility = View.INVISIBLE
        frame.layoutParams = frame.layoutParams.apply {
            height = rowHeight * (if (index == PEOPLE) 3 else 4)
        }
        val filter = tone
        scope.launch {
            val rows = when (index) {
                FAVORITES -> favorites().map { Emoji(it, it) }
                LOCAL -> EmojiCatalog.local
                else -> withContext(Dispatchers.IO) {
                    EmojiCatalog.read(context.applicationContext, index, filter)
                }
            }
            if (current != index || filter != tone) return@launch
            entries = rows
            grid.columnWidth = context.px(if (index < 0) 125 else 42)
            grid.numColumns = GridView.AUTO_FIT
            grid.visibility = View.VISIBLE
            cells.notifyDataSetChanged()
            grid.setSelection(0)
        }
    }

    override fun onDetachedFromWindow() {
        scope.cancel()
        super.onDetachedFromWindow()
    }

    companion object {
        private const val FAVORITES = -2
        private const val LOCAL = -1
    }
}

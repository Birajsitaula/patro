package np.com.patro.offline.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.NestedScrollView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import kotlin.math.roundToInt

private data class WidgetOption(
    val title: String,
    val provider: Class<*>,
    val height: Int,
    val preview: () -> RemoteViews
)

private fun View.makePreviewOnly() {
    isClickable = false
    isFocusable = false
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).makePreviewOnly()
}

internal fun showWidgetGallery(context: Context, np: Boolean) {
    val manager = AppWidgetManager.getInstance(context)
    val canPin = Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported
    val help = if (np) "होमस्क्रिनमा खाली ठाउँ थिचिराख्नुहोस् र Widgets मा MitiSutra छान्नुहोस्।"
        else "Touch and hold an empty spot on the home screen, then choose Widgets and MitiSutra."
    val dialog = BottomSheetDialog(context)
    fun dp(n: Int) = (n * context.resources.displayMetrics.density).roundToInt()
    val list = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(20), dp(16), dp(24))
    }
    val scroll = NestedScrollView(context).apply { addView(list) }
    list.addView(TextView(context).apply {
        text = if (np) "होमस्क्रिन विजेट" else "Home screen widgets"
        textSize = 22f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
    })
    list.addView(TextView(context).apply {
        text = help
        textSize = 14f
    })
    val options = listOf(
        WidgetOption(if (np) "महिनाको पात्रो" else "Month", MonthWidgetProvider::class.java, 305) {
            MonthWidgetProvider().render(context, -1)
        },
        WidgetOption(if (np) "मिति र तिथि" else "Date & tithi", MiniWidgetProvider::class.java, 140) {
            MiniWidgetProvider().render(context, -1)
        },
        WidgetOption(if (np) "विस्तृत पञ्चाङ्ग" else "Daily Panchang", DailyWidgetProvider::class.java, 235) {
            DailyWidgetProvider().render(context, -1)
        },
        WidgetOption(if (np) "आगामी चाडपर्व" else "Upcoming festivals", AgendaWidgetProvider::class.java, 145) {
            AgendaWidgetProvider().render(context, -1)
        },
        WidgetOption(if (np) "आजको सारांश" else "Today at a glance", PatroWidgetProvider::class.java, 140) {
            PatroWidgetProvider.card(context, -1)
        }
    )
    for (option in options) {
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(context).apply {
            text = option.title
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val component = ComponentName(context, option.provider)
        if (canPin && Build.VERSION.SDK_INT >= 26) {
            header.addView(MaterialButton(context).apply {
                text = if (np) "+ थप्नुहोस्" else "+ Add"
                contentDescription = "$text • ${option.title}"
                setOnClickListener {
                    val requested = runCatching { manager.requestPinAppWidget(component, null, null) }.getOrDefault(false)
                    if (!requested) Toast.makeText(context, help, Toast.LENGTH_LONG).show()
                }
            })
        }
        list.addView(header, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(16)
            bottomMargin = dp(6)
        })
        val preview = option.preview().apply(context, list)
        preview.makePreviewOnly()
        val width = if (option.provider == MiniWidgetProvider::class.java) dp(165) else -1
        list.addView(preview, LinearLayout.LayoutParams(width, dp(option.height)))
    }
    dialog.setContentView(scroll)
    dialog.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
    dialog.show()
}

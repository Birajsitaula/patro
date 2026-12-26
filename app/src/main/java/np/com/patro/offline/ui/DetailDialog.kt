package np.com.patro.offline.ui

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.OfficialHolidayEntry

internal fun Context.showDetails(
    nepali: Boolean,
    title: (Boolean) -> String,
    body: (Boolean) -> String,
    actionLabel: (Boolean) -> String,
    action: () -> Unit
) {
    var np = nepali
    val dialog = MaterialAlertDialogBuilder(this)
        .setTitle(title(np))
        .setMessage(body(np))
        .setPositiveButton(actionLabel(np)) { _, _ -> action() }
        .setNegativeButton(if (np) "बन्द" else "Close", null)
        .setNeutralButton(if (np) "English" else "नेपाली", null)
        .show()
    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
        np = !np
        dialog.setTitle(title(np))
        dialog.setMessage(body(np))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).text = actionLabel(np)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).text = if (np) "बन्द" else "Close"
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).text = if (np) "English" else "नेपाली"
    }
}

internal fun Context.showFestival(date: BsDate, entries: List<OfficialHolidayEntry>, nepali: Boolean, host: PatroHost?) {
    showDetails(nepali,
        title = { NepaliNumerals.formatBsDate(date, it) },
        body = { np ->
            entries.joinToString("\n\n") {
                if (np) "${it.titleNp}\n${it.descriptionNp}" else "${it.titleEn}\n${it.descriptionEn}"
            }
        },
        actionLabel = { if (it) "पात्रोमा" else "Calendar" }
    ) { host?.selectDate(date, switchToCalendar = true) }
}

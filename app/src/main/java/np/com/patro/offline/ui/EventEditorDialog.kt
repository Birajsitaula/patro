package np.com.patro.offline.ui

import android.app.TimePickerDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import np.com.patro.offline.R
import np.com.patro.offline.databinding.DialogPersonalEventBinding
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CalendarSystem
import np.com.patro.offline.model.EventCategory
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.model.RecurrenceType
import np.com.patro.offline.model.ReminderAdvance
import java.util.UUID

object EventEditorDialog {

    fun show(
        context: Context,
        isNepali: Boolean,
        initialBsDate: BsDate,
        existingEvent: PersonalEvent?,
        onSaved: (PersonalEvent) -> Unit
    ) {
        val b = DialogPersonalEventBinding.inflate(LayoutInflater.from(context))

        val categories = EventCategory.values()
        val catLabels = categories.map { cat ->
            when (cat) {
                EventCategory.BIRTHDAY -> if (isNepali) "जन्मदिन (Birthday)" else "Birthday"
                EventCategory.ANNIVERSARY -> if (isNepali) "वार्षिकोत्सव (Anniversary)" else "Anniversary"
                EventCategory.PUJA_VRATA -> if (isNepali) "पूजा / व्रत (Puja / Vrata)" else "Puja / Vrata"
                EventCategory.REMINDER -> if (isNepali) "रिमाइन्डर (Reminder)" else "Reminder"
            }
        }
        b.spEventCategory.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, catLabels)

        val recurrences = RecurrenceType.values()
        val recLabels = recurrences.map { rec ->
            when (rec) {
                RecurrenceType.NONE -> if (isNepali) "एक पटक मात्र (One-time)" else "One-time (No repeat)"
                RecurrenceType.YEARLY_BS -> if (isNepali) "प्रत्येक वर्ष (बि.सं. मितिमा)" else "Every Year (BS Date)"
                RecurrenceType.YEARLY_AD -> if (isNepali) "प्रत्येक वर्ष (ई.सं. मितिमा)" else "Every Year (AD Date)"
            }
        }
        b.spEventRecurrence.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, recLabels)

        val advances = ReminderAdvance.values()
        val advLabels = advances.map { adv ->
            when (adv) {
                ReminderAdvance.SAME_DAY -> if (isNepali) "सोही दिन मात्र" else "Same Day Only"
                ReminderAdvance.ONE_DAY_BEFORE -> if (isNepali) "१ दिन अगाडि मात्र" else "1 Day Before"
                ReminderAdvance.BOTH -> if (isNepali) "१ दिन अगाडि र सोही दिन" else "Both (1 Day Before & Same Day)"
            }
        }
        b.spEventAdvance.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, advLabels)

        var calSys = existingEvent?.calendarSystem ?: CalendarSystem.BS
        var alarmHour = existingEvent?.reminderHour ?: 7
        var alarmMin = existingEvent?.reminderMinute ?: 0

        if (existingEvent != null) {
            b.etEventTitle.setText(existingEvent.title)
            b.etEventNotes.setText(existingEvent.notes)
            b.spEventCategory.setSelection(categories.indexOf(existingEvent.category).coerceAtLeast(0))
            b.spEventRecurrence.setSelection(recurrences.indexOf(existingEvent.recurrence).coerceAtLeast(0))
            b.spEventAdvance.setSelection(advances.indexOf(existingEvent.advanceAlert).coerceAtLeast(0))
            b.swReminderEnabled.isChecked = existingEvent.reminderEnabled
            b.etEvYear.setText(existingEvent.year.toString())
            b.etEvMonth.setText(existingEvent.month.toString())
            b.etEvDay.setText(existingEvent.day.toString())
            if (calSys == CalendarSystem.AD) {
                b.toggleEventCalSys.check(R.id.btn_ev_ad)
            } else {
                b.toggleEventCalSys.check(R.id.btn_ev_bs)
            }
        } else {
            b.spEventCategory.setSelection(EventCategory.BIRTHDAY.ordinal)
            b.spEventRecurrence.setSelection(RecurrenceType.YEARLY_BS.ordinal)
            b.etEvYear.setText(initialBsDate.year.toString())
            b.etEvMonth.setText(initialBsDate.month.toString())
            b.etEvDay.setText(initialBsDate.day.toString())
        }

        b.btnPickTime.text = "%02d:%02d".format(alarmHour, alarmMin)
        b.btnPickTime.setOnClickListener {
            TimePickerDialog(context, { _, h, m ->
                alarmHour = h
                alarmMin = m
                b.btnPickTime.text = "%02d:%02d".format(h, m)
            }, alarmHour, alarmMin, true).show()
        }

        b.toggleEventCalSys.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val prevSys = calSys
            calSys = if (checkedId == R.id.btn_ev_ad) CalendarSystem.AD else CalendarSystem.BS
            if (prevSys != calSys) {
                val y = b.etEvYear.text.toString().toIntOrNull()
                val m = b.etEvMonth.text.toString().toIntOrNull()
                val d = b.etEvDay.text.toString().toIntOrNull()
                if (y != null && m != null && d != null) {
                    if (prevSys == CalendarSystem.BS && BsCalendarEngine.isBsDateValid(y, m, d)) {
                        val ad = BsCalendarEngine.bsToAd(BsDate(y, m, d))
                        b.etEvYear.setText(ad.year.toString())
                        b.etEvMonth.setText(ad.month.toString())
                        b.etEvDay.setText(ad.day.toString())
                    } else if (prevSys == CalendarSystem.AD && BsCalendarEngine.isAdDateValid(y, m, d)) {
                        val ad = np.com.patro.offline.model.AdDate(y, m, d)
                        if (ad >= BsCalendarEngine.MIN_AD_DATE && ad <= BsCalendarEngine.MAX_AD_DATE) {
                            val bs = BsCalendarEngine.adToBs(ad)
                            b.etEvYear.setText(bs.year.toString())
                            b.etEvMonth.setText(bs.month.toString())
                            b.etEvDay.setText(bs.day.toString())
                        }
                    }
                }
            }
        }

        val dialogTitle = if (existingEvent != null) {
            if (isNepali) "कार्यक्रम सम्पादन" else "Edit Personal Event"
        } else {
            if (isNepali) "नयाँ कार्यक्रम / रिमाइन्डर" else "New Personal Event"
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(dialogTitle)
            .setView(b.root)
            .setPositiveButton(if (isNepali) "सुरक्षित गर्नुहोस्" else "Save", null)
            .setNegativeButton(if (isNepali) "रद्द" else "Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = b.etEventTitle.text.toString().trim()
                val notes = b.etEventNotes.text.toString().trim()
                val y = b.etEvYear.text.toString().trim().toIntOrNull()
                val m = b.etEvMonth.text.toString().trim().toIntOrNull()
                val d = b.etEvDay.text.toString().trim().toIntOrNull()

                if (title.isEmpty()) {
                    Toast.makeText(context, if (isNepali) "शीर्षक लेख्नुहोस्" else "Enter event title", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (y == null || m == null || d == null) {
                    Toast.makeText(context, if (isNepali) "सही मिति राख्नुहोस्" else "Enter valid date", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val valid = if (calSys == CalendarSystem.BS) {
                    BsCalendarEngine.isBsDateValid(y, m, d)
                } else {
                    BsCalendarEngine.isAdDateValid(y, m, d) &&
                        np.com.patro.offline.model.AdDate(y, m, d) in BsCalendarEngine.MIN_AD_DATE..BsCalendarEngine.MAX_AD_DATE
                }
                if (!valid) {
                    Toast.makeText(context, if (isNepali) "मिति दायरा बाहिर छ" else "Date out of range", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val saved = PersonalEvent(
                    id = existingEvent?.id ?: UUID.randomUUID().toString(),
                    title = title,
                    notes = notes,
                    category = categories[b.spEventCategory.selectedItemPosition],
                    calendarSystem = calSys,
                    year = y,
                    month = m,
                    day = d,
                    recurrence = recurrences[b.spEventRecurrence.selectedItemPosition],
                    reminderEnabled = b.swReminderEnabled.isChecked,
                    reminderHour = alarmHour,
                    reminderMinute = alarmMin,
                    advanceAlert = advances[b.spEventAdvance.selectedItemPosition],
                    createdAtMillis = existingEvent?.createdAtMillis ?: System.currentTimeMillis()
                )
                onSaved(saved)
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}

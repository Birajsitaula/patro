package np.com.patro.offline.ui

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import np.com.patro.offline.R
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.data.OfficialCalendarRepository
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.databinding.FragmentEventsBinding
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.EventRecurrenceEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.EventCategory
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.model.RecurrenceType

class EventsFragment : Fragment() {

    private var _binding: FragmentEventsBinding? = null
    private val binding get() = _binding!!

    private lateinit var officialRepo: OfficialCalendarRepository
    private lateinit var eventRepo: PersonalEventRepository
    private lateinit var adapter: EventListAdapter
    private var showHolidaysTab = false
    private var lastState: PatroUiState? = null

    private val host: PatroHost?
        get() = activity as? PatroHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        officialRepo = OfficialCalendarRepository(ctx)
        eventRepo = PersonalEventRepository(ctx)

        adapter = EventListAdapter(
            onRowClick = { row ->
                if (row.personalEvent != null) {
                    host?.openAddEventDialog(row.targetBsDate, row.personalEvent)
                } else {
                    row.holiday?.let {
                        ctx.showFestival(row.targetBsDate, listOf(it), lastState?.isNepali ?: true, host)
                    }
                }
            },
            onDeleteClick = { event ->
                val isNp = lastState?.isNepali ?: true
                MaterialAlertDialogBuilder(ctx)
                    .setTitle(if (isNp) "कार्यक्रम हटाउनुहोस्?" else "Delete Event?")
                    .setMessage(event.title)
                    .setPositiveButton(if (isNp) "हटाउनुहोस्" else "Delete") { _, _ ->
                        host?.deletePersonalEvent(event.id)
                    }
                    .setNegativeButton(if (isNp) "रद्द" else "Cancel", null)
                    .show()
            }
        )

        binding.rvEventsList.layoutManager = LinearLayoutManager(ctx)
        binding.rvEventsList.adapter = adapter

        binding.toggleEventsTab.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            showHolidaysTab = checkedId == R.id.btn_tab_holidays
            lastState?.let { renderState(it) }
        }

        binding.btnNewEvent.setOnClickListener {
            val sel = lastState?.selectedBsDate ?: BsCalendarEngine.todayBsInNepal()
            host?.openAddEventDialog(sel, null)
        }

        binding.btnGrantAlarmPerm.setOnClickListener {
            host?.requestExactAlarmPermissionIfNeeded()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                host?.uiState?.collect { state ->
                    lastState = state
                    renderState(state)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lastState?.let { renderState(it) }
    }

    private fun renderState(state: PatroUiState) {
        val isNp = state.isNepali
        binding.btnTabPersonal.text = if (isNp) "मेरा कार्यक्रम" else "My Events"
        binding.btnTabHolidays.text = if (isNp) "चाडपर्व र बिदा" else "Holidays & Festivals"
        binding.btnNewEvent.text = if (isNp) "कार्यक्रम थप्नुहोस्" else "Add event"

        // Check Exact Alarm permission on API 31+
        if (!showHolidaysTab && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AlarmScheduler.canScheduleExactAlarms(requireContext())) {
            binding.bannerAlarmPermission.visibility = View.VISIBLE
            binding.tvAlarmPermissionMsg.text = if (isNp) {
                "ठीक समयमा रिमाइन्डर बजाउन 'Alarms & Reminders' अनुमति आवश्यक पर्न सक्छ।"
            } else {
                "Allow 'Alarms & Reminders' for exact-time offline notifications."
            }
            binding.btnGrantAlarmPerm.text = if (isNp) "सेटिङ" else "Allow"
        } else {
            binding.bannerAlarmPermission.visibility = View.GONE
        }

        val todayAd = BsCalendarEngine.todayAdInNepal()
        val rows = if (!showHolidaysTab) {
            val allEvents = eventRepo.getAllEvents()
            allEvents.map { ev ->
                val nextAd = EventRecurrenceEngine.nextOccurrenceAdDate(ev, todayAd)
                    ?: EventRecurrenceEngine.eventBaseAdDate(ev)
                val targetBs = BsCalendarEngine.adToBs(nextAd)
                val daysLeft = BsCalendarEngine.daysBetween(todayAd, nextAd)
                val catLabel = when (ev.category) {
                    EventCategory.BIRTHDAY -> if (isNp) "जन्मदिन" else "Birthday"
                    EventCategory.ANNIVERSARY -> if (isNp) "वार्षिकोत्सव" else "Anniversary"
                    EventCategory.PUJA_VRATA -> if (isNp) "पूजा / व्रत" else "Puja / Vrata"
                    EventCategory.REMINDER -> if (isNp) "रिमाइन्डर" else "Reminder"
                }
                val recLabel = when (ev.recurrence) {
                    RecurrenceType.NONE -> if (isNp) "एक पटक" else "One-time"
                    RecurrenceType.YEARLY_BS -> if (isNp) "वार्षिक (बि.सं.)" else "Yearly (BS)"
                    RecurrenceType.YEARLY_AD -> if (isNp) "वार्षिक (ई.सं.)" else "Yearly (AD)"
                }
                val alarmStr = if (ev.reminderEnabled) {
                    " • ⏰ ${NepaliNumerals.localizeDigits("%02d:%02d".format(ev.reminderHour, ev.reminderMinute), isNp)}"
                } else ""
                val countdown = when {
                    daysLeft == 0L -> if (isNp) "आज" else "Today"
                    daysLeft == 1L -> if (isNp) "भोलि" else "Tomorrow"
                    daysLeft > 1L -> if (isNp) "${NepaliNumerals.toNepaliDigits(daysLeft)} दिन पछि" else "In $daysLeft days"
                    else -> if (isNp) "बितेको" else "Past"
                }
                EventRowUi(
                    badgeDay = if (isNp) NepaliNumerals.toNepaliDigits(targetBs.day) else targetBs.day.toString(),
                    badgeMonth = if (isNp) NepaliNumerals.BS_MONTHS_NP[targetBs.month - 1] else NepaliNumerals.BS_MONTHS_EN[targetBs.month - 1],
                    title = ev.title,
                    subtitle = "$catLabel • ${NepaliNumerals.formatBsDate(targetBs, isNp)} (${NepaliNumerals.formatAdDate(nextAd, false)})",
                    meta = "$recLabel • $countdown$alarmStr",
                    targetBsDate = targetBs,
                    personalEvent = ev
                )
            }.sortedBy { BsCalendarEngine.bsToEpochDay(it.targetBsDate) }
        } else {
            officialRepo.getUpcomingHolidaysAndFestivals(todayAd, horizonDays = 200, includeNonPublic = true)
                .map { item ->
                    val title = if (isNp) item.entry.titleNp else item.entry.titleEn
                    val details = if (isNp) "विस्तारमा पढ्नुहोस्" else "Read details"
                    val daysStr = when (item.daysUntil) {
                        0L -> if (isNp) "आज" else "Today"
                        1L -> if (isNp) "भोलि" else "Tomorrow"
                        else -> if (isNp) "${NepaliNumerals.toNepaliDigits(item.daysUntil)} दिन पछि" else "In ${item.daysUntil} days"
                    }
                    val holidayTag = if (item.entry.isPublicHoliday) {
                        if (isNp) "सार्वजनिक बिदा • " else "Public Holiday • "
                    } else ""
                    EventRowUi(
                        badgeDay = if (isNp) NepaliNumerals.toNepaliDigits(item.bsDate.day) else item.bsDate.day.toString(),
                        badgeMonth = if (isNp) NepaliNumerals.BS_MONTHS_NP[item.bsDate.month - 1] else NepaliNumerals.BS_MONTHS_EN[item.bsDate.month - 1],
                        title = title,
                        subtitle = "${NepaliNumerals.formatBsDate(item.bsDate, isNp)} (${NepaliNumerals.formatAdDate(item.adDate, false)})",
                        meta = "$holidayTag$daysStr • $details ›",
                        targetBsDate = item.bsDate,
                        personalEvent = null,
                        holiday = item.entry
                    )
                }
        }

        if (rows.isEmpty()) {
            binding.tvEventsEmpty.visibility = View.VISIBLE
            binding.tvEventsEmpty.text = if (showHolidaysTab) {
                if (isNp) "आगामी चाडपर्व वा बिदा भेटिएन।" else "No upcoming festivals or holidays."
            } else if (isNp) {
                "कुनै व्यक्तिगत कार्यक्रम थपिएको छैन।\nजन्मदिन, वार्षिकोत्सव वा पूजा रिमाइन्डर थप्न 'कार्यक्रम थप्नुहोस्' थिच्नुहोस्।"
            } else {
                "No personal events saved yet.\nTap 'Add event' to schedule birthdays, anniversaries, or puja reminders offline."
            }
        } else {
            binding.tvEventsEmpty.visibility = View.GONE
        }

        adapter.submit(rows)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

data class EventRowUi(
    val badgeDay: String,
    val badgeMonth: String,
    val title: String,
    val subtitle: String,
    val meta: String,
    val targetBsDate: np.com.patro.offline.model.BsDate,
    val personalEvent: PersonalEvent?,
    val holiday: np.com.patro.offline.model.OfficialHolidayEntry? = null
)

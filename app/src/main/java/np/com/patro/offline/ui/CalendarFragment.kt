package np.com.patro.offline.ui

import android.os.Bundle
import android.text.style.ForegroundColorSpan
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import np.com.patro.offline.data.OfficialCalendarRepository
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.databinding.FragmentCalendarBinding
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CalendarCell

class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!

    private lateinit var officialRepo: OfficialCalendarRepository
    private lateinit var eventRepo: PersonalEventRepository
    private lateinit var adapter: CalendarAdapter

    private var displayedYear: Int = 2083
    private var displayedMonth: Int = 9

    private val host: PatroHost?
        get() = activity as? PatroHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        officialRepo = OfficialCalendarRepository(ctx)
        eventRepo = PersonalEventRepository(ctx)

        val initSelected = host?.uiState?.value?.selectedBsDate ?: BsCalendarEngine.todayBsInNepal()
        displayedYear = initSelected.year
        displayedMonth = initSelected.month

        adapter = CalendarAdapter { clickedBs ->
            displayedYear = clickedBs.year
            displayedMonth = clickedBs.month
            host?.selectDate(clickedBs, switchToCalendar = false)
        }
        binding.rvCalendarGrid.layoutManager = GridLayoutManager(ctx, 7)
        binding.rvCalendarGrid.adapter = adapter
        binding.rvCalendarGrid.itemAnimator = null
        binding.rvCalendarGrid.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            private var x = 0f
            private var y = 0f
            private var tracking = false
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        x = e.x
                        y = e.y
                        tracking = true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.x - x
                        if (tracking && abs(dx) > 56 * resources.displayMetrics.density &&
                            abs(dx) > abs(e.y - y) * 1.6f) {
                            tracking = false
                            rv.post { if (_binding?.rvCalendarGrid === rv) stepMonth(if (dx < 0) 1 else -1) }
                            return true
                        }
                    }
                    else -> tracking = false
                }
                return false
            }
        })

        binding.btnPrevMonth.setOnClickListener { stepMonth(-1) }
        binding.btnNextMonth.setOnClickListener { stepMonth(1) }
        binding.btnToday.setOnClickListener {
            host?.jumpToToday()
            val today = host?.uiState?.value?.todayBsDate ?: BsCalendarEngine.todayBsInNepal()
            displayedYear = today.year
            displayedMonth = today.month
            renderState(host?.uiState?.value ?: return@setOnClickListener)
        }
        binding.btnMonthYearJump.setOnClickListener { showJumpDialog() }

        binding.btnAddDayEvent.setOnClickListener {
            val sel = host?.uiState?.value?.selectedBsDate ?: BsCalendarEngine.todayBsInNepal()
            host?.openAddEventDialog(sel, null)
        }
        binding.btnShareDayCard.setOnClickListener {
            val sel = host?.uiState?.value?.selectedBsDate ?: BsCalendarEngine.todayBsInNepal()
            host?.shareDayCard(sel, null)
        }

        binding.swipeRefresh.setOnRefreshListener {
            host?.refreshTodayAndEvents()
            binding.swipeRefresh.isRefreshing = false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                host?.uiState?.collect { state ->
                    // Keep displayed month synced if user picked a date outside displayed month via converter
                    if (state.selectedBsDate.year != displayedYear || state.selectedBsDate.month != displayedMonth) {
                        if (lastKnownSelected != state.selectedBsDate) {
                            displayedYear = state.selectedBsDate.year
                            displayedMonth = state.selectedBsDate.month
                        }
                    }
                    lastKnownSelected = state.selectedBsDate
                    renderState(state)
                }
            }
        }
    }

    private var lastKnownSelected: BsDate? = null

    private fun stepMonth(delta: Int) {
        var y = displayedYear
        var m = displayedMonth + delta
        if (m < 1) {
            m = 12
            y -= 1
        } else if (m > 12) {
            m = 1
            y += 1
        }
        if (y !in BsCalendarEngine.MIN_BS_YEAR..BsCalendarEngine.MAX_BS_YEAR) return
        displayedYear = y
        displayedMonth = m
        val maxD = BsCalendarEngine.getDaysInBsMonth(y, m)
        val curDay = host?.uiState?.value?.selectedBsDate?.day ?: 1
        val nextSel = BsDate(y, m, curDay.coerceAtMost(maxD))
        lastKnownSelected = nextSel
        host?.selectDate(nextSel, switchToCalendar = false)
    }

    private fun showJumpDialog() {
        val state = host?.uiState?.value ?: return
        val isNp = state.isNepali
        val ctx = requireContext()

        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(44, 24, 44, 8)
        }

        val years = (BsCalendarEngine.MIN_BS_YEAR..BsCalendarEngine.MAX_BS_YEAR).toList()
        val yearLabels = years.map { if (isNp) NepaliNumerals.toNepaliDigits(it) else it.toString() }
        val yearSpinner = Spinner(ctx).apply {
            adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, yearLabels)
            setSelection((displayedYear - BsCalendarEngine.MIN_BS_YEAR).coerceIn(0, years.lastIndex))
        }

        val monthLabels = (0 until 12).map { idx ->
            if (isNp) NepaliNumerals.BS_MONTHS_NP[idx] else NepaliNumerals.BS_MONTHS_EN[idx]
        }
        val monthSpinner = Spinner(ctx).apply {
            adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, monthLabels)
            setSelection((displayedMonth - 1).coerceIn(0, 11))
        }

        container.addView(monthSpinner, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        container.addView(yearSpinner, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        MaterialAlertDialogBuilder(ctx)
            .setTitle(if (isNp) "महिना र वर्ष छान्नुहोस्" else "Jump to BS Month & Year")
            .setView(container)
            .setPositiveButton(if (isNp) "हेर्नुहोस्" else "Go") { _, _ ->
                val targetYear = years[yearSpinner.selectedItemPosition]
                val targetMonth = monthSpinner.selectedItemPosition + 1
                displayedYear = targetYear
                displayedMonth = targetMonth
                val targetBs = BsDate(targetYear, targetMonth, 1)
                lastKnownSelected = targetBs
                host?.selectDate(targetBs, switchToCalendar = false)
            }
            .setNegativeButton(if (isNp) "रद्द" else "Cancel", null)
            .show()
    }

    private var renderedState: PatroUiState? = null

    private fun renderState(state: PatroUiState) {
        val previous = renderedState
        renderedState = state
        if (previous != null && previous.selectedBsDate.year == displayedYear &&
            previous.selectedBsDate.month == displayedMonth &&
            previous.copy(selectedBsDate = state.selectedBsDate) == state) {
            adapter.select(state.selectedBsDate)
            renderSelectedDayDetails(state)
            return
        }
        val isNp = state.isNepali

        binding.tvGridLegend.text = buildSpannedString {
            inSpans(ForegroundColorSpan(binding.tvWd0.currentTextColor)) { append("■") }
            append(if (isNp) "  बिदा        ●  पर्व वा कार्यक्रम" else "  Day off        ●  Festival or event")
        }
        // Weekday headers
        val wdViews = listOf(
            binding.tvWd0, binding.tvWd1, binding.tvWd2, binding.tvWd3,
            binding.tvWd4, binding.tvWd5, binding.tvWd6
        )
        wdViews.forEachIndexed { idx, tv ->
            tv.text = if (isNp) NepaliNumerals.WEEKDAYS_SHORT_NP[idx] else NepaliNumerals.WEEKDAYS_SHORT_EN[idx]
        }

        binding.btnToday.text = if (isNp) "आज" else "Today"
        binding.btnAddDayEvent.text = if (isNp) "कार्यक्रम" else "Add event"
        binding.btnShareDayCard.text = if (isNp) "सेयर" else "Share"

        val monthTitle = if (isNp) {
            "${NepaliNumerals.BS_MONTHS_NP[displayedMonth - 1]} ${NepaliNumerals.toNepaliDigits(displayedYear)}"
        } else {
            "${NepaliNumerals.BS_MONTHS_EN[displayedMonth - 1]} $displayedYear"
        }
        binding.btnMonthYearJump.text = "$monthTitle ▾"

        val daysInMonth = BsCalendarEngine.getDaysInBsMonth(displayedYear, displayedMonth)
        val firstBs = BsDate(displayedYear, displayedMonth, 1)
        val firstAd = BsCalendarEngine.bsToAd(firstBs)
        val lastAd = BsCalendarEngine.bsToAd(BsDate(displayedYear, displayedMonth, daysInMonth))
        binding.tvAdMonthRange.text =
            "${NepaliNumerals.AD_MONTHS_SHORT_EN[firstAd.month - 1]} ${firstAd.year} – ${NepaliNumerals.AD_MONTHS_SHORT_EN[lastAd.month - 1]} ${lastAd.year}"

        binding.btnPrevMonth.contentDescription = if (isNp) "अघिल्लो महिना" else "Previous month"
        binding.btnNextMonth.contentDescription = if (isNp) "अर्को महिना" else "Next month"
        binding.btnPrevMonth.isEnabled = displayedYear > BsCalendarEngine.MIN_BS_YEAR || displayedMonth > 1
        binding.btnNextMonth.isEnabled = displayedYear < BsCalendarEngine.MAX_BS_YEAR || displayedMonth < 12

        val leadingBlanks = BsCalendarEngine.weekdayIndex(firstAd) // 0=Sun..6=Sat
        val personalMonthMap = eventRepo.getEventsInBsMonth(displayedYear, displayedMonth)

        val slots = ((leadingBlanks + daysInMonth + 6) / 7) * 7
        val cells = ArrayList<CalendarCell?>(slots)
        val firstEpoch = BsCalendarEngine.bsToEpochDay(firstBs)
        val minDay = BsCalendarEngine.bsToEpochDay(BsDate(BsCalendarEngine.MIN_BS_YEAR, 1, 1))
        val maxYear = BsCalendarEngine.MAX_BS_YEAR
        val maxDay = BsCalendarEngine.bsToEpochDay(
            BsDate(maxYear, 12, BsCalendarEngine.getDaysInBsMonth(maxYear, 12))
        )
        for (slot in 0 until slots) {
            val epochDay = firstEpoch + slot - leadingBlanks
            if (epochDay !in minDay..maxDay) {
                cells.add(null)
                continue
            }
            val cellBs = BsCalendarEngine.epochDayToBs(epochDay)
            val cellAd = BsCalendarEngine.epochDayToAd(epochDay)
            val inCurrent = cellBs.year == displayedYear && cellBs.month == displayedMonth

            val panchang = PanchangEngine.calculateForDate(cellBs, state.city, isNp)
            val officialEntries = officialRepo.getEntriesForDate(cellBs, cellAd, panchang)
            val personalEvents = if (inCurrent) {
                personalMonthMap[cellBs.day].orEmpty()
            } else {
                emptyList()
            }

            val isPubHol = officialEntries.any { it.isPublicHoliday }
            val hasFest = officialEntries.isNotEmpty()
            val primaryEntry = officialEntries.firstOrNull()

            cells.add(
                CalendarCell(
                    bsDate = cellBs,
                    adDate = cellAd,
                    inCurrentMonth = inCurrent,
                    isToday = cellBs == state.todayBsDate,
                    isWeekend = panchang.weekdayIndex == 6 || panchang.weekdayIndex == 0,
                    isPublicHoliday = isPubHol,
                    isEkadashi = panchang.isEkadashi,
                    isPurnima = panchang.isPurnima,
                    isAunsi = panchang.isAunsi,
                    hasFestival = hasFest,
                    hasPersonalEvent = personalEvents.isNotEmpty(),
                    tithiShortNp = PanchangEngine.TITHIS_SHORT_NP[panchang.tithiNumber - 1],
                    tithiShortEn = PanchangEngine.TITHIS_SHORT_EN[panchang.tithiNumber - 1],
                    primaryTagNp = primaryEntry?.titleNp,
                    primaryTagEn = primaryEntry?.titleEn
                )
            )
        }

        adapter.submitData(cells, state.selectedBsDate, isNp)
        renderSelectedDayDetails(state)
    }

    private fun renderSelectedDayDetails(state: PatroUiState) {
        val isNp = state.isNepali
        val selBs = state.selectedBsDate
        val panchang = PanchangEngine.calculateForDate(selBs, state.city, isNp)
        val selAd = panchang.adDate

        val today = selBs == state.todayBsDate
        val dayLabel = if (isNp) {
            if (today) "आज" else "छानिएको दिन"
        } else if (today) "Today" else "Selected day"
        val city = if (isNp) panchang.city.nameNp else panchang.city.nameEn
        binding.dateBanner.tvDayContext.text = "$dayLabel   •   $city"
        binding.dateBanner.tvSelectedBs.text = if (isNp) {
            "${NepaliNumerals.formatBsDate(selBs, true)} बि.सं."
        } else {
            "${NepaliNumerals.formatBsDate(selBs, false)} BS"
        }
        val wd = if (isNp) NepaliNumerals.WEEKDAYS_NP[panchang.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[panchang.weekdayIndex]
        binding.dateBanner.tvSelectedAdWeekday.text = "$wd • ${NepaliNumerals.formatAdDate(selAd, false)}"

        binding.dateBanner.tvLunarDay.text = if (isNp) {
            "${panchang.pakshaNp} ${panchang.tithiNameNp}"
        } else {
            "${panchang.pakshaEn} ${panchang.tithiNameEn}"
        }
        binding.dateBanner.tvSunTimes.text = if (isNp) {
            "सूर्योदय ${panchang.sunriseTime}  •  सूर्यास्त ${panchang.sunsetTime}"
        } else {
            "Sunrise ${panchang.sunriseTime}  •  Sunset ${panchang.sunsetTime}"
        }

        val holidays = officialRepo.getEntriesForDate(selBs, selAd, panchang)
        if (holidays.isNotEmpty()) {
            binding.tvDayHolidays.visibility = View.VISIBLE
            binding.tvDayHolidays.isFocusable = true
            binding.tvDayHolidays.setOnClickListener {
                requireContext().showFestival(selBs, holidays, isNp, host)
            }
            binding.tvDayHolidays.text = holidays.joinToString("\n") { entry ->
                val title = if (isNp) entry.titleNp else entry.titleEn
                val badge = if (entry.isPublicHoliday) {
                    if (isNp) " [सार्वजनिक बिदा]" else " [Public Holiday]"
                } else ""
                "★ $title$badge  ›"
            }
        } else {
            binding.tvDayHolidays.visibility = View.GONE
        }

        val personal = eventRepo.getEventsForDate(selBs, selAd)
        if (personal.isNotEmpty()) {
            binding.tvDayPersonalEvents.visibility = View.VISIBLE
            binding.tvDayPersonalEvents.text = personal.joinToString("\n") { resolved ->
                val yrSuffix = resolved.anniversaryNumber?.let { n ->
                    if (isNp) " (${NepaliNumerals.toNepaliDigits(n)} वर्ष)" else " ($n yr)"
                } ?: ""
                "• ${resolved.event.title}$yrSuffix"
            }
        } else {
            binding.tvDayPersonalEvents.visibility = View.GONE
        }

        binding.tvDayPanchangSummary.text = if (isNp) {
            """
            तिथि: ${panchang.lunarMonthNp} ${panchang.pakshaNp} ${panchang.tithiNameNp} (${panchang.tithiEndTime})
            नक्षत्र: ${panchang.nakshatraNameNp} (चरण ${NepaliNumerals.toNepaliDigits(panchang.nakshatraPada)}) • ${panchang.nakshatraEndTime}
            योग / करण: ${panchang.yogaNameNp} / ${panchang.karanaNameNp}
            चन्द्र राशि: ${panchang.chandraRashiNp}   |   सूर्योदय/अस्त (${panchang.city.nameNp}): ${panchang.sunriseTime} – ${panchang.sunsetTime}
            अभिजित मुहूर्त: ${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.startMinutes, true)} – ${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.endMinutes, true)}
            राहु काल: ${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.startMinutes, true)} – ${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.endMinutes, true)}
            """.trimIndent()
        } else {
            """
            Tithi: ${panchang.lunarMonthEn} ${panchang.pakshaEn} ${panchang.tithiNameEn} (${panchang.tithiEndTime})
            Nakshatra: ${panchang.nakshatraNameEn} (Pada ${panchang.nakshatraPada}) • ${panchang.nakshatraEndTime}
            Yoga / Karana: ${panchang.yogaNameEn} / ${panchang.karanaNameEn}
            Chandra Rashi: ${panchang.chandraRashiEn}   |   Sunrise/Set (${panchang.city.nameEn}): ${panchang.sunriseTime} – ${panchang.sunsetTime}
            Abhijit Muhurta: ${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.startMinutes, false)} – ${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.endMinutes, false)}
            Rahu Kaal: ${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.startMinutes, false)} – ${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.endMinutes, false)}
            """.trimIndent()
        }

        val alertLines = mutableListOf<String>()
        if (panchang.isBhadraActive) {
            alertLines.add(if (isNp) "⚠ भद्रा: ${panchang.bhadraWindow}" else "⚠ Bhadra Active: ${panchang.bhadraWindow}")
        }
        if (panchang.isPanchakActive) {
            alertLines.add(if (isNp) "⚠ पञ्चक: ${panchang.panchakTypeNp}" else "⚠ Panchak Active: ${panchang.panchakTypeEn}")
        }
        if (alertLines.isEmpty()) {
            binding.tvDayAlertsSummary.text = if (isNp) {
                "✓ भद्रा र पञ्चक सक्रिय छैनन्।"
            } else {
                "✓ No Bhadra or Panchak alert for this date."
            }
        } else {
            binding.tvDayAlertsSummary.text = alertLines.joinToString("\n")
        }
    }

    override fun onDestroyView() {
        renderedState = null
        super.onDestroyView()
        _binding = null
    }
}

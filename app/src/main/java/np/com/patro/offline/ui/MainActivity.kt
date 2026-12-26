package np.com.patro.offline.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import np.com.patro.offline.R
import np.com.patro.offline.alarm.AlarmScheduler
import np.com.patro.offline.alarm.NotificationHelper
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.data.OfficialCalendarRepository
import np.com.patro.offline.data.PersonalEventRepository
import np.com.patro.offline.databinding.ActivityMainBinding
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.engine.RashifalEngine
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.PersonalEvent
import np.com.patro.offline.share.PatroCardRenderer
import np.com.patro.offline.widget.PatroWidgetProvider

class MainActivity : AppCompatActivity(), PatroHost {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppPreferences
    private lateinit var eventRepo: PersonalEventRepository
    private lateinit var officialRepo: OfficialCalendarRepository

    private lateinit var _uiState: MutableStateFlow<PatroUiState>
    override val uiState: StateFlow<PatroUiState> get() = _uiState.asStateFlow()

    private var currentTabId: Int = R.id.nav_calendar

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        _uiState.value = _uiState.value.copy(eventsVersion = _uiState.value.eventsVersion + 1)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = AppPreferences(this)
        setTheme(
            if (prefs.themeMode == AppThemeMode.DARK_FLOODLIGHT) {
                R.style.Theme_Patro_DarkFloodlight
            } else {
                R.style.Theme_Patro_LightPaper
            }
        )
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        eventRepo = PersonalEventRepository(this)
        officialRepo = OfficialCalendarRepository(this)

        val todayBs = BsCalendarEngine.todayBsInNepal()
        val restoredDate = if (savedInstanceState != null) {
            val y = savedInstanceState.getInt(KEY_SEL_YEAR, todayBs.year)
            val m = savedInstanceState.getInt(KEY_SEL_MONTH, todayBs.month)
            val d = savedInstanceState.getInt(KEY_SEL_DAY, todayBs.day)
            if (BsCalendarEngine.isBsDateValid(y, m, d)) BsDate(y, m, d) else todayBs
        } else {
            widgetDate(intent) ?: todayBs
        }

        currentTabId = savedInstanceState?.getInt(KEY_TAB_ID, R.id.nav_calendar) ?: R.id.nav_calendar
        if (intent?.getIntExtra(EXTRA_TARGET_TAB, -1) == TAB_EVENTS) {
            currentTabId = R.id.nav_events
        }

        if (savedInstanceState == null && intent?.action == WIDGET_PANCHANG) currentTabId = R.id.nav_panchang

        _uiState = MutableStateFlow(
            PatroUiState(
                isNepali = prefs.isNepaliLanguage,
                themeMode = prefs.themeMode,
                city = PanchangEngine.getCityById(prefs.selectedCityId),
                selectedBsDate = restoredDate,
                todayBsDate = todayBs,
                eventsVersion = 0
            )
        )

        setupTopBar()
        setupNavigation()
        observeUiState()

        if (savedInstanceState == null || supportFragmentManager.findFragmentById(R.id.fragment_container) == null) {
            switchTab(currentTabId)
        } else {
            syncNavSelection(currentTabId)
        }

        NotificationHelper.ensureChannel(this)
        AlarmScheduler.rescheduleAll(this)
        PatroWidgetProvider.updateAllWidgets(this)
    }

    private fun widgetDate(intent: Intent?): BsDate? {
        if (intent?.action != WIDGET_CALENDAR && intent?.action != WIDGET_PANCHANG) return null
        val parts = intent.getIntArrayExtra(WIDGET_DATE) ?: return null
        if (parts.size != 3 || !BsCalendarEngine.isBsDateValid(parts[0], parts[1], parts[2])) return null
        return BsDate(parts[0], parts[1], parts[2])
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        widgetDate(intent)?.let {
            selectDate(it, switchToCalendar = false)
            val tab = if (intent?.action == WIDGET_PANCHANG) R.id.nav_panchang else R.id.nav_calendar
            if (tab != currentTabId) switchTab(tab)
            return
        }
        if (intent?.getIntExtra(EXTRA_TARGET_TAB, -1) == TAB_EVENTS) {
            switchTab(R.id.nav_events)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val sel = _uiState.value.selectedBsDate
        outState.putInt(KEY_TAB_ID, currentTabId)
        outState.putInt(KEY_SEL_YEAR, sel.year)
        outState.putInt(KEY_SEL_MONTH, sel.month)
        outState.putInt(KEY_SEL_DAY, sel.day)
    }

    private fun setupTopBar() {
        binding.btnLangToggle.setOnClickListener {
            val next = !_uiState.value.isNepali
            prefs.isNepaliLanguage = next
            _uiState.value = _uiState.value.copy(isNepali = next)
            PatroWidgetProvider.updateAllWidgets(this)
        }

        binding.btnThemeToggle.setOnClickListener {
            val nextTheme = if (_uiState.value.themeMode == AppThemeMode.DARK_FLOODLIGHT) {
                AppThemeMode.LIGHT_PAPER
            } else {
                AppThemeMode.DARK_FLOODLIGHT
            }
            prefs.themeMode = nextTheme
            recreate()
        }

        binding.btnCityPicker.setOnClickListener {
            showCityPickerDialog()
        }
    }

    private fun setupNavigation() {
        binding.bottomNav?.setOnItemSelectedListener { item ->
            if (currentTabId != item.itemId) {
                switchTab(item.itemId)
            }
            true
        }
        binding.navRail?.setOnItemSelectedListener { item ->
            if (currentTabId != item.itemId) {
                switchTab(item.itemId)
            }
            true
        }
    }

    private fun syncNavSelection(tabId: Int) {
        binding.bottomNav?.selectedItemId = tabId
        binding.navRail?.selectedItemId = tabId
    }

    private fun switchTab(tabId: Int) {
        currentTabId = tabId
        val fragment: Fragment = when (tabId) {
            R.id.nav_panchang -> PanchangFragment()
            R.id.nav_tools -> ToolsFragment()
            R.id.nav_events -> EventsFragment()
            R.id.nav_news -> NewsFragment()
            else -> CalendarFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        syncNavSelection(tabId)
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                _uiState.collect { state ->
                    val isNp = state.isNepali
                    binding.tvAppTitle.text = "MitiSutra"
                    binding.tvAppSubtitle.text = if (isNp) {
                        "नेपाली पात्रो"
                    } else {
                        "Nepali Patro"
                    }
                    binding.btnLangToggle.text = if (isNp) "EN" else "नेपाली"
                    binding.btnThemeToggle.contentDescription = if (isNp) "थिम बदल्नुहोस्" else "Switch theme"
                    binding.btnLangToggle.contentDescription = if (isNp) "Switch to English" else "नेपालीमा हेर्नुहोस्"
                    binding.btnThemeToggle.text =
                        if (state.themeMode == AppThemeMode.DARK_FLOODLIGHT) "☀" else "☾"
                    binding.btnCityPicker.text = if (isNp) state.city.nameNp else state.city.nameEn

                    updateNavMenuTitles(isNp)
                }
            }
        }
    }

    private fun updateNavMenuTitles(isNp: Boolean) {
        val menus = listOfNotNull(binding.bottomNav?.menu, binding.navRail?.menu)
        for (menu in menus) {
            menu.findItem(R.id.nav_calendar)?.title = if (isNp) "पात्रो" else "Patro"
            menu.findItem(R.id.nav_panchang)?.title = if (isNp) "पञ्चाङ्ग" else "Panchang"
            menu.findItem(R.id.nav_tools)?.title = if (isNp) "उपकरण" else "Tools"
            menu.findItem(R.id.nav_events)?.title = if (isNp) "कार्यक्रम" else "Events"
            menu.findItem(R.id.nav_news)?.title = if (isNp) "समाचार" else "News"
        }
    }

    private fun showCityPickerDialog() {
        val isNp = _uiState.value.isNepali
        val cities = PanchangEngine.CITY_PRESETS
        val labels = cities.map { c ->
            if (isNp) "${c.nameNp} (${c.provinceNp})" else "${c.nameEn} (${c.provinceEn})"
        }.toTypedArray()
        val currentIdx = cities.indexOfFirst { it.id == _uiState.value.city.id }.coerceAtLeast(0)

        MaterialAlertDialogBuilder(this)
            .setTitle(if (isNp) "सूर्योदय शहर छान्नुहोस्" else "Select Nepal City")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                val chosen = cities[which]
                prefs.selectedCityId = chosen.id
                _uiState.value = _uiState.value.copy(city = chosen)
                PatroWidgetProvider.updateAllWidgets(this)
                dialog.dismiss()
            }
            .setNegativeButton(if (isNp) "रद्द" else "Cancel", null)
            .show()
    }

    override fun selectDate(bsDate: BsDate, switchToCalendar: Boolean) {
        _uiState.value = _uiState.value.copy(selectedBsDate = bsDate)
        if (switchToCalendar && currentTabId != R.id.nav_calendar) {
            switchTab(R.id.nav_calendar)
        }
    }

    override fun jumpToToday() {
        val todayBs = BsCalendarEngine.todayBsInNepal()
        _uiState.value = _uiState.value.copy(
            todayBsDate = todayBs,
            selectedBsDate = todayBs
        )
    }

    override fun openAddEventDialog(initialBsDate: BsDate, existingEvent: PersonalEvent?) {
        EventEditorDialog.show(
            context = this,
            isNepali = _uiState.value.isNepali,
            initialBsDate = initialBsDate,
            existingEvent = existingEvent
        ) { savedEvent ->
            eventRepo.saveEvent(savedEvent)
            if (savedEvent.reminderEnabled) {
                requestNotificationPermissionIfNeeded()
                AlarmScheduler.scheduleEventReminder(this, savedEvent)
            } else {
                AlarmScheduler.cancelEventReminder(this, savedEvent.id)
            }
            PatroWidgetProvider.updateAllWidgets(this)
            _uiState.value = _uiState.value.copy(eventsVersion = _uiState.value.eventsVersion + 1)
            val msg = if (_uiState.value.isNepali) "कार्यक्रम सुरक्षित गरियो" else "Event saved offline"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    override fun deletePersonalEvent(eventId: String) {
        eventRepo.deleteEvent(eventId)
        AlarmScheduler.cancelEventReminder(this, eventId)
        PatroWidgetProvider.updateAllWidgets(this)
        _uiState.value = _uiState.value.copy(eventsVersion = _uiState.value.eventsVersion + 1)
    }

    override fun shareDayCard(bsDate: BsDate, rashiIndex: Int?) {
        val state = _uiState.value
        val isNp = state.isNepali
        lifecycleScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val panchang = PanchangEngine.calculateForDate(bsDate, state.city, isNp)
                val adDate = panchang.adDate
                val holidays = officialRepo.getEntriesForDate(bsDate, adDate, panchang)
                val rashiItem = if (rashiIndex != null) {
                    RashifalEngine.generateDailyRashifal(panchang).getOrNull(rashiIndex)
                } else null
                PatroCardRenderer.renderAndSaveShareCard(
                    context = this@MainActivity,
                    panchang = panchang,
                    holidays = holidays,
                    highlightedRashi = rashiItem,
                    isNepali = isNp,
                    themeMode = state.themeMode
                )
            }
            val title = if (isNp) "MitiSutra पात्रो कार्ड सेयर गर्नुहोस्" else "Share MitiSutra Card"
            val caption = if (isNp) {
                "${NepaliNumerals.formatBsDate(bsDate, true)} — MitiSutra"
            } else {
                "${NepaliNumerals.formatBsDate(bsDate, false)} — MitiSutra"
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, title))
        }
    }

    override fun requestExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AlarmScheduler.canScheduleExactAlarms(this)) {
            runCatching {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
        }
    }

    override fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun refreshTodayAndEvents() {
        val todayBs = BsCalendarEngine.todayBsInNepal()
        _uiState.value = _uiState.value.copy(
            todayBsDate = todayBs,
            eventsVersion = _uiState.value.eventsVersion + 1
        )
        PatroWidgetProvider.updateAllWidgets(this)
    }

    companion object {
        const val WIDGET_DATE = "widget_date"
        const val WIDGET_PANCHANG = "np.com.patro.offline.OPEN_PANCHANG"
        const val WIDGET_CALENDAR = "np.com.patro.offline.OPEN_CALENDAR"
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        const val TAB_EVENTS = 3
        private const val KEY_TAB_ID = "tab_id"
        private const val KEY_SEL_YEAR = "sel_year"
        private const val KEY_SEL_MONTH = "sel_month"
        private const val KEY_SEL_DAY = "sel_day"
    }
}

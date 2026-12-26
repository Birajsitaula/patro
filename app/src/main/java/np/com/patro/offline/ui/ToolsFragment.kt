package np.com.patro.offline.ui

import android.content.Intent
import np.com.patro.offline.widget.showWidgetGallery
import np.com.patro.offline.keyboard.KeyboardActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import np.com.patro.offline.R
import np.com.patro.offline.databinding.FragmentToolsBinding
import np.com.patro.offline.engine.BsCalendarEngine
import np.com.patro.offline.engine.GunaMilanEngine
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.model.AdDate
import np.com.patro.offline.model.BsDate

class ToolsFragment : Fragment() {

    private var _binding: FragmentToolsBinding? = null
    private val binding get() = _binding!!

    private lateinit var kootAdapter: KootScoreAdapter
    private var lastConvertedBs: BsDate? = null
    private var isBsToAd = true
    private var currentIsNp = true

    private val host: PatroHost?
        get() = activity as? PatroHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentToolsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnWidgets.setOnClickListener { showWidgetGallery(requireContext(), currentIsNp) }
        binding.btnKeyboard.setOnClickListener {
            startActivity(Intent(requireContext(), KeyboardActivity::class.java))
        }
        kootAdapter = KootScoreAdapter()
        binding.rvKootScores.layoutManager = LinearLayoutManager(requireContext())
        binding.rvKootScores.adapter = kootAdapter

        val todayBs = BsCalendarEngine.todayBsInNepal()
        binding.etConvYear.setText(todayBs.year.toString())
        binding.etConvDay.setText(todayBs.day.toString())
        binding.etDiffToY.setText(todayBs.year.toString())
        binding.etDiffToM.setText(todayBs.month.toString())
        binding.etDiffToD.setText(todayBs.day.toString())

        binding.toggleToolMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val showGuna = checkedId == R.id.btn_mode_guna
            binding.panelConverter.visibility = if (showGuna) View.GONE else View.VISIBLE
            binding.panelGunaMilan.visibility = if (showGuna) View.VISIBLE else View.GONE
        }

        binding.toggleConvDirection.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isBsToAd = checkedId == R.id.btn_dir_bs_to_ad
            populateMonthSpinner()
            if (isBsToAd) {
                val bs = BsCalendarEngine.todayBsInNepal()
                binding.etConvYear.setText(bs.year.toString())
                binding.spConvMonth.setSelection(bs.month - 1)
                binding.etConvDay.setText(bs.day.toString())
            } else {
                val ad = BsCalendarEngine.todayAdInNepal()
                binding.etConvYear.setText(ad.year.toString())
                binding.spConvMonth.setSelection(ad.month - 1)
                binding.etConvDay.setText(ad.day.toString())
            }
            performDateConversion()
        }

        binding.btnConvertNow.setOnClickListener { performDateConversion() }
        binding.btnOpenConvertedInCal.setOnClickListener {
            performDateConversion()
            lastConvertedBs?.let { host?.selectDate(it, switchToCalendar = true) }
        }
        binding.btnCalcDiff.setOnClickListener { performDateDifference() }

        setupGunaMilanInputs()
        binding.btnCalculateGuna.setOnClickListener { performGunaMilan() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                host?.uiState?.collect { state ->
                    currentIsNp = state.isNepali
                    updateLabels(state.isNepali)
                }
            }
        }
    }

    private fun updateLabels(isNp: Boolean) {
        binding.btnWidgets.text = if (isNp) "विजेटहरू  ›" else "Widgets  ›"
        binding.btnKeyboard.text = if (isNp) "⌨  नेपाली किबोर्ड  ›" else "⌨  Nepali keyboard  ›"
        binding.btnModeConverter.text = if (isNp) "मिति रूपान्तरण" else "Date Converter"
        binding.btnModeGuna.text = if (isNp) "कुण्डली गुण मिलान" else "Guna Milan (36)"

        binding.tvConvTitle.text = if (isNp) "बि.सं. ↔ ई.सं. मिति रूपान्तरण" else "BS ↔ AD Date Converter"
        binding.btnDirBsToAd.text = if (isNp) "बि.सं. → ई.सं." else "BS → AD"
        binding.btnDirAdToBs.text = if (isNp) "ई.सं. → बि.सं." else "AD → BS"
        binding.btnConvertNow.text = if (isNp) "रूपान्तरण" else "Convert"
        binding.btnOpenConvertedInCal.text = if (isNp) "पात्रोमा हेर्नुहोस्" else "Open in Patro"

        binding.tvDiffTitle.text = if (isNp) "उमेर र मिति अन्तर गणना (बि.सं.)" else "Age & Date Difference (BS)"
        binding.tvDiffFromLabel.text = if (isNp) "सुरु / जन्म मिति (वर्ष - महिना - दिन)" else "Start / Birth Date (BS Year - Month - Day)"
        binding.tvDiffToLabel.text = if (isNp) "लक्ष्य मिति (पूर्वनिर्धारित: आज)" else "Target Date (Default: Today)"
        binding.btnCalcDiff.text = if (isNp) "गणना गर्नुहोस्" else "Calculate Age & Difference"

        binding.tvGunaTitle.text = if (isNp) "अष्टकूट कुण्डली गुण मिलान (३६ अंक)" else "Ashtakoot Guna Milan (36 Points)"
        binding.tvGroomLabel.text = if (isNp) "वर (Groom) नक्षत्र र चरण" else "Groom Nakshatra & Pada"
        binding.tvBrideLabel.text = if (isNp) "वधू (Bride) नक्षत्र र चरण" else "Bride Nakshatra & Pada"
        binding.btnCalculateGuna.text = if (isNp) "गुण मिलान गणना गर्नुहोस्" else "Match Kundali (Calculate)"

        populateMonthSpinner()
        refreshGunaSpinners()
        performDateConversion()
        if (binding.etDiffFromY.text.isNotBlank()) performDateDifference()
        else binding.tvDiffResult.visibility = View.GONE
        performGunaMilan()
    }

    private fun populateMonthSpinner() {
        val prevSel = binding.spConvMonth.selectedItemPosition.takeIf { it in 0..11 }
            ?: (BsCalendarEngine.todayBsInNepal().month - 1)
        val items = (0 until 12).map { i ->
            if (isBsToAd) {
                if (currentIsNp) NepaliNumerals.BS_MONTHS_NP[i] else NepaliNumerals.BS_MONTHS_EN[i]
            } else {
                if (currentIsNp) NepaliNumerals.AD_MONTHS_NP[i] else NepaliNumerals.AD_MONTHS_EN[i]
            }
        }
        binding.spConvMonth.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items)
        binding.spConvMonth.setSelection(prevSel)
    }

    private fun performDateConversion() {
        lastConvertedBs = null
        val y = binding.etConvYear.text.toString().trim().toIntOrNull()
        val m = binding.spConvMonth.selectedItemPosition + 1
        val d = binding.etConvDay.text.toString().trim().toIntOrNull()
        val isNp = currentIsNp

        if (y == null || d == null) {
            binding.tvConvResult.text = if (isNp) "कृपया सही वर्ष र दिन राख्नुहोस्।" else "Please enter a valid year and day."
            return
        }

        try {
            if (isBsToAd) {
                if (!BsCalendarEngine.isBsDateValid(y, m, d)) {
                    binding.tvConvResult.text = if (isNp) {
                        "बि.सं. १९७०–२१०० भित्रको सही मिति राख्नुहोस्।"
                    } else {
                        "Invalid BS date (supported: BS 1970–2100)."
                    }
                    return
                }
                val bs = BsDate(y, m, d)
                val ad = BsCalendarEngine.bsToAd(bs)
                lastConvertedBs = bs
                val p = PanchangEngine.calculateForDate(bs, host?.uiState?.value?.city ?: PanchangEngine.DEFAULT_CITY, isNp)
                val wd = if (isNp) NepaliNumerals.WEEKDAYS_NP[p.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[p.weekdayIndex]
                val leapNote = if (BsCalendarEngine.isAdLeapYear(ad.year)) {
                    if (isNp) "अधिक वर्ष (Leap)" else "AD Leap Year"
                } else {
                    if (isNp) "सामान्य वर्ष" else "Standard Year"
                }
                binding.tvConvResult.text = if (isNp) {
                    "ई.सं. मिति: ${NepaliNumerals.formatAdDate(ad, false)} ($wd)\nतिथि: ${p.lunarMonthNp} ${p.pakshaNp} ${p.tithiNameNp} • $leapNote"
                } else {
                    "AD Date: ${NepaliNumerals.formatAdDate(ad, false)} ($wd)\nTithi: ${p.lunarMonthEn} ${p.pakshaEn} ${p.tithiNameEn} • $leapNote"
                }
            } else {
                if (!BsCalendarEngine.isAdDateValid(y, m, d)) {
                    binding.tvConvResult.text = if (isNp) "सही अंग्रेजी मिति राख्नुहोस्।" else "Invalid AD date."
                    return
                }
                val ad = AdDate(y, m, d)
                if (ad < BsCalendarEngine.MIN_AD_DATE || ad > BsCalendarEngine.MAX_AD_DATE) {
                    binding.tvConvResult.text = if (isNp) {
                        "समर्थित अवधि: ${BsCalendarEngine.MIN_AD_DATE.toIsoKey()} – ${BsCalendarEngine.MAX_AD_DATE.toIsoKey()}"
                    } else {
                        "Supported AD range: ${BsCalendarEngine.MIN_AD_DATE.toIsoKey()} – ${BsCalendarEngine.MAX_AD_DATE.toIsoKey()}"
                    }
                    return
                }
                val bs = BsCalendarEngine.adToBs(ad)
                lastConvertedBs = bs
                val p = PanchangEngine.calculateForDate(bs, host?.uiState?.value?.city ?: PanchangEngine.DEFAULT_CITY, isNp)
                val wd = if (isNp) NepaliNumerals.WEEKDAYS_NP[p.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[p.weekdayIndex]
                binding.tvConvResult.text = if (isNp) {
                    "बि.सं. मिति: ${NepaliNumerals.formatBsDate(bs, true)} ($wd)\nतिथि: ${p.lunarMonthNp} ${p.pakshaNp} ${p.tithiNameNp}"
                } else {
                    "BS Date: ${NepaliNumerals.formatBsDate(bs, false)} ($wd)\nTithi: ${p.lunarMonthEn} ${p.pakshaEn} ${p.tithiNameEn}"
                }
            }
        } catch (e: Exception) {
            binding.tvConvResult.text = e.message ?: "Conversion error"
        }
    }

    private fun performDateDifference() {
        binding.tvDiffResult.visibility = View.VISIBLE
        val fy = binding.etDiffFromY.text.toString().trim().toIntOrNull()
        val fm = binding.etDiffFromM.text.toString().trim().toIntOrNull()
        val fd = binding.etDiffFromD.text.toString().trim().toIntOrNull()
        val ty = binding.etDiffToY.text.toString().trim().toIntOrNull()
        val tm = binding.etDiffToM.text.toString().trim().toIntOrNull()
        val td = binding.etDiffToD.text.toString().trim().toIntOrNull()
        val isNp = currentIsNp

        if (fy == null || fm == null || fd == null || ty == null || tm == null || td == null ||
            !BsCalendarEngine.isBsDateValid(fy, fm, fd) ||
            !BsCalendarEngine.isBsDateValid(ty, tm, td)
        ) {
            binding.tvDiffResult.text = if (isNp) {
                "कृपया बि.सं. १९७०–२१०० भित्रका दुवै मिति सही राख्नुहोस्।"
            } else {
                "Please enter two valid BS dates (1970–2100)."
            }
            return
        }

        val fromBs = BsDate(fy, fm, fd)
        val toBs = BsDate(ty, tm, td)
        val diff = BsCalendarEngine.calculateBsDifference(fromBs, toBs)
        val bornPanchang = PanchangEngine.calculateForDate(fromBs, host?.uiState?.value?.city ?: PanchangEngine.DEFAULT_CITY, isNp)
        val bornWd = if (isNp) NepaliNumerals.WEEKDAYS_NP[bornPanchang.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[bornPanchang.weekdayIndex]

        binding.tvDiffResult.text = if (isNp) {
            """
            अन्तर / उमेर: ${NepaliNumerals.toNepaliDigits(diff.years)} वर्ष, ${NepaliNumerals.toNepaliDigits(diff.months)} महिना, ${NepaliNumerals.toNepaliDigits(diff.days)} दिन
            जम्मा दिन: ${NepaliNumerals.toNepaliDigits(kotlin.math.abs(diff.totalDays))} दिन (${NepaliNumerals.toNepaliDigits(diff.totalWeeks)} हप्ता ${NepaliNumerals.toNepaliDigits(diff.remainingDays)} दिन)
            प्रथम मितिको बार / नक्षत्र / राशि: $bornWd • ${bornPanchang.nakshatraNameNp} • ${bornPanchang.chandraRashiNp}
            """.trimIndent()
        } else {
            """
            Age / Duration: ${diff.years} yrs, ${diff.months} mos, ${diff.days} days${if (diff.isNegative) " (reverse)" else ""}
            Total Span: ${kotlin.math.abs(diff.totalDays)} days (${diff.totalWeeks} weeks, ${diff.remainingDays} days)
            Start Date Weekday / Nakshatra / Rashi: $bornWd • ${bornPanchang.nakshatraNameEn} • ${bornPanchang.chandraRashiEn}
            """.trimIndent()
        }
    }

    private fun setupGunaMilanInputs() {
        refreshGunaSpinners()
        binding.spGroomNakshatra.setSelection(0)
        binding.spGroomPada.setSelection(0)
        binding.spBrideNakshatra.setSelection(3) // Rohini default example
        binding.spBridePada.setSelection(1)

        val autoSuggestWatcher = { isGroom: Boolean ->
            object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val hint = GunaMilanEngine.suggestNakshatraFromName(s?.toString().orEmpty()) ?: return
                    if (isGroom) {
                        binding.spGroomNakshatra.setSelection(hint.first)
                        binding.spGroomPada.setSelection((hint.second - 1).coerceIn(0, 3))
                    } else {
                        binding.spBrideNakshatra.setSelection(hint.first)
                        binding.spBridePada.setSelection((hint.second - 1).coerceIn(0, 3))
                    }
                    performGunaMilan()
                }
            }
        }
        binding.etGroomName.addTextChangedListener(autoSuggestWatcher(true))
        binding.etBrideName.addTextChangedListener(autoSuggestWatcher(false))

        val reCalcListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                performGunaMilan()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.spGroomNakshatra.onItemSelectedListener = reCalcListener
        binding.spGroomPada.onItemSelectedListener = reCalcListener
        binding.spBrideNakshatra.onItemSelectedListener = reCalcListener
        binding.spBridePada.onItemSelectedListener = reCalcListener
    }

    private fun refreshGunaSpinners() {
        val gNakIdx = binding.spGroomNakshatra.selectedItemPosition.coerceIn(0, 26)
        val gPadaIdx = binding.spGroomPada.selectedItemPosition.coerceIn(0, 3)
        val bNakIdx = binding.spBrideNakshatra.selectedItemPosition.coerceIn(0, 26)
        val bPadaIdx = binding.spBridePada.selectedItemPosition.coerceIn(0, 3)

        val nakItems = (0 until 27).map { i ->
            if (currentIsNp) "${NepaliNumerals.toNepaliDigits(i + 1)}. ${GunaMilanEngine.NAKSHATRAS_NP[i]}"
            else "${i + 1}. ${GunaMilanEngine.NAKSHATRAS_EN[i]}"
        }
        val padaItems = (1..4).map { p ->
            if (currentIsNp) "चरण ${NepaliNumerals.toNepaliDigits(p)}" else "Pada $p"
        }

        val ctx = requireContext()
        binding.spGroomNakshatra.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, nakItems)
        binding.spBrideNakshatra.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, nakItems)
        binding.spGroomPada.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, padaItems)
        binding.spBridePada.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, padaItems)

        binding.spGroomNakshatra.setSelection(gNakIdx)
        binding.spGroomPada.setSelection(gPadaIdx)
        binding.spBrideNakshatra.setSelection(bNakIdx)
        binding.spBridePada.setSelection(bPadaIdx)
    }

    private fun performGunaMilan() {
        val gNak = binding.spGroomNakshatra.selectedItemPosition.coerceIn(0, 26)
        val gPada = binding.spGroomPada.selectedItemPosition.coerceIn(0, 3) + 1
        val bNak = binding.spBrideNakshatra.selectedItemPosition.coerceIn(0, 26)
        val bPada = binding.spBridePada.selectedItemPosition.coerceIn(0, 3) + 1

        val res = GunaMilanEngine.calculate(
            brideNakshatra = bNak,
            bridePada = bPada,
            groomNakshatra = gNak,
            groomPada = gPada
        )

        val isNp = currentIsNp
        val scoreFmt = if (res.totalScore % 1.0 == 0.0) res.totalScore.toInt().toString() else "%.1f".format(res.totalScore)
        binding.tvGunaTotalScore.text = if (isNp) {
            "${NepaliNumerals.toNepaliDigits(scoreFmt)} / ३६ गुण"
        } else {
            "$scoreFmt / 36 Points"
        }
        binding.tvGunaVerdict.text = if (isNp) res.verdictNp else res.verdictEn

        val gRashi = if (isNp) GunaMilanEngine.RASHIS_NP[res.groomRashiIndex] else GunaMilanEngine.RASHIS_EN[res.groomRashiIndex]
        val bRashi = if (isNp) GunaMilanEngine.RASHIS_NP[res.brideRashiIndex] else GunaMilanEngine.RASHIS_EN[res.brideRashiIndex]
        binding.tvGunaRashiPair.text = if (isNp) {
            "वर राशि: $gRashi  •  वधू राशि: $bRashi"
        } else {
            "Groom Rashi: $gRashi  •  Bride Rashi: $bRashi"
        }
        binding.tvGunaDoshaNote.text = if (isNp) res.mangalNoteNp else res.mangalNoteEn
        kootAdapter.submit(res.kootScores, isNp)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

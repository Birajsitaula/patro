package np.com.patro.offline.ui

import android.os.Bundle
import android.widget.GridLayout
import com.google.android.material.button.MaterialButton
import np.com.patro.offline.engine.GunaMilanEngine
import np.com.patro.offline.engine.TransitDetail
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import np.com.patro.offline.databinding.FragmentPanchangBinding
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.engine.PanchangEngine
import np.com.patro.offline.engine.RashifalEngine

class PanchangFragment : Fragment() {

    private var _binding: FragmentPanchangBinding? = null
    private val binding get() = _binding!!

    private lateinit var rashifalAdapter: RashifalAdapter

    private val host: PatroHost?
        get() = activity as? PatroHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPanchangBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rashifalAdapter = RashifalAdapter { item ->
            val state = host?.uiState?.value ?: return@RashifalAdapter
            val sel = state.selectedBsDate
            requireContext().showDetails(state.isNepali,
                title = { if (it) item.rashiNp else item.rashiEn },
                body = { np ->
                    val summary = if (np) item.summaryNp else item.summaryEn
                    val label = if (np) "अफलाइन चन्द्र गोचर" else "Offline Moon transit"
                    "$label • ${NepaliNumerals.formatBsDate(sel, np)}\n\n" +
                        TransitDetail.explain(item.chandraHouse, np) + "\n\n$summary"
                },
                actionLabel = { if (it) "सेयर" else "Share" }
            ) { host?.shareDayCard(sel, item.rashiIndex) }
        }
        binding.rvRashifal.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRashifal.adapter = rashifalAdapter

        binding.btnSharePanchang.setOnClickListener {
            val sel = host?.uiState?.value?.selectedBsDate ?: return@setOnClickListener
            host?.shareDayCard(sel, null)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                host?.uiState?.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun renderState(state: PatroUiState) {
        val isNp = state.isNepali
        val p = PanchangEngine.calculateForDate(state.selectedBsDate, state.city, isNp)
        val wd = if (isNp) NepaliNumerals.WEEKDAYS_NP[p.weekdayIndex] else NepaliNumerals.WEEKDAYS_EN[p.weekdayIndex]

        binding.tvPanchangHeading.text = if (isNp) {
            "दैनिक पञ्चाङ्ग • ${p.city.nameNp}"
        } else {
            "DAILY PANCHANG • ${p.city.nameEn}"
        }

        binding.tvPanchangDateHero.text = if (isNp) {
            "${NepaliNumerals.formatBsDate(p.bsDate, true)} ($wd)"
        } else {
            "${NepaliNumerals.formatBsDate(p.bsDate, false)} ($wd)"
        }

        binding.tvPanchangAdSub.text =
            "${NepaliNumerals.formatAdDate(p.adDate, false)} • ${if (isNp) "${p.lunarMonthNp} ${p.pakshaNp}" else "${p.lunarMonthEn} ${p.pakshaEn}"}"

        binding.btnSharePanchang.text = if (isNp) "कार्ड सेयर" else "Share Card"

        binding.tvPanchangDetails.text = if (isNp) {
            """
            • तिथि: ${p.tithiNameNp} (${p.tithiEndTime})
            • पक्ष / चन्द्रमास: ${p.pakshaNp} / ${p.lunarMonthNp}
            • नक्षत्र: ${p.nakshatraNameNp} — चरण ${NepaliNumerals.toNepaliDigits(p.nakshatraPada)} (${p.nakshatraEndTime})
            • योग: ${p.yogaNameNp}
            • करण: ${p.karanaNameNp}
            • चन्द्र राशि: ${p.chandraRashiNp}   |   सूर्य राशि: ${p.suryaRashiNp}
            • चन्द्र प्रकाश: ${NepaliNumerals.toNepaliDigits(p.moonIlluminationPercent)}%
            • सूर्योदय / सूर्यास्त: ${p.sunriseTime}  /  ${p.sunsetTime}
            """.trimIndent()
        } else {
            """
            • Tithi: ${p.tithiNameEn} (${p.tithiEndTime})
            • Paksha / Lunar Month: ${p.pakshaEn} / ${p.lunarMonthEn}
            • Nakshatra: ${p.nakshatraNameEn} — Pada ${p.nakshatraPada} (${p.nakshatraEndTime})
            • Yoga: ${p.yogaNameEn}
            • Karana: ${p.karanaNameEn}
            • Chandra Rashi: ${p.chandraRashiEn}   |   Surya Rashi: ${p.suryaRashiEn}
            • Moon Illumination: ${p.moonIlluminationPercent}%
            • Sunrise / Sunset: ${p.sunriseTime}  /  ${p.sunsetTime}
            """.trimIndent()
        }

        binding.tvMuhurtaTitle.text = if (isNp) "मुहूर्त तथा अशुभ योग" else "Auspicious Muhurta & Alerts"

        fun fmtWin(start: Int, end: Int): String =
            "${NepaliNumerals.formatTimeMinutes(start, isNp)} – ${NepaliNumerals.formatTimeMinutes(end, isNp)}"

        binding.tvMuhurtaBody.text = if (isNp) {
            """
            ✓ ब्रह्म मुहूर्त: ${fmtWin(p.brahmaMuhurta.startMinutes, p.brahmaMuhurta.endMinutes)}
            ✓ अभिजित मुहूर्त: ${fmtWin(p.abhijitMuhurta.startMinutes, p.abhijitMuhurta.endMinutes)}
            ✓ गोधूलि मुहूर्त: ${fmtWin(p.godhuliMuhurta.startMinutes, p.godhuliMuhurta.endMinutes)}
            ✕ राहु काल: ${fmtWin(p.rahuKaal.startMinutes, p.rahuKaal.endMinutes)}
            ✕ यमगण्ड / गुलिक: ${fmtWin(p.yamaganda.startMinutes, p.yamaganda.endMinutes)}  |  ${fmtWin(p.gulikaKaal.startMinutes, p.gulikaKaal.endMinutes)}
            • भद्रा स्थिति: ${if (p.isBhadraActive) p.bhadraWindow else "आज भद्रा छैन"}
            • पञ्चक स्थिति: ${if (p.isPanchakActive) p.panchakTypeNp else "आज पञ्चक छैन"}
            """.trimIndent()
        } else {
            """
            ✓ Brahma Muhurta: ${fmtWin(p.brahmaMuhurta.startMinutes, p.brahmaMuhurta.endMinutes)}
            ✓ Abhijit Muhurta: ${fmtWin(p.abhijitMuhurta.startMinutes, p.abhijitMuhurta.endMinutes)}
            ✓ Godhuli Muhurta: ${fmtWin(p.godhuliMuhurta.startMinutes, p.godhuliMuhurta.endMinutes)}
            ✕ Rahu Kaal: ${fmtWin(p.rahuKaal.startMinutes, p.rahuKaal.endMinutes)}
            ✕ Yamaganda / Gulika: ${fmtWin(p.yamaganda.startMinutes, p.yamaganda.endMinutes)}  |  ${fmtWin(p.gulikaKaal.startMinutes, p.gulikaKaal.endMinutes)}
            • Bhadra: ${if (p.isBhadraActive) p.bhadraWindow else "Clear today"}
            • Panchak: ${if (p.isPanchakActive) p.panchakTypeEn else "Clear today"}
            """.trimIndent()
        }

        binding.publishedTitle.text = if (isNp) "आजको राशिफल" else "Today's horoscope"
        binding.publishedSource.text = if (isNp) "हाम्रो पात्रो • नेपालीमा पढ्न राशि छान्नुहोस्"
            else "Hamro Patro • Choose a sign to read in Nepali"
        val signs = if (isNp) GunaMilanEngine.RASHIS_NP else GunaMilanEngine.RASHIS_EN
        binding.signLinks.removeAllViews()
        RashifalEngine.dailyLinks.forEachIndexed { index, url ->
            val button = MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = signs[index].substringAfter("(").removeSuffix(")")
                isAllCaps = false
                setPadding(4, paddingTop, 4, paddingBottom)
                setOnClickListener { it.openPublisher(url, isNp) }
            }
            binding.signLinks.addView(button, GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(6, 0, 6, 0)
            })
        }

        binding.tvRashifalSectionTitle.text = if (isNp) {
            "छानिएको दिनको चन्द्र गोचर • अफलाइन"
        } else {
            "Moon transit for selected date • Offline"
        }

        val rashifal = RashifalEngine.generateDailyRashifal(p)
        rashifalAdapter.submit(rashifal, isNp)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

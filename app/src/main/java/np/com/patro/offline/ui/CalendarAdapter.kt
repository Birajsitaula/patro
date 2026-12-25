package np.com.patro.offline.ui

import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import np.com.patro.offline.R
import np.com.patro.offline.databinding.ItemCalendarDayBinding
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.BsDate
import np.com.patro.offline.model.CalendarCell

class CalendarAdapter(
    private val onCellClicked: (BsDate) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    private var cells: List<CalendarCell> = emptyList()
    private var selectedDate: BsDate? = null
    private var isNepali: Boolean = true

    fun submitData(newCells: List<CalendarCell>, selected: BsDate, nepali: Boolean) {
        cells = newCells
        selectedDate = selected
        isNepali = nepali
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(cells[position])
    }

    override fun getItemCount(): Int = cells.size

    inner class DayViewHolder(
        private val binding: ItemCalendarDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private fun resolveAttrColor(attr: Int): Int {
            val tv = TypedValue()
            binding.root.context.theme.resolveAttribute(attr, tv, true)
            return tv.data
        }

        fun bind(cell: CalendarCell) {
            val isSelected = cell.bsDate == selectedDate
            binding.root.isSelected = isSelected
            binding.root.alpha = if (cell.inCurrentMonth) 1.0f else 0.38f

            binding.tvBsDay.text = if (isNepali) {
                NepaliNumerals.toNepaliDigits(cell.bsDate.day)
            } else {
                cell.bsDate.day.toString()
            }

            binding.tvAdDay.text = if (cell.adDate.day == 1) {
                "${NepaliNumerals.AD_MONTHS_SHORT_EN[cell.adDate.month - 1]} 1"
            } else {
                cell.adDate.day.toString()
            }

            binding.tvTithiShort.text = when {
                cell.isPurnima -> if (isNepali) "पूर्णिमा" else "Purnima"
                cell.isAunsi -> if (isNepali) "औंसी" else "Aunsi"
                cell.isEkadashi -> if (isNepali) "एकादशी" else "Ekadashi"
                else -> if (isNepali) cell.tithiShortNp else cell.tithiShortEn
            }

            val crimson = resolveAttrColor(R.attr.patroAccentCrimson)
            val gold = resolveAttrColor(R.attr.patroAccentGold)
            val teal = resolveAttrColor(R.attr.patroAccentTeal)
            val inkPrimary = resolveAttrColor(R.attr.patroInkPrimary)
            val inkSecondary = resolveAttrColor(R.attr.patroInkSecondary)

            val isRedDay = cell.isSaturday || cell.isPublicHoliday
            binding.tvBsDay.setTextColor(
                when {
                    isRedDay -> crimson
                    cell.isToday -> gold
                    else -> inkPrimary
                }
            )
            binding.tvTithiShort.setTextColor(
                when {
                    cell.isEkadashi || cell.isPurnima || cell.isAunsi -> gold
                    else -> inkSecondary
                }
            )

            // Marker dot for festival / holiday / personal event
            if (cell.hasPersonalEvent || cell.hasFestival || cell.isPublicHoliday) {
                binding.dotMarker.visibility = View.VISIBLE
                val dotDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(
                        when {
                            cell.hasPersonalEvent -> teal
                            cell.isPublicHoliday -> crimson
                            else -> gold
                        }
                    )
                }
                binding.dotMarker.background = dotDrawable
            } else {
                binding.dotMarker.visibility = View.INVISIBLE
            }

            // Accessibility content description for TalkBack & TV D-pad
            val wdName = if (isNepali) {
                NepaliNumerals.WEEKDAYS_NP[np.com.patro.offline.engine.BsCalendarEngine.weekdayIndex(cell.adDate)]
            } else {
                NepaliNumerals.WEEKDAYS_EN[np.com.patro.offline.engine.BsCalendarEngine.weekdayIndex(cell.adDate)]
            }
            val descTag = if (isNepali) cell.primaryTagNp else cell.primaryTagEn
            binding.root.contentDescription = buildString {
                append(NepaliNumerals.formatBsDate(cell.bsDate, isNepali))
                append(", ")
                append(wdName)
                if (!descTag.isNullOrBlank()) {
                    append(", ")
                    append(descTag)
                }
            }

            binding.root.setOnClickListener {
                onCellClicked(cell.bsDate)
            }
        }
    }
}

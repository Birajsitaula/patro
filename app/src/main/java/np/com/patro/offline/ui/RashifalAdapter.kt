package np.com.patro.offline.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import np.com.patro.offline.databinding.ItemRashifalBinding
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.RashifalItem

class RashifalAdapter(
    private val onItemClick: (RashifalItem) -> Unit
) : RecyclerView.Adapter<RashifalAdapter.RashiVH>() {

    private var items: List<RashifalItem> = emptyList()
    private var isNepali: Boolean = true

    fun submit(list: List<RashifalItem>, nepali: Boolean) {
        items = list
        isNepali = nepali
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RashiVH {
        val b = ItemRashifalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RashiVH(b)
    }

    override fun onBindViewHolder(holder: RashiVH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RashiVH(private val b: ItemRashifalBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: RashifalItem) {
            b.tvRashiName.text = if (isNepali) item.rashiNp else item.rashiEn
            b.tvRashiStars.text = "★".repeat(item.ratingStars) + "☆".repeat(5 - item.ratingStars)
            b.tvRashiSummary.text = if (isNepali) item.summaryNp else item.summaryEn
            b.tvTransit.text = if (isNepali) {
                "चन्द्रमा भाव ${NepaliNumerals.toNepaliDigits(item.chandraHouse)}  •  विस्तारमा पढ्नुहोस् ›"
            } else {
                "Moon in house ${item.chandraHouse}  •  Read details ›"
            }
            b.root.setOnClickListener { onItemClick(item) }
        }
    }
}

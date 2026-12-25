package np.com.patro.offline.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import np.com.patro.offline.databinding.ItemKootScoreBinding
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.KootScore

class KootScoreAdapter : RecyclerView.Adapter<KootScoreAdapter.KootVH>() {

    private var items: List<KootScore> = emptyList()
    private var isNepali: Boolean = true

    fun submit(scores: List<KootScore>, nepali: Boolean) {
        items = scores
        isNepali = nepali
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KootVH {
        val b = ItemKootScoreBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return KootVH(b)
    }

    override fun onBindViewHolder(holder: KootVH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class KootVH(private val b: ItemKootScoreBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: KootScore) {
            b.tvKootName.text = if (isNepali) item.nameNp else item.nameEn
            b.tvKootDetail.text = if (isNepali) item.detailNp else item.detailEn
            val obt = if (item.obtainedScore % 1.0 == 0.0) item.obtainedScore.toInt().toString() else "%.1f".format(item.obtainedScore)
            val max = item.maxScore.toInt().toString()
            b.tvKootScore.text = if (isNepali) {
                "${NepaliNumerals.toNepaliDigits(obt)} / ${NepaliNumerals.toNepaliDigits(max)}"
            } else {
                "$obt / $max"
            }
        }
    }
}

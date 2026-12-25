package np.com.patro.offline.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import np.com.patro.offline.databinding.ItemEventRowBinding
import np.com.patro.offline.model.PersonalEvent

class EventListAdapter(
    private val onRowClick: (EventRowUi) -> Unit,
    private val onDeleteClick: (PersonalEvent) -> Unit
) : RecyclerView.Adapter<EventListAdapter.EventVH>() {

    private var rows: List<EventRowUi> = emptyList()

    fun submit(newRows: List<EventRowUi>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventVH {
        val b = ItemEventRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return EventVH(b)
    }

    override fun onBindViewHolder(holder: EventVH, position: Int) {
        holder.bind(rows[position])
    }

    override fun getItemCount(): Int = rows.size

    inner class EventVH(private val b: ItemEventRowBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: EventRowUi) {
            b.tvEventBadgeDay.text = row.badgeDay
            b.tvEventBadgeMonth.text = row.badgeMonth
            b.tvEventTitle.text = row.title
            b.tvEventSubtitle.text = row.subtitle
            b.tvEventMeta.text = row.meta

            if (row.personalEvent != null) {
                b.btnEventDelete.visibility = View.VISIBLE
                b.btnEventDelete.setOnClickListener { onDeleteClick(row.personalEvent) }
            } else {
                b.btnEventDelete.visibility = View.GONE
            }
            b.root.setOnClickListener { onRowClick(row) }
        }
    }
}

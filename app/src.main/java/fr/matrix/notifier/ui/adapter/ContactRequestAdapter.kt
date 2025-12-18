package fr.matrix.notifier.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import fr.matrix.notifier.databinding.ItemContactRequestBinding
import org.matrix.android.sdk.api.session.room.model.RoomSummary

class ContactRequestAdapter(
    private val onAcceptClickListener: (RoomSummary) -> Unit,
    private val onRejectClickListener: (RoomSummary) -> Unit
) : RecyclerView.Adapter<ContactRequestAdapter.ContactRequestViewHolder>() {

    private val requests = mutableListOf<RoomSummary>()

    fun setRequests(newRequests: List<RoomSummary>) {
        requests.clear()
        requests.addAll(newRequests)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactRequestViewHolder {
        val binding = ItemContactRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ContactRequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContactRequestViewHolder, position: Int) {
        holder.bind(requests[position])
    }

    override fun getItemCount() = requests.size

    inner class ContactRequestViewHolder(private val binding: ItemContactRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(roomSummary: RoomSummary) {
            binding.requestSender.text = roomSummary.displayName
            binding.acceptRequest.setOnClickListener {
                onAcceptClickListener(roomSummary)
            }
            binding.rejectRequest.setOnClickListener {
                onRejectClickListener(roomSummary)
            }
        }
    }
}
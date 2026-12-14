package com.custom.odialer

import android.provider.CallLog
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.custom.odialer.databinding.ItemCallLogBinding
import com.custom.odialer.databinding.ItemContactBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallLogAdapter(
    private val onCallClick: (CallLogEntry) -> Unit,
    private val onDeleteClick: (CallLogEntry) -> Unit
) : RecyclerView.Adapter<CallLogAdapter.ViewHolder>() {

    private val items = mutableListOf<CallLogEntry>()
    private val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    fun submitList(newItems: List<CallLogEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemCallLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCallLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        val ctx = holder.itemView.context

        holder.binding.tvName.text = entry.cachedName?.takeIf { it.isNotBlank() } ?: entry.number
        val durationStr = if (entry.duration > 0) "${entry.duration}s" else "0s"
        holder.binding.tvDetails.text = "${entry.number} • ${dateFormat.format(Date(entry.date))} • $durationStr"

        val (iconRes, tintRes) = when (entry.type) {
            CallLog.Calls.INCOMING_TYPE -> Pair(R.drawable.ic_call_incoming, R.color.odialer_green)
            CallLog.Calls.OUTGOING_TYPE -> Pair(R.drawable.ic_call_outgoing, R.color.odialer_blue)
            CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Pair(R.drawable.ic_call_missed, R.color.odialer_red)
            else -> Pair(R.drawable.ic_call, R.color.odialer_subtext)
        }
        holder.binding.ivCallType.setImageResource(iconRes)
        holder.binding.ivCallType.setColorFilter(ContextCompat.getColor(ctx, tintRes))

        holder.binding.root.setOnClickListener { onCallClick(entry) }
        holder.binding.btnDeleteSingle.setOnClickListener { onDeleteClick(entry) }
    }

    override fun getItemCount(): Int = items.size
}

class ContactAdapter(
    private val onCallClick: (ContactEntry) -> Unit
) : RecyclerView.Adapter<ContactAdapter.ViewHolder>() {

    private val items = mutableListOf<ContactEntry>()

    fun submitList(newItems: List<ContactEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemContactBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = items[position]
        holder.binding.tvContactName.text = contact.name
        holder.binding.tvContactNumber.text = contact.number
        holder.binding.tvAvatar.text = contact.name.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
        holder.binding.root.setOnClickListener { onCallClick(contact) }
    }

    override fun getItemCount(): Int = items.size
}

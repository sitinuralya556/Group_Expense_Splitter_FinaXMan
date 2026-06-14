package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.databinding.ItemNotificationBinding
import com.example.finaxman.data.entity.Notification

class NotificationAdapter(
    private val list: List<Notification>
) : RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val notif = list[position]

        holder.binding.tvMessage.text = notif.message

        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
        val formattedTime = sdf.format(java.util.Date(notif.created_at))

        holder.binding.tvTime.text = formattedTime

        holder.binding.dotUnread.visibility =
            if (!notif.is_read) android.view.View.VISIBLE
            else android.view.View.INVISIBLE
    }

    fun getItemAtPosition(position: Int): Notification {
        return list[position]
    }
}

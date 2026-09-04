package com.example.socialapp.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.data.Notification
import com.example.socialapp.databinding.NotificationItemBinding

class NotificationAdapter(val notification: List<Notification>) :
    RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    inner class NotificationViewHolder(val binding: NotificationItemBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): NotificationViewHolder {
        val view =
            NotificationItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: NotificationViewHolder,
        position: Int
    ) {
        val eachNotificationDocument = notification[position]
        val notificationText = holder.binding.tvNotificationText
        val timestamp = holder.binding.tvTime




        val nameOfUserThatFollowed = eachNotificationDocument.nameOfUser

        notificationText.text = "$nameOfUserThatFollowed started following you"

    }

    override fun getItemCount(): Int {
        return notification.size
    }
}
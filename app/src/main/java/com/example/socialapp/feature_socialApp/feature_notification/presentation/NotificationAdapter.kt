package com.example.socialapp.feature_socialApp.feature_notification.presentation

import android.text.format.DateUtils
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.NotificationItemBinding
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType

class NotificationAdapter(
    private val onNotificationClick: (NotificationItem) -> Unit
) : ListAdapter<NotificationItem, NotificationAdapter.NotificationViewHolder>(diffCallback) {

    class NotificationViewHolder(val binding: NotificationItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        // Exposed so the swipe helper can move/fade these (Step 3)
        val foregroundView: View get() = binding.notificationForeground
        val deleteBackground: View get() = binding.deleteBackground
        val deleteIconStart: View get() = binding.deleteIconStart
        val deleteIconEnd: View get() = binding.deleteIconEnd

        fun bind(item: NotificationItem, onClick: (NotificationItem) -> Unit) {
            val context = binding.root.context

            binding.unreadDot.isInvisible = item.isRead


            binding.tvActorName.text = item.actorName

            binding.tvNotificationMessage.setText(
                when (item.type) {
                    NotificationType.FOLLOW -> R.string.notification_followed_you
                    NotificationType.LIKE -> R.string.notification_liked_post
                    NotificationType.COMMENT -> R.string.notification_commented_post
                    NotificationType.REPLY -> R.string.notification_replied_comment
                }
            )

            binding.tvNotificationTime.text = DateUtils.getRelativeTimeSpanString(
                item.timestamp,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            )

            Glide.with(context)
                .load(item.actorProfileImage)
                .circleCrop()
                .into(binding.ivActorProfile)

            // Post preview is optional
            if (item.postPreviewImage != null) {
                binding.cardPostPreview.visibility = View.VISIBLE
                Glide.with(context)
                    .load(item.postPreviewImage)
                    .into(binding.ivPostPreview)
            } else {
                binding.cardPostPreview.visibility = View.GONE
            }

            binding.notificationForeground.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = NotificationItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(getItem(position), onNotificationClick)
    }

    companion object {
        val diffCallback = object : DiffUtil.ItemCallback<NotificationItem>() {
            override fun areItemsTheSame(old: NotificationItem, new: NotificationItem) =
                old.id == new.id

            override fun areContentsTheSame(old: NotificationItem, new: NotificationItem) =
                old == new
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_conversations.presentation

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.ConversationItemBinding
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConversationAdapter( private val onClickConversationItem : (Conversation) -> Unit) :
    ListAdapter<Conversation, ConversationAdapter.ConversationItemViewHolder>(diffUtilCallback) {

    inner class ConversationItemViewHolder(val binding: ConversationItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(conversation: Conversation) {
            // 1. Bind the username
            binding.tvTextUser.text = conversation.userName

            // 2. Bind the latest message
            binding.tvLastMessage.text = conversation.lastMessage

            // 3. Bind the timestamp
            binding.tvTextTime.text = if (conversation.textTime > 0L) {
                SimpleDateFormat(
                    "h:mm a",
                    Locale.getDefault()
                ).format(Date(conversation.textTime))
            } else {
                ""
            }

            // 4. Bind the unread message count
            if (conversation.unReadMessagesCount > 0) {
                binding.tvUnreadMessagesCount.visibility = View.VISIBLE
                binding.tvUnreadMessagesCount.text =
                    if (conversation.unReadMessagesCount > 99) {
                        "99+"
                    } else {
                        conversation.unReadMessagesCount.toString()
                    }
            } else {
                binding.tvUnreadMessagesCount.visibility = View.GONE
            }

            // 5. Bind the profile picture
            Glide.with(binding.imProfilePic)
                .load(conversation.imagePicUrl)
                .placeholder(R.drawable.ic_placeholder)
                .circleCrop()
                .into(binding.imProfilePic)

            // 6. clicking the onversation Item

            binding.conversationItem.setOnClickListener {
                onClickConversationItem(conversation)
            }

        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ConversationItemViewHolder {
        val binding = ConversationItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ConversationItemViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ConversationItemViewHolder,
        position: Int
    ) {
        val conversation = getItem(position)
        holder.bind(conversation)
    }

    companion object {

        private val diffUtilCallback = object : DiffUtil.ItemCallback<Conversation>() {
            override fun areItemsTheSame(
                oldItem: Conversation,
                newItem: Conversation
            ): Boolean {
                return oldItem.conversationId == newItem.conversationId
            }

            override fun areContentsTheSame(
                oldItem: Conversation,
                newItem: Conversation
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}
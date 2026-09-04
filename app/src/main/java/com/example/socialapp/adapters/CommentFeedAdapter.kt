package com.example.socialapp.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.databinding.CommentItemFeedBinding
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel

//The type argument provided to the List include the item type(CommentModel) and the viewHolder type()
// so it an know what type of item it is comparing and what type of viewHolder it is working with

class CommentFeedAdapter :
    ListAdapter<CommentModel, CommentFeedAdapter.ChatItemViewHolder>(diffUtil) {
    inner class ChatItemViewHolder(val binding: CommentItemFeedBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(commentItem : CommentModel){
            binding.tvUsername.text = commentItem.name
            binding.tvUserTitle.text = commentItem.jobDescription
            val time = commentItem.timestamp?.toDate()?.time ?: 0L
            binding.tvTimestamp.text = formatTimestamp(time)
            Glide.with(binding.root).load(commentItem.imageProfilePic).into(binding.ivProfileImage)
            binding.tvLikeCount.text = commentItem.likeCount.toString()
            binding.tvComment.text = commentItem.commentText

        }

        //Used for formatting the time a comment was posted into format like 2h, 1h, 30 s, e.t.c
        fun formatTimestamp(timestamp: Long): String {
            val currentTime = System.currentTimeMillis()

            val difference = currentTime - timestamp

            val seconds = difference / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24

            return when {
                seconds < 60 -> "${seconds}s"
                minutes < 60 -> "${minutes}m"
                hours < 24 -> "${hours}hr"
                else -> "${days}d"
            }
        }
    }


    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ChatItemViewHolder {
        val itemBinding = CommentItemFeedBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        ) // reference to all the views
        return ChatItemViewHolder(itemBinding)
    }

    override fun onBindViewHolder(
        holder: ChatItemViewHolder,
        position: Int
    ) {
        val commentItem = getItem(position)
        holder.bind(commentItem)
    }

    companion object {
        val diffUtil = object : DiffUtil.ItemCallback<CommentModel>() {
            override fun areItemsTheSame(
                oldItem: CommentModel,
                newItem: CommentModel
            ): Boolean {
                return oldItem.commentId == newItem.commentId
            }

            override fun areContentsTheSame(
                oldItem: CommentModel,
                newItem: CommentModel
            ): Boolean {
                return oldItem == newItem
            }
        }

    }
}
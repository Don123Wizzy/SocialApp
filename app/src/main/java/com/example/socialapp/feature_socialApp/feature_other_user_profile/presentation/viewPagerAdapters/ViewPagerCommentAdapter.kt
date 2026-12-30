package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerAdapters

import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.databinding.FragmentViewPagerCommentItemViewHolderBinding
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel

class ViewPagerCommentAdapter :
    ListAdapter<CommentModel, ViewPagerCommentAdapter.ViewPagerCommentItemViewHolder>(diffUtil) {

    inner class ViewPagerCommentItemViewHolder(private val binding: FragmentViewPagerCommentItemViewHolderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(commentModel: CommentModel) {

            val userName = commentModel.name
            val text = "$userName commented on a post"
            val spannable = SpannableString(text)
            spannable.setSpan(
                StyleSpan(android.graphics.Typeface.BOLD),
                0, text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            binding.tvCommentInfo.text = spannable
            binding.tvCommentContent.text = commentModel.commentText
            val time = commentModel.timestamp?.toDate()?.time ?: 0L
            binding.tvCommentTimestamp.text = formatTimestamp(time)

        }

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
    ): ViewPagerCommentItemViewHolder {
        val view = FragmentViewPagerCommentItemViewHolderBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewPagerCommentItemViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ViewPagerCommentItemViewHolder,
        position: Int
    ) {
        val otherUserComment = getItem(position)
        holder.bind(otherUserComment)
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
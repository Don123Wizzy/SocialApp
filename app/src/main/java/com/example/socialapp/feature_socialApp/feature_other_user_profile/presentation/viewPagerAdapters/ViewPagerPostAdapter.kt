package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerAdapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.data.Post
import com.example.socialapp.databinding.HomeFragmentFeedBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ViewPagerPostAdapter(
    private val onLikeClick: (Post) -> Unit,

    private val onCommentClick: (Post) -> Unit,

    private val onShareClick: (Post) -> Unit,

    private val onProfileClick: (Post) -> Unit,

    private val onReadMoreClick: (Post) -> Unit,

    private val onFollowClick: (Post) -> Unit
) : ListAdapter<Post, ViewPagerPostAdapter.ViewPagerPostItemViewHolder>(diffCallback) {
    inner class ViewPagerPostItemViewHolder(val binding: HomeFragmentFeedBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(post: Post) {

            // =========================
            // BIND POST / USER DATA
            // =========================
            binding.tvContentProfileName.text = post.name
            Glide
                .with(binding.root)
                .load(post.profileImagePic)
                .placeholder(R.drawable.ic_placeholder)
                .into(binding.imContentProfilePic)

            // =========================
            // USER CONTENT
            // =========================

            binding.tvContentContent.text = post.content


            // =========================
            // POST IMAGE
            // =========================
            if (!post.imagePostList.isNullOrEmpty()) {
                post.imagePostList?.firstOrNull()?.let { image ->
                    Glide.with(binding.root).load(image).into(binding.ImContentDisplay)
                }
                binding.ImContentDisplay.visibility = View.VISIBLE
            } else {
                binding.ImContentDisplay.visibility = View.INVISIBLE
            }


            // =========================
            // TIMESTAMP
            // =========================
            val formatter = SimpleDateFormat(
                "dd MM yyyy, h: mm a",
                Locale.getDefault()
            )
            binding.tvTimeStamp.text = formatter.format(Date(post.timestamp))


            // =========================
            // LIKE STATE
            // =========================
            if (post.liked) binding.ibLikeButton.setImageResource(R.drawable.ic_thumb_up_filledblue) else binding.ibLikeButton.setImageResource(
                R.drawable.like_button
            )
            binding.tvLikeCount.text = post.likeCount.toString()


            // =========================
            // COMMENT STATE
            // =========================
            binding.tvNoOfComment.text =
                "${post.commentCount} ${if (post.commentCount == 1) "Comment" else "Comments"}"


            // =========================
            // FOLLOW STATE
            // =========================
            binding.btnFollow.text = if (post.isFollowing) "Following" else "Follow"

            // =========================
            // CLICK LISTENERS
            // =========================
            binding.btnFollow.setOnClickListener {
                onFollowClick(post)
            }

            binding.ibLikeButton.setOnClickListener {
                onLikeClick(post)
            }

            binding.ibCommentButton.setOnClickListener {
                onCommentClick(post)
            }

            binding.imContentProfilePic.setOnClickListener {
                onProfileClick(post)
            }


        }

    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewPagerPostItemViewHolder {
        val view =
            HomeFragmentFeedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewPagerPostItemViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ViewPagerPostItemViewHolder,
        position: Int
    ) {
        val otherUserPost = getItem(position)
        holder.bind(otherUserPost)

    }

    companion object {
        val diffCallback = object : DiffUtil.ItemCallback<Post>() {
            override fun areItemsTheSame(
                oldItem: Post,
                newItem: Post
            ): Boolean {
                return oldItem.documentId == newItem.documentId
            }

            override fun areContentsTheSame(
                oldItem: Post,
                newItem: Post
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
}
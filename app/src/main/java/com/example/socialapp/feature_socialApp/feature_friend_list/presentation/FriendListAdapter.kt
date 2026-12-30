package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.FriendListItemBinding
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendUser

class FriendListAdapter(
    private val onUserClick: (FriendUser) -> Unit,
    private val onFollowButtonClick: (FriendUser) -> Unit   // the screen decides follow or unfollow
) : ListAdapter<FriendUser, FriendListAdapter.FriendViewHolder>(diffCallback) {

    // Users whose follow/unfollow is running. Setting it refreshes only the buttons,
    // so photos and names don't reload.
    var followLoadingIds: Set<String> = emptySet()
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount, PAYLOAD_FOLLOW)
        }

    inner class FriendViewHolder(val binding: FriendListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: FriendUser) {
            binding.tvFriendName.text = user.name
            binding.tvFriendJobTitle.text = user.jobTitle
            binding.tvFriendJobTitle.isVisible = user.jobTitle.isNotBlank()

            Glide.with(binding.root)
                .load(user.profileImage)
                .placeholder(R.drawable.ic_placeholder)
                .error(R.drawable.ic_placeholder)
                .into(binding.ivFriendProfile)

            binding.friendItem.setOnClickListener { onUserClick(user) }
            bindFollowButton(user)
        }

        // Separate from bind() so a loading change can update just the button
        fun bindFollowButton(user: FriendUser) {
            val loading = user.userId in followLoadingIds
            binding.followButton.text = when {
                loading -> ""   // the spinner takes its place; minWidth keeps the size
                user.isFollowing -> binding.root.context.getString(R.string.friend_following)
                else -> binding.root.context.getString(R.string.friend_follow)
            }
            binding.followButton.isEnabled = !loading
            binding.followProgressBar.isVisible = loading
            binding.followButton.setOnClickListener { onFollowButtonClick(user) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendViewHolder {
        val binding = FriendListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FriendViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FriendViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // A payload means "only the follow button changed"
    override fun onBindViewHolder(
        holder: FriendViewHolder, position: Int, payloads: MutableList<Any>
    ) {
        if (payloads.contains(PAYLOAD_FOLLOW)) holder.bindFollowButton(getItem(position))
        else super.onBindViewHolder(holder, position, payloads)
    }

    companion object {
        private const val PAYLOAD_FOLLOW = "follow"

        val diffCallback = object : DiffUtil.ItemCallback<FriendUser>() {
            override fun areItemsTheSame(old: FriendUser, new: FriendUser) = old.userId == new.userId
            override fun areContentsTheSame(old: FriendUser, new: FriendUser) = old == new
        }
    }
}
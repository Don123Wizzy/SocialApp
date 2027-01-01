package com.example.socialapp.feature_socialApp.feature_block.presentation


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.FriendListItemBinding
import com.example.socialapp.feature_socialApp.feature_block.domain.model.BlockedUser

data class BlockedUserRow(val user: BlockedUser, val isUnblocking: Boolean)

class BlockedUsersAdapter(
    private val onUnblockClick: (String) -> Unit
) : ListAdapter<BlockedUserRow, BlockedUsersAdapter.RowViewHolder>(diffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = RowViewHolder(
        FriendListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) = holder.bind(getItem(position))

    inner class RowViewHolder(
        private val binding: FriendListItemBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: BlockedUserRow) {
            val context = binding.root.context
            binding.tvFriendName.text = row.user.name ?: context.getString(R.string.chat_deleted_user)
            binding.tvFriendJobTitle.isVisible = false

            Glide.with(binding.root)
                .load(row.user.profileImage)
                .placeholder(R.drawable.ic_placeholder)
                .error(R.drawable.ic_placeholder)
                .into(binding.ivFriendProfile)

            binding.followButton.text =
                if (row.isUnblocking) "" else context.getString(R.string.unblock_user)
            binding.followButton.isEnabled = !row.isUnblocking
            binding.followProgressBar.isVisible = row.isUnblocking
            binding.followButton.setOnClickListener { onUnblockClick(row.user.userId) }
        }
    }

    companion object {
        val diffCallback = object : DiffUtil.ItemCallback<BlockedUserRow>() {
            override fun areItemsTheSame(old: BlockedUserRow, new: BlockedUserRow) =
                old.user.userId == new.user.userId

            override fun areContentsTheSame(old: BlockedUserRow, new: BlockedUserRow) = old == new
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_discover_users.presentation

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.data.Users
import com.example.socialapp.databinding.DiscoveryScreenFeedBinding
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser


class DiscoveryScreenAdapter(
    private val onFollowClick : (DiscoverUser) -> Unit,
    private val onDiscoveryUserClick : (DiscoverUser) -> Unit
) :
    ListAdapter<DiscoverUser, DiscoveryScreenAdapter.DiscoveryScreenViewHolder>(diffCallback) {


    inner class DiscoveryScreenViewHolder(val binding: DiscoveryScreenFeedBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(discoverUser: DiscoverUser){
            binding.nameTextView.text = discoverUser.name
            Glide.with(binding.root)
                .load(discoverUser.profileImage)
                .into(binding.profileImage)

            binding.jobTitleTextView.text = discoverUser.jobTitle
            binding.interestsTextView.text =
                discoverUser.sharedInterests.joinToString(" • ") { interest ->
                    interest.name.lowercase().replaceFirstChar { it.uppercase() }
                } //to make the discoverUser.sharedInterests( a List )
                  // Look like this (Technology • Football • Music)
            binding.DiscoverUserItem.setOnClickListener {

            }


            binding.followButton.setOnClickListener {
                onFollowClick(discoverUser)
            }


            binding.followButton.isEnabled = !discoverUser.isFollowingLoading
            binding.followButton.text = if (discoverUser.isFollowing) "Following" else "Follow"
            binding.followProgressBar.visibility =
                if (discoverUser.isFollowingLoading) View.VISIBLE else View.GONE

            binding.DiscoverUserItem.setOnClickListener {
                onDiscoveryUserClick(discoverUser)
            }

        }

    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): DiscoveryScreenViewHolder {
        val binding = DiscoveryScreenFeedBinding.inflate(LayoutInflater.from(parent.context), parent, false )
        return DiscoveryScreenViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: DiscoveryScreenViewHolder,
        position: Int
    ) {
        val discoverUser = getItem(position)

        holder.bind(discoverUser)
    }





    companion object {
        val diffCallback = object : DiffUtil.ItemCallback<DiscoverUser>() {
            override fun areItemsTheSame(
                oldItem: DiscoverUser,
                newItem: DiscoverUser
            ): Boolean {
                return oldItem.userId == newItem.userId
            }

            override fun areContentsTheSame(
                oldItem: DiscoverUser,
                newItem: DiscoverUser
            ): Boolean {
                return oldItem == newItem
            }
        }

    }

}
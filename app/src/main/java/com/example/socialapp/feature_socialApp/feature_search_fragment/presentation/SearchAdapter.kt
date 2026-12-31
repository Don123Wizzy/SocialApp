package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.R
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.data.Users
import com.example.socialapp.databinding.SearchUserItemBinding

class SearchAdapter(
    private val onClickSearchedUser : (Users) -> Unit
) : ListAdapter<Users, SearchAdapter.SearchItemViewHolder>(diffUtil) {
    inner class SearchItemViewHolder(private val binding: SearchUserItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(users: Users) {
            binding.tvName.text = users.name
            Glide.with(binding.root).load(users.userProfileImage).into(binding.ivProfileImage)

            binding.itemUser.setOnClickListener {
                onClickSearchedUser(users)
            }
        }


    }




    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SearchItemViewHolder {
        val view = SearchUserItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SearchItemViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: SearchItemViewHolder,
        position: Int
    ) {
        //[Williams Ajewole, Williams Davidson, Williams Johnson]
        // Say the above was received actually it is a data lass Users document but for example
        // Williams Ajewole -> position is 0
        // getItem(0) -> give Williams Ajewole

        val userDocument = getItem(position)
        holder.bind(userDocument)
    }


    companion object {

        val diffUtil = object : DiffUtil.ItemCallback<Users>() {
            override fun areItemsTheSame(oldItem: Users, newItem: Users): Boolean {
                return oldItem.userId == newItem.userId
            }

            override fun areContentsTheSame(
                oldItem: Users,
                newItem: Users
            ): Boolean {
                return oldItem == newItem
            }
        }
    }


}
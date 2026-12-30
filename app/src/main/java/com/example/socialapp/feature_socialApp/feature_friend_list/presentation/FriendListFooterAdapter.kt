package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.databinding.FriendListFooterBinding

// Shows one "See more" row below the list, or nothing. Joined to the main adapter with ConcatAdapter.
class FriendListFooterAdapter(
    private val onSeeMoreClick: () -> Unit
) : RecyclerView.Adapter<FriendListFooterAdapter.FooterViewHolder>() {

    private var visible = false
    private var loading = false

    // visible = tab has more pages; loading = the next page is being fetched
    fun update(visible: Boolean, loading: Boolean) {
        val wasVisible = this.visible
        this.visible = visible
        this.loading = loading
        when {
            !wasVisible && visible -> notifyItemInserted(0)
            wasVisible && !visible -> notifyItemRemoved(0)
            visible -> notifyItemChanged(0)
        }
    }

    inner class FooterViewHolder(val binding: FriendListFooterBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind() {
            binding.seeMoreButton.isInvisible = loading   // keeps the row height while loading
            binding.seeMoreProgressBar.isVisible = loading
            binding.seeMoreButton.setOnClickListener { onSeeMoreClick() }
        }
    }

    override fun getItemCount() = if (visible) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FooterViewHolder {
        val binding = FriendListFooterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FooterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FooterViewHolder, position: Int) = holder.bind()
}
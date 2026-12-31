package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.R
import com.example.socialapp.databinding.ItemFeedFooterBinding

// One row under the last post. It exists only when there are no more posts to load.
class FeedFooterAdapter(
    private val onSeeNewPosts: () -> Unit
) : RecyclerView.Adapter<FeedFooterAdapter.FooterViewHolder>() {

    private var isShown = false
    private var isChecking = false

    fun update(show: Boolean, checking: Boolean) {
        val checkingChanged = checking != isChecking
        isChecking = checking

        if (show != isShown) {
            isShown = show
            if (show) notifyItemInserted(0) else notifyItemRemoved(0)
        } else if (show && checkingChanged) {
            notifyItemChanged(0)
        }
    }

    override fun getItemCount() = if (isShown) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = FooterViewHolder(
        ItemFeedFooterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: FooterViewHolder, position: Int) = holder.bind()

    inner class FooterViewHolder(
        private val binding: ItemFeedFooterBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind() {
            binding.btnSeeNewPosts.isEnabled = !isChecking
            binding.btnSeeNewPosts.setText(
                if (isChecking) R.string.feed_end_checking else R.string.feed_end_button
            )
            binding.btnSeeNewPosts.setOnClickListener { onSeeNewPosts() }
        }
    }
}
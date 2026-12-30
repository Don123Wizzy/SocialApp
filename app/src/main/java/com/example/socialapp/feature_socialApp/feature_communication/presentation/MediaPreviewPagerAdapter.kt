package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.databinding.ItemMediaPreviewPageBinding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem


// THIS ADAPTER IS USED FOR THE PREVIEW OF IMAGES AND VIDEOS THE USER SELECTED
class MediaPreviewPagerAdapter :
    ListAdapter<LocalMediaItem, MediaPreviewPagerAdapter.PageViewHolder>(DIFF_CALLBACK) {

    class PageViewHolder(
        private val binding: ItemMediaPreviewPageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LocalMediaItem) {
            // Glide can also load a thumbnail frame from a video URI
            Glide.with(binding.mediaPreview.context)
                .load(item.uri)
                .into(binding.mediaPreview)

            binding.videoPlayIcon.visibility =
                if (item.type == MediaType.VIDEO) View.VISIBLE else View.GONE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val binding = ItemMediaPreviewPageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<LocalMediaItem>() {
            override fun areItemsTheSame(old: LocalMediaItem, new: LocalMediaItem) =
                old.uri == new.uri

            override fun areContentsTheSame(old: LocalMediaItem, new: LocalMediaItem) =
                old == new
        }
    }
}
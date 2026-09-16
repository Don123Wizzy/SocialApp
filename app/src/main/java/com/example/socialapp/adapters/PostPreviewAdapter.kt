package com.example.socialapp.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.data.PostImage
import com.example.socialapp.databinding.ItemPostImageBinding

class PostPreviewAdapter :
    ListAdapter<PostImage, PostPreviewAdapter.ViewHolder>(DiffCallback()) {

    class ViewHolder(val binding: ItemPostImageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(postImage : PostImage) {

            Glide.with(binding.root)
                .load(postImage.url)
                .into(binding.imImageVisualPreview)

        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPostImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val postImage = getItem(position)    // ✅ No need for your own list
        // using glide here because setImageUri() only works for Uri and not cloudinaryUrl
        holder.bind(postImage)
    }

    class DiffCallback : DiffUtil.ItemCallback<PostImage>() {
        override fun areItemsTheSame(oldItem: PostImage, newItem: PostImage): Boolean {
            // Compare the actual content (Uri string)
            return oldItem.url == newItem.url
        }

        override fun areContentsTheSame(oldItem: PostImage, newItem: PostImage): Boolean {
            return oldItem == newItem
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.socialapp.data.PostImage
import com.example.socialapp.databinding.ItemHomeFragmentImageBinding

class PostImageAdapter :
    ListAdapter<PostImage, PostImageAdapter.ItemHomeFragmentImage>(diffCallback) {

    class ItemHomeFragmentImage(
        val binding: ItemHomeFragmentImageBinding
    ) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(postImage: PostImage) {
            Glide.with(binding.imPostImage)
                .load(postImage.url)
                .into(binding.imPostImage)


        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ItemHomeFragmentImage {
        val binding =
            ItemHomeFragmentImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ItemHomeFragmentImage(binding)
    }

    override fun onBindViewHolder(
        holder: ItemHomeFragmentImage,
        position: Int
    ) {
        val imageItem = getItem(position)
        holder.bind(imageItem)
    }

    companion object {
        val diffCallback = object : DiffUtil.ItemCallback<PostImage>() {
            override fun areItemsTheSame(
                oldItem: PostImage,
                newItem: PostImage
            ): Boolean {
                return oldItem.url == newItem.url
            }

            override fun areContentsTheSame(
                oldItem: PostImage,
                newItem: PostImage
            ): Boolean {
                return oldItem == newItem
            }
        }
    }

}
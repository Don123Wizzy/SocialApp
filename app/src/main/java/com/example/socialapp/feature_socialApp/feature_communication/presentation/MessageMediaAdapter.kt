package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.graphics.drawable.ColorDrawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.databinding.ItemMessageMediaBinding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaDisplayItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadState
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.buildMediaDisplayItems

class MessageMediaAdapter(
    private val onMediaClick: (position: Int) -> Unit,
    private val onMediaLongClick: () -> Unit
) : ListAdapter<MediaDisplayItem, MessageMediaAdapter.MediaViewHolder>(DIFF_CALLBACK) {

    private var totalCount = 0

    /** Use this instead of submitList(): it caps tiles at 4 and remembers the real total for "+N". */
    fun submitMedia(
        remoteItems: List<MediaItem> = emptyList(),
        uploadItems: List<MediaUploadItem> = emptyList()
    ) {
        // ↓ these 3 lines replace the old val total + the whole mapNotNull block
        val allItems = buildMediaDisplayItems(remoteItems, uploadItems)
        val total = allItems.size
        val displayItems = allItems.take(MAX_VISIBLE)

        // ↓ these lines were already below the block. Keep them exactly as they are.
        val layoutChanged = displayItems.size != currentList.size || total != totalCount
        totalCount = total

        submitList(displayItems) {
            if (layoutChanged) notifyItemRangeChanged(0, itemCount)
        }
    }
    // GridLayoutManager: how many of the 2 columns this tile takes.
    fun spanSizeAt(position: Int): Int = when {
        itemCount == 1 -> 2
        itemCount == 3 && position == 0 -> 2
        else -> 1
    }

    private fun tileHeightDp(position: Int): Int = when {
        itemCount == 1 -> 240
        itemCount == 2 -> 160
        itemCount == 3 && position == 0 -> 160
        else -> 120
    }

    inner class MediaViewHolder(
        private val binding: ItemMessageMediaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                Log.d("MediaTap", "1. tile clicked, position=$bindingAdapterPosition")
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) onMediaClick(position)
            }
            // A clickable tile swallows long-presses, so forward them to the bubble
            // or the reaction/edit/delete menu would stop working on media.
            binding.root.setOnLongClickListener {
                onMediaLongClick()
                true
            }
        }

        fun bind(item: MediaDisplayItem, position: Int) {
            bindSize(position)
            bindThumbnail(item)
            binding.videoPlayIcon.visibility =
                if (item.type == MediaType.VIDEO) View.VISIBLE else View.GONE
            bindUploadState(item.uploadState)
            bindOverflow(position)
        }

        private fun bindSize(position: Int) {
            val density = binding.root.resources.displayMetrics.density
            binding.root.layoutParams = binding.root.layoutParams.apply {
                height = (tileHeightDp(position) * density).toInt()
            }
        }

        private fun bindThumbnail(item: MediaDisplayItem) {
            val glide = Glide.with(binding.mediaThumbnail.context)
            val remoteThumbnail = item.remoteThumbnailUrl()

            // Prefer the local file (instant, no network, no flicker on switch).
            // If it can no longer be read, fall back to the remote copy.
            glide.load(item.localUri ?: remoteThumbnail)
                .placeholder(ColorDrawable(0x22000000))
                .error(
                    if (item.localUri != null && remoteThumbnail != null) {
                        glide.load(remoteThumbnail)
                    } else {
                        null
                    }
                )
                .centerCrop()
                .into(binding.mediaThumbnail)
        }

        private fun bindUploadState(state: MediaUploadState) {
            val progress = binding.mediaUploadProgress
            val status = binding.mediaUploadStatus

            when (state) {
                MediaUploadState.NONE -> {
                    progress.visibility = View.GONE
                    status.visibility = View.GONE
                }

                MediaUploadState.UPLOADING -> {
                    progress.visibility = View.VISIBLE
                    status.visibility = View.GONE
                }

                MediaUploadState.COMPLETED -> {
                    progress.visibility = View.GONE
                    status.visibility = View.VISIBLE
                    status.text = "✓"
                    status.contentDescription = "Upload completed"
                }

                MediaUploadState.FAILED -> {
                    progress.visibility = View.GONE
                    status.visibility = View.VISIBLE
                    status.text = "!"
                    status.contentDescription = "Upload failed"
                }
            }
        }

        private fun bindOverflow(position: Int) {
            val overflow = totalCount - MAX_VISIBLE

            if (position == MAX_VISIBLE - 1 && overflow > 0) {
                binding.overflowCount.text = "+$overflow"
                binding.overflowCount.visibility = View.VISIBLE
            } else {
                binding.overflowCount.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaViewHolder =
        MediaViewHolder(
            ItemMessageMediaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

    override fun onBindViewHolder(holder: MediaViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    companion object {
        private const val MAX_VISIBLE = 4

        /**
         * Glide cannot decode a remote .mp4 as an image. Cloudinary returns a
         * poster frame when a video URL's extension is changed to .jpg, so
         * remote videos now get a real thumbnail.
         */
        private fun MediaDisplayItem.remoteThumbnailUrl(): String? {
            val url = remoteUrl ?: return null
            return if (type == MediaType.VIDEO) url.substringBeforeLast('.') + ".jpg" else url
        }

        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MediaDisplayItem>() {
            // Identity = tile position, so a tile rebinds in place when its
            // content (state, remote URL) changes instead of being replaced.
            override fun areItemsTheSame(old: MediaDisplayItem, new: MediaDisplayItem) =
                old.index == new.index

            override fun areContentsTheSame(old: MediaDisplayItem, new: MediaDisplayItem) =
                old == new
        }
    }
}
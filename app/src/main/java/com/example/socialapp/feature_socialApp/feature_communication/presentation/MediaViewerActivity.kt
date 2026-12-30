package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge

import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

import com.bumptech.glide.Glide
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.databinding.ActivityMediaViewerBinding
import com.example.socialapp.databinding.ItemViewerPageBinding
import com.example.socialapp.feature_socialApp.feature_communication.presentation.applySystemBarsAndImePadding

/** One page of the viewer: a remote URL or a local content URI (as a string) plus its type. */
data class ViewerItem(
    val source: String,
    val type: MediaType
)

/**
 * Full-screen, swipeable viewer for the attachments of ONE message.
 * Images are shown with Glide; videos play with a VideoView.
 */
class MediaViewerActivity : androidx.appcompat.app.AppCompatActivity() {

    private lateinit var binding: ActivityMediaViewerBinding
    private lateinit var pagerAdapter: MediaViewerPagerAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d("MediaTap", "4. viewer activity opened")
        super.onCreate(savedInstanceState)
        binding = ActivityMediaViewerBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.applySystemBarsAndImePadding()
        supportActionBar?.hide()

        val items = readItems(intent)
        if (items.isEmpty()) {
            finish()
            return
        }

        pagerAdapter = MediaViewerPagerAdapter()
        binding.viewerPager.adapter = pagerAdapter

        binding.viewerPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    binding.viewerCounter.isVisible = items.size > 1
                    binding.viewerCounter.text = "${position + 1}/${items.size}"
                }
            }
        )

        // Only on first creation: after rotation ViewPager2 restores its own position.
        pagerAdapter.submitList(items) {
            // Runs once the list has actually been committed to the adapter.
            if (savedInstanceState == null) {
                val start = intent.getIntExtra(EXTRA_START_INDEX, 0).coerceIn(0, items.lastIndex)
                binding.viewerPager.setCurrentItem(start, false)
            }
        }

        binding.viewerCloseButton.setOnClickListener { finish() }
    }

    override fun onStop() {
        if (::pagerAdapter.isInitialized) pagerAdapter.pauseAll()
        super.onStop()
    }

    private fun readItems(intent: Intent): List<ViewerItem> {
        val sources = intent.getStringArrayListExtra(EXTRA_SOURCES).orEmpty()
        val types = intent.getStringArrayListExtra(EXTRA_TYPES).orEmpty()

        return sources.zip(types).mapNotNull { (source, typeName) ->
            runCatching { MediaType.valueOf(typeName) }.getOrNull()
                ?.let { ViewerItem(source, it) }
        }
    }

    companion object {
        private const val EXTRA_SOURCES = "viewer_sources"
        private const val EXTRA_TYPES = "viewer_types"
        private const val EXTRA_START_INDEX = "viewer_start_index"

        // Two parallel string lists keep this free of Parcelable / plugin setup.
        fun createIntent(context: Context, items: List<ViewerItem>, startIndex: Int): Intent =
            Intent(context, MediaViewerActivity::class.java).apply {
                putStringArrayListExtra(EXTRA_SOURCES, ArrayList(items.map { it.source }))
                putStringArrayListExtra(EXTRA_TYPES, ArrayList(items.map { it.type.name }))
                putExtra(EXTRA_START_INDEX, startIndex)
            }
    }
}

/**
 * Videos play only while their page is on screen: a page starts playing when
 * it attaches to the window and pauses when it detaches (swipe away / close).
 */
private class MediaViewerPagerAdapter :
    androidx.recyclerview.widget.ListAdapter<ViewerItem, MediaViewerPagerAdapter.PageViewHolder>(DIFF_CALLBACK) {

    private val attachedHolders = mutableSetOf<PageViewHolder>()

    fun pauseAll() = attachedHolders.forEach { it.pause() }

    // getItemCount() is gone: ListAdapter provides it.

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = PageViewHolder(
        ItemViewerPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) =
        holder.bind(getItem(position))

    override fun onViewAttachedToWindow(holder: PageViewHolder) {
        attachedHolders.add(holder)
        holder.onVisible()
    }

    override fun onViewDetachedFromWindow(holder: PageViewHolder) {
        attachedHolders.remove(holder)
        holder.pause()
    }

    override fun onViewRecycled(holder: PageViewHolder) = holder.release()

    class PageViewHolder(
        private val binding: ItemViewerPageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var isVideo = false

        fun bind(item: ViewerItem) {
            isVideo = item.type == MediaType.VIDEO
            val uri = Uri.parse(item.source)

            binding.viewerImage.isVisible = !isVideo
            binding.viewerVideo.isVisible = isVideo
            binding.viewerPlayIcon.isGone = true

            if (!isVideo) {
                binding.viewerProgress.isGone = true
                Glide.with(binding.viewerImage).load(uri).fitCenter().into(binding.viewerImage)
                return
            }

            binding.viewerProgress.isVisible = true

            binding.viewerVideo.apply {
                setVideoURI(uri)
                setOnPreparedListener { binding.viewerProgress.isGone = true }
                setOnCompletionListener { binding.viewerPlayIcon.isVisible = true }
                setOnErrorListener { _, _, _ ->
                    binding.viewerProgress.isGone = true
                    Toast.makeText(context, "Can't play this video", Toast.LENGTH_SHORT).show()
                    true
                }
                // Tap toggles play / pause.
                setOnClickListener {
                    if (isPlaying) this@PageViewHolder.pause() else onVisible()
                }
            }
        }

        // start() before the player is prepared is queued by VideoView.
        fun onVisible() {
            if (!isVideo) return
            binding.viewerVideo.start()
            binding.viewerPlayIcon.isGone = true
        }

        fun pause() {
            if (!isVideo) return
            if (binding.viewerVideo.isPlaying) binding.viewerVideo.pause()
            binding.viewerPlayIcon.isVisible = true
        }

        fun release() {
            if (isVideo) binding.viewerVideo.stopPlayback()
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ViewerItem>() {
            override fun areItemsTheSame(old: ViewerItem, new: ViewerItem) =
                old.source == new.source

            override fun areContentsTheSame(old: ViewerItem, new: ViewerItem) =
                old == new
        }
    }
}


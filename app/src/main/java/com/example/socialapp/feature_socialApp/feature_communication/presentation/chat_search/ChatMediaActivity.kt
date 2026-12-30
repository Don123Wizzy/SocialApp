package com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.databinding.ActivityChatMediaBinding
import com.example.socialapp.databinding.ItemChatLinkBinding
import com.example.socialapp.databinding.ItemChatMediaTileBinding
import com.example.socialapp.feature_socialApp.feature_communication.presentation.MediaViewerActivity
import com.example.socialapp.feature_socialApp.feature_communication.presentation.ViewerItem
import com.example.socialapp.feature_socialApp.feature_communication.presentation.applySystemBarsAndImePadding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.google.android.material.tabs.TabLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import kotlin.LazyThreadSafetyMode
// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers.
// TabLayout is com.google.android.material.tabs.TabLayout

/** "Media, links and files": a Media tab (photo/video grid) and a Links tab. */
@AndroidEntryPoint
class ChatMediaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatMediaBinding
    private val viewModel: ChatMediaViewModel by viewModels()

    private lateinit var mediaAdapter: MediaTileAdapter
    private lateinit var linksAdapter: LinkAdapter
    private val gridLayoutManager by lazy { GridLayoutManager(this, SPAN_COUNT) }
    private val listLayoutManager by lazy { LinearLayoutManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatMediaBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.applySystemBarsAndImePadding()
        supportActionBar?.hide()

        val otherUserName = intent.getStringExtra(EXTRA_OTHER_USER_NAME) ?: "Other user"

        mediaAdapter = MediaTileAdapter(
            tileSizePx = resources.displayMetrics.widthPixels / SPAN_COUNT,
            onTileClicked = ::openViewer
        )
        linksAdapter = LinkAdapter(
            currentUserId = viewModel.currentUserId,
            otherUserName = otherUserName,
            onLinkClicked = ::openLink
        )

        binding.mediaBackButton.setOnClickListener { finish() }
        setupTabs()
        observeState()
    }

    private fun setupTabs() {
        binding.mediaTabs.apply {
            addTab(newTab().setText("Media"))
            addTab(newTab().setText("Links"))

            addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) = viewModel.selectTab(tab.position)
                override fun onTabUnselected(tab: TabLayout.Tab) = Unit
                override fun onTabReselected(tab: TabLayout.Tab) = Unit
            })
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.selectedTab, viewModel.media, viewModel.links) { tab, media, links ->
                    Triple(tab, media, links)
                }.collect { (tab, media, links) -> render(tab, media, links) }
            }
        }
    }

    private fun render(tab: Int, media: List<ChatMediaEntry>, links: List<ChatLinkEntry>) {
        // Keep the tab bar in step with the ViewModel (e.g. after rotation).
        if (binding.mediaTabs.selectedTabPosition != tab) {
            binding.mediaTabs.getTabAt(tab)?.select()
        }

        val recycler = binding.mediaRecycler

        if (tab == TAB_MEDIA) {
            // Swap only when needed, so scrolling is not reset on every update.
            if (recycler.adapter !== mediaAdapter) {
                recycler.layoutManager = gridLayoutManager
                recycler.adapter = mediaAdapter
            }
            mediaAdapter.submitList(media)
            showEmptyState(media.isEmpty(), "No photos or videos yet")
        } else {
            if (recycler.adapter !== linksAdapter) {
                recycler.layoutManager = listLayoutManager
                recycler.adapter = linksAdapter
            }
            linksAdapter.submitList(links)
            showEmptyState(links.isEmpty(), "No links yet")
        }
    }

    private fun showEmptyState(isEmpty: Boolean, message: String) {
        binding.mediaEmptyText.text = message
        binding.mediaEmptyText.isVisible = isEmpty
    }

    /** Reuses the full-screen viewer: swipe through every photo/video of the chat. */
    private fun openViewer(position: Int) {
        val items = viewModel.media.value.map { ViewerItem(it.item.url, it.item.type) }
        if (items.isEmpty()) return
        startActivity(MediaViewerActivity.createIntent(this, items, position))
    }

    private fun openLink(url: String) {
        val address = if (url.startsWith("http", ignoreCase = true)) url else "https://$url"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No app can open this link", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_OTHER_USER_ID = "otherUserId"
        const val EXTRA_OTHER_USER_NAME = "otherUserName"

        private const val SPAN_COUNT = 3
        private const val TAB_MEDIA = 0

        fun createIntent(context: Context, otherUserId: String, otherUserName: String): Intent =
            Intent(context, ChatMediaActivity::class.java)
                .putExtra(EXTRA_OTHER_USER_ID, otherUserId)
                .putExtra(EXTRA_OTHER_USER_NAME, otherUserName)
    }
}

// ═════════════════════════════════════════════════════════════════════════
// Adapters (only used by this screen)
// ═════════════════════════════════════════════════════════════════════════

private class MediaTileAdapter(
    private val tileSizePx: Int,
    private val onTileClicked: (position: Int) -> Unit
) : ListAdapter<ChatMediaEntry, MediaTileAdapter.TileViewHolder>(DIFF_CALLBACK) {

    inner class TileViewHolder(
        private val binding: ItemChatMediaTileBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) onTileClicked(position)
            }
        }

        fun bind(entry: ChatMediaEntry) {
            // Square tiles: height = width of one grid column.
            binding.root.layoutParams = binding.root.layoutParams.apply { height = tileSizePx }

            val isVideo = entry.item.type == MediaType.VIDEO
            // Glide cannot decode a remote .mp4; Cloudinary returns a poster frame for .jpg.
            val source = if (isVideo) entry.item.url.substringBeforeLast('.') + ".jpg" else entry.item.url

            Glide.with(binding.tileImage).load(source).centerCrop().into(binding.tileImage)
            binding.tilePlayIcon.visibility = if (isVideo) View.VISIBLE else View.GONE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = TileViewHolder(
        ItemChatMediaTileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: TileViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ChatMediaEntry>() {
            override fun areItemsTheSame(old: ChatMediaEntry, new: ChatMediaEntry) =
                old.messageId == new.messageId && old.item.url == new.item.url

            override fun areContentsTheSame(old: ChatMediaEntry, new: ChatMediaEntry) = old == new
        }
    }
}

private class LinkAdapter(
    private val currentUserId: String,
    private val otherUserName: String,
    private val onLinkClicked: (url: String) -> Unit
) : ListAdapter<ChatLinkEntry, LinkAdapter.LinkViewHolder>(DIFF_CALLBACK) {

    inner class LinkViewHolder(
        private val binding: ItemChatLinkBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: ChatLinkEntry) {
            val sender = if (entry.senderId == currentUserId) "You" else otherUserName
            val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(entry.timestamp))

            binding.linkUrl.text = entry.url
            binding.linkMeta.text = "$sender • $date"
            binding.root.setOnClickListener { onLinkClicked(entry.url) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = LinkViewHolder(
        ItemChatLinkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: LinkViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ChatLinkEntry>() {
            override fun areItemsTheSame(old: ChatLinkEntry, new: ChatLinkEntry) =
                old.messageId == new.messageId && old.url == new.url

            override fun areContentsTheSame(old: ChatLinkEntry, new: ChatLinkEntry) = old == new
        }
    }
}
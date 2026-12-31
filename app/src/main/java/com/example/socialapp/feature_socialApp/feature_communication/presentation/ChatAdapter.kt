package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.socialapp.databinding.ItemChatDateHeaderBinding
import com.example.socialapp.databinding.ItemMessageReceivedBinding
import com.example.socialapp.databinding.ItemMessageSentBinding
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.ChatListItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageFailureType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.recyclerview.widget.GridLayoutManager
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadState
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.buildMediaDisplayItems


class ChatAdapter(
    private val currentUserId: String,
    private val otherUserName: String,
    private val onRetryClicked: (message: Message) -> Unit,
    private val onLongClickedMessage: (message: Message, view: View) -> Unit,
    private val onMessageReactionClicked: (message: Message) -> Unit
) : ListAdapter<ChatListItem, RecyclerView.ViewHolder>(diffCallback) {

    // ═════════════════════════════════════════════════════════════════════
    // ViewHolders
    // ═════════════════════════════════════════════════════════════════════

    inner class ChatItemSentViewHolder(
        private val binding: ItemMessageSentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var boundMessage: Message? = null
        private var boundUploads: List<MediaUploadItem> = emptyList()

        private val mediaAdapter = MessageMediaAdapter(
            onMediaClick = { index ->
                Log.d("MediaTap", "2. lambda reached, index=$index, boundMessage=${boundMessage?.messageId}")
                boundMessage?.let { openMediaViewer(binding.root.context, it, boundUploads, index) }
            },
            onMediaLongClick = {
                boundMessage?.let { onLongClickedMessage(it, binding.messageCard) }
            }
        )

        init {
            setupMediaGrid(binding.messageMediaRecyclerView, mediaAdapter)
        }

        fun bind(message: Message, mediaUploadItems: List<MediaUploadItem>) {
            boundMessage = message
            bindForwardedLabel(binding.forwardedLabel, message)
            boundUploads = mediaUploadItems

            bindMedia(
                binding.messageMediaRecyclerView,
                mediaAdapter,
                binding.messageText,
                message,
                mediaUploadItems
            )

            binding.messageTimestamp.text = formatTime(message.timestamp)

            if (message.isDeleted || message.status == MessageStatus.DELETED) {
                bindDeleted()
                return
            }

            binding.messageText.text = message.text

            bindReactions(binding.messageReactions, message)

            binding.editedIndicator.visibility =
                if (message.isEdited) View.VISIBLE else View.GONE

            binding.messageCard.setOnLongClickListener {
                onLongClickedMessage(message, binding.messageCard)
                true
            }

            bindStatus(message, mediaUploadItems)

            bindReplyPreview(
                binding.replyPreview,
                binding.replySenderName,
                binding.replyMessageText,
                message
            )


        }

        private fun bindDeleted() {
            binding.messageText.text = "This message was deleted"
            binding.messageStatus.visibility = View.GONE
            binding.messageFailureContainer.visibility = View.GONE
            binding.editedIndicator.visibility = View.GONE
            binding.messageReactions.visibility = View.GONE

            binding.retryMessage.setOnClickListener(null)
            binding.messageReactions.setOnClickListener(null)
            binding.messageCard.setOnLongClickListener(null)
        }

        private fun bindStatus(message: Message, mediaUploadItems: List<MediaUploadItem>) {
            // Retry is only wired while the message is FAILED.
            binding.retryMessage.setOnClickListener(null)

            when (message.status) {
                MessageStatus.SENDING -> showStatusIcon("◷", "Sending message")

                MessageStatus.SENT -> showStatusIcon("✓", "Message sent")

                MessageStatus.DELETING -> {
                    binding.messageText.text = "Deleting message..."
                    showStatusIcon("◷", "Deleting message")
                }

                MessageStatus.DELETED -> bindDeleted()

                MessageStatus.FAILED -> {
                    binding.messageStatus.visibility = View.GONE

                    val failureText = when (message.messageFailureType) {
                        MessageFailureType.SEND ->
                            if (mediaUploadItems.any { it.uploadState == MediaUploadState.FAILED }) {
                                "Upload failed"
                            } else {
                                "Failed to send"
                            }

                        MessageFailureType.DELETE -> "Failed to delete"
                        MessageFailureType.EDIT -> "Failed to edit"
                        MessageFailureType.NONE -> null
                    }

                    if (failureText == null) {
                        binding.messageFailureContainer.visibility = View.GONE
                    } else {
                        binding.messageFailureText.text = failureText
                        binding.messageFailureContainer.visibility = View.VISIBLE
                        binding.retryMessage.setOnClickListener { onRetryClicked(message) }
                    }
                }
            }
        }

        private fun showStatusIcon(symbol: String, description: String) {
            binding.messageStatus.text = symbol
            binding.messageStatus.contentDescription = description
            binding.messageStatus.visibility = View.VISIBLE
            binding.messageFailureContainer.visibility = View.GONE
        }
    }

    inner class ChatItemReceivedViewHolder(
        private val binding: ItemMessageReceivedBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var boundMessage: Message? = null

        private val mediaAdapter = MessageMediaAdapter(
            onMediaClick = { index ->
                boundMessage?.let { openMediaViewer(binding.root.context, it, emptyList(), index) }
            },
            onMediaLongClick = {
                boundMessage?.let { onLongClickedMessage(it, binding.messageCard) }
            }
        )

        init {
            setupMediaGrid(binding.messageMediaRecyclerView, mediaAdapter)
        }

        // Received media is always remote, so there is no upload tracking here.
        fun bind(message: Message) {
            boundMessage = message
            bindForwardedLabel(binding.forwardedLabel, message)
            bindMedia(
                binding.messageMediaRecyclerView,
                mediaAdapter,
                binding.messageText,
                message,
                mediaUploadItems = emptyList()
            )

            binding.messageTimestamp.text = formatTime(message.timestamp)

            if (message.isDeleted || message.status == MessageStatus.DELETED) {
                binding.messageText.text = "This message was deleted"
                binding.editedIndicator.visibility = View.GONE
                binding.messageReactions.visibility = View.GONE
                binding.messageCard.setOnLongClickListener(null)
                binding.messageReactions.setOnClickListener(null)
                return
            }

            binding.messageText.text = message.text

            bindReactions(binding.messageReactions, message)

            binding.editedIndicator.visibility =
                if (message.isEdited) View.VISIBLE else View.GONE

            binding.messageCard.setOnLongClickListener {
                onLongClickedMessage(message, binding.messageCard)
                true
            }

            bindReplyPreview(
                binding.replyPreview,
                binding.replySenderName,
                binding.replyMessageText,
                message
            )
        }
    }

    class DateHeaderViewHolder(private val binding: ItemChatDateHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(date: String) {
            binding.dateHeaderText.text = date
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // Adapter plumbing
    // ═════════════════════════════════════════════════════════════════════

    override fun getItemViewType(position: Int): Int = when (val item = getItem(position)) {
        is ChatListItem.MessageItem ->
            if (item.message.senderId == currentUserId) VIEW_TYPE_SENT else VIEW_TYPE_RECEIVED

        is ChatListItem.DateHeader -> VIEW_TYPE_DATE_HEADER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)

        return when (viewType) {
            VIEW_TYPE_SENT ->
                ChatItemSentViewHolder(ItemMessageSentBinding.inflate(inflater, parent, false))

            VIEW_TYPE_RECEIVED ->
                ChatItemReceivedViewHolder(ItemMessageReceivedBinding.inflate(inflater, parent, false))

            VIEW_TYPE_DATE_HEADER ->
                DateHeaderViewHolder(ItemChatDateHeaderBinding.inflate(inflater, parent, false))

            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ChatListItem.MessageItem -> when (holder) {
                is ChatItemSentViewHolder -> holder.bind(item.message, item.mediaUploadItems)
                is ChatItemReceivedViewHolder -> holder.bind(item.message)
            }

            is ChatListItem.DateHeader -> (holder as DateHeaderViewHolder).bind(item.date)
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // Helpers shared by the sent and received ViewHolders
    // ═════════════════════════════════════════════════════════════════════

    private fun formatTime(timestamp: Long): String =
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))

    private fun bindReactions(reactionsView: TextView, message: Message) {
        if (message.reactions.isEmpty()) {
            reactionsView.visibility = View.GONE
            reactionsView.setOnClickListener(null)
            return
        }

        reactionsView.text = message.reactions.joinToString(" ") { it.emoji }
        reactionsView.visibility = View.VISIBLE
        reactionsView.setOnClickListener { onMessageReactionClicked(message) }
    }

    /** One-time setup per ViewHolder: a 2-column grid; 1 tile (or the first of 3) spans the full width. */
    private fun setupMediaGrid(recyclerView: RecyclerView, mediaAdapter: MessageMediaAdapter) {
        recyclerView.apply {
            layoutManager = GridLayoutManager(context, 2).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int) = mediaAdapter.spanSizeAt(position)
                }
            }
            adapter = mediaAdapter
            itemAnimator = null // avoids flicker when tiles rebind
        }
    }

    /** Per-bind: shows or hides the grid, pulls it to the bubble edges, hides an empty caption. */
    private fun bindMedia(
        recyclerView: RecyclerView,
        mediaAdapter: MessageMediaAdapter,
        messageText: TextView,
        message: Message,
        mediaUploadItems: List<MediaUploadItem>
    ) {
        val density = recyclerView.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val isDeleted = message.isDeleted || message.status == MessageStatus.DELETED
        val hasMedia = (mediaUploadItems.isNotEmpty() || message.mediaItems.isNotEmpty()) && !isDeleted

        if (!hasMedia) {
            recyclerView.visibility = View.GONE
            mediaAdapter.submitMedia()
            messageText.maxWidth = Int.MAX_VALUE
            messageText.visibility = View.VISIBLE
            return
        }

        // Pull the grid out to the bubble's edges.
        val hasContentAbove = message.replyToMessageId != null || message.isForwarded
        val lp = recyclerView.layoutParams as LinearLayout.LayoutParams
        lp.setMargins(-dp(14), if (hasContentAbove) 0 else -dp(10), -dp(14), dp(6))
        recyclerView.layoutParams = lp
        recyclerView.visibility = View.VISIBLE

        mediaAdapter.submitMedia(
            remoteItems = message.mediaItems,
            uploadItems = mediaUploadItems
        )

        // Stops a long caption from making the bubble wider than the grid.
        messageText.maxWidth = dp(212)
        messageText.visibility = if (message.text.isBlank()) View.GONE else View.VISIBLE
    }

    private fun openMediaViewer(
        context: Context,
        message: Message,
        uploads: List<MediaUploadItem>,
        startIndex: Int
    ) {
        val items = buildMediaDisplayItems(message.mediaItems, uploads).mapNotNull { item ->
            // Prefer the remote URL (full quality, no dependency on local permission).
            val source = item.remoteUrl ?: item.localUri?.toString() ?: return@mapNotNull null
            ViewerItem(source, item.type)
        }
        Log.d("MediaTap", "3. viewer items=${items.size}")
        if (items.isEmpty()) return

        context.startActivity(MediaViewerActivity.createIntent(context, items, startIndex))
    }

    private fun bindReplyPreview(
        replyPreview: View,
        replySenderName: TextView,
        replyMessageText: TextView,
        message: Message
    ) {
        val hidePreview = message.isDeleted ||
                message.status == MessageStatus.DELETED ||
                message.replyToMessageId == null

        if (hidePreview) {
            replyPreview.visibility = View.GONE
            replySenderName.text = ""
            replyMessageText.text = ""
            return
        }

        replySenderName.text =
            if (message.replyToSenderId == currentUserId) "You" else otherUserName
        replyMessageText.text = message.replyToMessageText ?: "Message unavailable"
        replyPreview.visibility = View.VISIBLE
    }

    private fun bindForwardedLabel(label: View, message: Message) {
        val isDeleted = message.isDeleted || message.status == MessageStatus.DELETED
        label.visibility = if (message.isForwarded && !isDeleted) View.VISIBLE else View.GONE
    }

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
        private const val VIEW_TYPE_DATE_HEADER = 3

        val diffCallback = object : DiffUtil.ItemCallback<ChatListItem>() {

            override fun areItemsTheSame(oldItem: ChatListItem, newItem: ChatListItem): Boolean =
                when {
                    oldItem is ChatListItem.MessageItem && newItem is ChatListItem.MessageItem ->
                        oldItem.message.messageId == newItem.message.messageId

                    oldItem is ChatListItem.DateHeader && newItem is ChatListItem.DateHeader ->
                        oldItem.date == newItem.date

                    else -> false
                }

            override fun areContentsTheSame(oldItem: ChatListItem, newItem: ChatListItem): Boolean =
                oldItem == newItem
        }
    }
}
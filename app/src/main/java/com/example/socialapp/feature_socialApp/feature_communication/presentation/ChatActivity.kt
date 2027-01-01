package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.animation.LayoutTransition
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.bumptech.glide.Glide
import com.example.socialapp.R
import com.example.socialapp.databinding.ActivityChatBinding
import com.example.socialapp.databinding.LayoutFullEmojiPickerBinding
import com.example.socialapp.databinding.LayoutReactionPickerBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.data.repository.UserPresenceRepository
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.ChatListItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageFailureType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus
import com.example.socialapp.feature_socialApp.feature_communication.domain.util.ConversationIdGenerator
import com.example.socialapp.feature_socialApp.feature_communication.domain.util.MediaUtils
import com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search.ChatMediaActivity
import com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search.ChatSearchActivity
import com.example.socialapp.feature_socialApp.feature_login.presentation.LoginScreen
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.OtherUserProfileScreen
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.example.socialapp.feature_socialApp.feature_report.presentation.ReportUserSheet
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.exp

@AndroidEntryPoint
class ChatActivity : AppCompatActivity() {

    @Inject
    lateinit var userPresenceRepository: UserPresenceRepository

    @Inject
    lateinit var conversationIdGenerator: ConversationIdGenerator

    private val viewModel: ChatViewModel by viewModels()
    private lateinit var binding: ActivityChatBinding
    private lateinit var chatAdapter: ChatAdapter

    private lateinit var currentUserId: String
    private lateinit var otherUserId: String
    private lateinit var otherUserName: String
    private lateinit var conversationId: String

    private var selectedReplyMessage: Message? = null

    // ═════════════════════════════════════════════════════════════════════
    // Media: gallery picker -> composer screen -> ViewModel
    // ═════════════════════════════════════════════════════════════════════

    /** Receives the final selection + caption when the user taps Send in the composer. */
    private val mediaComposeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult

        val composed = MediaComposeActivity.readResult(result.data)
            ?: return@registerForActivityResult

        // The picker's URIs are readable by this app until the app process stops.
        // That covers the upload; a killed process loses the upload anyway
        // (see the note about WorkManager in the summary).
        val items = MediaUtils.convertUrisToLocalMediaItems(this, composed.uris)


        viewModel.sendMediaMessage(
            localMediaItems = items,
            caption = composed.caption
        )
    }

    /** Android Photo Picker (works on all API levels via the AndroidX backport). */
    private val galleryPicker = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        mediaComposeLauncher.launch(MediaComposeActivity.createIntent(this, uris))
    }


    // ChatSearchActivity activity launcher
    private val searchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult

        ChatSearchActivity.readSelectedMessageId(result.data)?.let { scrollToMessage(it) }
    }

    private fun scrollToMessage(messageId: String) {
        val position = chatAdapter.currentList.indexOfFirst {
            it is ChatListItem.MessageItem && it.message.messageId == messageId
        }
        if (position == -1) {
            Toast.makeText(this, "Message not found", Toast.LENGTH_SHORT).show()
            return
        }

        val recycler = binding.chatMessagesRecyclerView
        val topOffset = (80 * resources.displayMetrics.density).toInt()
        (recycler.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(
            position,
            topOffset
        )

        // Quick flash so the user can see which message it is.
        recycler.postDelayed({
            recycler.findViewHolderForAdapterPosition(position)?.itemView?.let { view ->
                view.animate().alpha(0.3f).setDuration(200).withEndAction {
                    view.animate().alpha(1f).setDuration(300).start()
                }.start()
            }
        }, 150)
    }

    private var pendingCameraUri: Uri? = null

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { saved -> onCameraResult(saved) }

    private val recordVideoLauncher = registerForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { saved -> onCameraResult(saved) }

    // ═════════════════════════════════════════════════════════════════════
    // Lifecycle
    // ═════════════════════════════════════════════════════════════════════

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingCameraUri = savedInstanceState?.getString("pending_camera_uri")?.let(Uri::parse)
        binding = ActivityChatBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.applySystemBarsAndImePadding()
        supportActionBar?.hide()

        readIntentExtras()
        setupHeader()
        setupMessageList()
        setupSwipeToReply()
        setupReplyUi()
        setupMessageInput()
        setupMediaAttachment()
        viewUserProfile()
        setupChatOptionsButton()


        viewModel.onEvents(ChatEvents.ObserveMessages(otherUserId))
        observeViewModel()
    }

    override fun onStart() {
        super.onStart()
        userPresenceRepository.setActiveConversation(conversationId)
    }

    override fun onStop() {
        userPresenceRepository.clearActiveConversation()
        super.onStop()
    }

    // ═════════════════════════════════════════════════════════════════════
    // Setup
    // ═════════════════════════════════════════════════════════════════════

    private fun viewUserProfile() {
        Log.d("OtherUserId_Value", "otherUserId = $otherUserId")
        binding.chatToolbar.setOnClickListener {
            viewModel.onEvents(
                ChatEvents.OpenOtherUserProfile(receiverId = otherUserId)
            )

        }
    }

    private fun readIntentExtras() {
        otherUserId = requireNotNull(intent.getStringExtra("otherUserId")) {
            "Missing other user Id"
        }
        otherUserName = intent.getStringExtra("otherUserName") ?: "Other user"
        currentUserId = viewModel.getCurrentUserId()
        conversationId = conversationIdGenerator(currentUserId, otherUserId)
    }

    private fun setupHeader() {
        binding.chatUserName.text = otherUserName

        Glide.with(this)
            .load(intent.getStringExtra("otherUserImage"))
            .placeholder(R.drawable.ic_placeholder)
            .into(binding.chatProfileImage)

        binding.backButton.setOnClickListener { finish() }
    }

    private fun setupMessageList() {
        chatAdapter = ChatAdapter(
            currentUserId = currentUserId,
            otherUserName = otherUserName,
            onRetryClicked = ::onRetryClicked,
            onLongClickedMessage = { message, anchorView ->
                if (!message.isDeleted) showMessageAction(message, anchorView)
            },
            onMessageReactionClicked = viewModel::deleteMessageReaction
        )

        binding.chatMessagesRecyclerView.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(this@ChatActivity)
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }
    }

    private fun onRetryClicked(message: Message) {
        when (message.messageFailureType) {
            MessageFailureType.SEND -> viewModel.retrySendMessage(message)
            MessageFailureType.DELETE -> viewModel.onEvents(ChatEvents.DeleteMessage(message))
            // BUG FIX: used to dispatch SendMessage, which created a brand-new message.
            MessageFailureType.EDIT -> viewModel.retryEditMessage(message)
            MessageFailureType.NONE -> Unit
        }
    }

    private fun setupMessageInput() {
        binding.messageInput.addTextChangedListener { text ->
            viewModel.onEvents(ChatEvents.MakeMessage(text.toString()))
        }

        binding.sendMessageButton.setOnClickListener {
            val messageText = viewModel.uiState.value.messageText.trim()
            if (messageText.isEmpty()) return@setOnClickListener

            val replyTo = selectedReplyMessage

            viewModel.onEvents(
                ChatEvents.SendMessage(
                    Message(
                        text = messageText,
                        receiverId = otherUserId,
                        replyToMessageId = replyTo?.messageId,
                        // previewText so replying to a photo shows "📷 Photo", not blank
                        replyToMessageText = replyTo?.previewText,
                        replyToSenderId = replyTo?.senderId
                    )
                )
            )

            hideReplyPreview()
        }
    }

    private fun setupMediaAttachment() {
        binding.attachMediaButton.setOnClickListener { showAddMediaMenu(it) }
    }

    private fun showAddMediaMenu(anchorView: View) {
        PopupMenu(this, anchorView).apply {
            inflate(R.menu.chat_attach_media_menu)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.gallery -> {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                        true
                    }

                    R.id.camera_photo -> {
                        launchCamera(forVideo = false); true
                    } // implement later
                    R.id.camera_video -> {
                        launchCamera(forVideo = true); true
                    }

                    else -> false
                }
            }
            show()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // Observing the ViewModel
    // ═════════════════════════════════════════════════════════════════════

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.editingMessage.collect { editing ->
                        editing?.let { binding.messageInput.setText(it.text) }
                    }
                }
                launch {
                    viewModel.uiState.collect { state ->
                        if (binding.messageInput.text.toString() != state.messageText) {
                            binding.messageInput.setText(state.messageText)
                        }
                    }
                }
                launch { viewModel.chatListItems.collect { chatAdapter.submitList(it) } }
                launch { viewModel.events.collect(::handleEvent) }
                launch { viewModel.otherUserStatus.collect { binding.chatUserSubtitle.text = it } }
                launch {
                    combine(
                        viewModel.otherUserAccountExists,
                        viewModel.isOtherUserBlocked
                    ) { exists, blocked ->
                        exists to blocked
                    }.collect { (exists, blocked) -> showAccountState(exists, blocked) }
                }
            }
        }
    }

    private fun handleEvent(event: ChatEvents) {
        when (event) {
            is ChatEvents.OneTimeEvents.UnauthenticatedUserToLogin -> {
                startActivity(Intent(this, LoginScreen::class.java))
                finishAffinity()
            }

            ChatEvents.OneTimeEvents.OnMenuCopyClicked ->
                Toast.makeText(this, "message copied!", Toast.LENGTH_SHORT).show()

            is ChatEvents.OpenOtherUserProfile -> {
                val intent = Intent(this, OtherUserProfileScreen::class.java)
                intent.putExtra(NavigationArgs.OTHER_USER_ID, event.receiverId)
                startActivity(intent)

            }

            ChatEvents.OneTimeEvents.BlockFailed ->
                Toast.makeText(this, R.string.block_failed, Toast.LENGTH_SHORT).show()

            else -> Unit
        }
    }

    // Switches the chat between "normal" and "the other person deleted their account"
    // Switches the chat between "normal", "they deleted their account" and "you blocked them"
    private fun showAccountState(exists: Boolean, blocked: Boolean) {
        val canWrite = exists && !blocked
        binding.messageInputRow.isVisible =
            canWrite         // the input bar gives way to the banner
        binding.deletedAccountBanner.isVisible = !canWrite
        binding.deletedAccountBanner.setText(
            if (!exists) R.string.chat_deleted_banner else R.string.chat_blocked_banner
        )
        binding.chatUserSubtitle.isVisible = canWrite

        if (!exists) {
            binding.chatUserName.setText(R.string.chat_deleted_user)
            binding.chatProfileImage.setImageResource(R.drawable.ic_profile_icon)
        }
        if (!canWrite) {
            hideReplyPreview()                               // a half-made reply can't be sent now
            binding.messageInput.clearFocus()
            WindowCompat.getInsetsController(window, binding.root)
                .hide(WindowInsetsCompat.Type.ime())
        }
    }

    private fun setupChatOptionsButton() {
        binding.chatMoreButton.setOnClickListener { showChatOptionsMenu(it) }
    }

    private fun showChatOptionsMenu(anchorView: View) {
        val isBlocked = viewModel.isOtherUserBlocked.value

        PopupMenu(this, anchorView, Gravity.END).apply {
            inflate(R.menu.three_vertical_icon_menu)

            // The same item says "Block" or "Unblock"
            menu.findItem(R.id.menu_block).apply {
                setTitle(if (isBlocked) R.string.unblock_user else R.string.block_user)
                isVisible =
                    viewModel.otherUserAccountExists.value   // nobody to block if the account is gone
            }

            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_search_conversation -> {
                        searchLauncher.launch(
                            ChatSearchActivity.createIntent(
                                this@ChatActivity,
                                otherUserId,
                                otherUserName
                            )
                        )
                        true
                    }

                    R.id.menu_media_links_file -> {
                        startActivity(
                            ChatMediaActivity.createIntent(
                                this@ChatActivity,
                                otherUserId,
                                otherUserName
                            )
                        )
                        true
                    }

                    R.id.menu_report -> {
                        ReportUserSheet.newInstance(
                            type = ReportType.USER,
                            userId = otherUserId,
                            userName = otherUserName,
                            canBlock = !isBlocked
                        ).show(supportFragmentManager, ReportUserSheet.TAG)
                        true
                    }

                    R.id.menu_block -> {
                        if (isBlocked) viewModel.setBlocked(false) else confirmBlock()
                        true
                    }

                    else -> false
                }
            }
            show()
        }
    }

    private fun confirmBlock() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.block_title, otherUserName))
            .setMessage(R.string.block_message)
            .setPositiveButton(R.string.block_user) { _, _ -> viewModel.setBlocked(true) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ═════════════════════════════════════════════════════════════════════
    // Message actions (long-press menu)
    // ═════════════════════════════════════════════════════════════════════

    private fun showMessageAction(message: Message, anchorView: View) {
        val menuRes = if (message.senderId == currentUserId) {
            R.menu.menu_sent_actions
        } else {
            R.menu.menu_received_actions
        }

        PopupMenu(this, anchorView).apply {
            inflate(menuRes)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_copy -> {
                        val clipboard = getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Message", message.text))
                        viewModel.onEvents(ChatEvents.OneTimeEvents.OnMenuCopyClicked)
                        true
                    }

                    R.id.menu_forward -> {
                        showForwardSheet(message)
                        true
                    }

                    R.id.menu_edit -> {
                        viewModel.startEditing(message)
                        true
                    }

                    R.id.menu_delete -> {
                        showDeleteConfirmationDialog(message)
                        true
                    }

                    R.id.menu_react -> {
                        showReaction(message, anchorView)
                        true
                    }

                    else -> false
                }
            }
            show()
        }
    }

    private fun showForwardSheet(message: Message) {
        val hasContent = message.text.isNotBlank() || message.mediaItems.isNotEmpty()

        if (message.status != MessageStatus.SENT || message.isDeleted || !hasContent) {
            Toast.makeText(this, "This message can't be forwarded yet", Toast.LENGTH_SHORT).show()
            return
        }

        ForwardBottomSheet.newInstance(message)
            .show(supportFragmentManager, ForwardBottomSheet.TAG)
    }

    private fun showReaction(message: Message, anchorView: View) {
        val picker = LayoutReactionPickerBinding.inflate(layoutInflater)

        val popupWindow = PopupWindow(
            picker.root,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            isOutsideTouchable = true
            isFocusable = true
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }

        // The six quick-reaction emojis share identical behaviour.
        listOf(
            picker.emojiLaugh, picker.emojiSad, picker.emojiWow,
            picker.emojiLike, picker.emojiLove, picker.emojiPray
        ).forEach { emojiView ->
            emojiView.setOnClickListener {
                viewModel.addReaction(message, emojiView.text.toString())
                popupWindow.dismiss()
            }
        }

        picker.emojiMore.setOnClickListener {
            popupWindow.dismiss()
            showMoreEmojiDialog(message)
        }

        popupWindow.showAsDropDown(anchorView)
    }

    private fun showMoreEmojiDialog(message: Message) {
        val dialog = BottomSheetDialog(this)
        val fullPicker = LayoutFullEmojiPickerBinding.inflate(layoutInflater)

        // Content height = 65% of the screen.
        fullPicker.root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.65).toInt()
        )

        fullPicker.emojiPicker.setOnEmojiPickedListener { emojiViewItem ->
            viewModel.addReaction(message, emojiViewItem.emoji)
            dialog.dismiss()
        }

        dialog.setContentView(fullPicker.root)
        dialog.show()

        dialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            // Let the emoji grid scroll without the sheet stealing the drag.
            isDraggable = false
        }
    }

    private fun showDeleteConfirmationDialog(message: Message) {
        AlertDialog.Builder(this)
            .setTitle("Delete message?")
            .setMessage("Are you sure you want to delete this message? This action cannot be undone.")
            .setPositiveButton("Delete") { dialog, _ ->
                viewModel.onEvents(ChatEvents.DeleteMessage(message))
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    // ═════════════════════════════════════════════════════════════════════
    // Swipe-to-reply (behaviour unchanged)
    // ═════════════════════════════════════════════════════════════════════

    private fun setupSwipeToReply() {
        val density = resources.displayMetrics.density
        val maxSwipePx = 96f * density      // furthest the bubble can travel
        val triggerPx = 56f * density       // distance needed to trigger a reply
        val iconSizePx = (24f * density).toInt()

        val replyIcon = ContextCompat.getDrawable(this, R.drawable.ic_reply)?.mutate()

        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {

            private var triggered = false
            private var hapticFired = false

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            // Messages can be swiped, date headers cannot.
            override fun getSwipeDirs(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ): Int {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return 0
                return when (chatAdapter.currentList[position]) {
                    is ChatListItem.MessageItem -> super.getSwipeDirs(recyclerView, viewHolder)
                    is ChatListItem.DateHeader -> 0
                }
            }

            // The swipe never "completes", so ItemTouchHelper always plays its return animation.
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = Float.MAX_VALUE
            override fun getSwipeEscapeVelocity(defaultValue: Float) = Float.MAX_VALUE
            override fun getSwipeVelocityThreshold(defaultValue: Float) = Float.MAX_VALUE
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

            override fun getAnimationDuration(
                recyclerView: RecyclerView,
                animationType: Int,
                animateDx: Float,
                animateDy: Float
            ): Long = 250L

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState != ItemTouchHelper.ACTION_STATE_SWIPE) {
                    super.onChildDraw(
                        c,
                        recyclerView,
                        viewHolder,
                        dX,
                        dY,
                        actionState,
                        isCurrentlyActive
                    )
                    return
                }

                // Rubber-band: follows the finger, then resists toward maxSwipePx.
                val raw = dX.coerceAtLeast(0f)
                val limitedDx = maxSwipePx * (1f - exp(-raw / maxSwipePx))
                val progress = (limitedDx / triggerPx).coerceIn(0f, 1f)

                if (isCurrentlyActive) {
                    triggered = limitedDx >= triggerPx
                    if (triggered && !hapticFired) {
                        hapticFired = true
                        viewHolder.itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    } else if (!triggered) {
                        hapticFired = false
                    }
                } else if (triggered) {
                    // Finger released after passing the threshold -> reply.
                    triggered = false
                    val position = viewHolder.bindingAdapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        val item = chatAdapter.currentList[position]
                        if (item is ChatListItem.MessageItem &&
                            !item.message.isDeleted &&
                            item.message.status == MessageStatus.SENT
                        ) {
                            // post: never touch views in the middle of a draw pass
                            recyclerView.post { showReplyPreview(item.message) }
                        }
                    }
                }

                // Reply icon fades and scales in, centred in the revealed space.
                replyIcon?.let { icon ->
                    val itemView = viewHolder.itemView
                    val size = (iconSizePx * (0.6f + 0.4f * progress)).toInt()
                    val cx = itemView.left + limitedDx / 2f
                    val cy = itemView.top + itemView.height / 2f
                    icon.setBounds(
                        (cx - size / 2f).toInt(), (cy - size / 2f).toInt(),
                        (cx + size / 2f).toInt(), (cy + size / 2f).toInt()
                    )
                    icon.alpha = (255 * progress).toInt()
                    icon.draw(c)
                }

                super.onChildDraw(
                    c,
                    recyclerView,
                    viewHolder,
                    limitedDx,
                    dY,
                    actionState,
                    isCurrentlyActive
                )
            }

            override fun clearView(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ) {
                super.clearView(recyclerView, viewHolder)
                triggered = false
                hapticFired = false
            }
        }

        ItemTouchHelper(callback).attachToRecyclerView(binding.chatMessagesRecyclerView)
    }

    // ═════════════════════════════════════════════════════════════════════
    // Reply preview
    // ═════════════════════════════════════════════════════════════════════

    private fun setupReplyUi() {
        // Smooth layout shift when the preview appears or disappears.
        (binding.replyPreview.parent as? ViewGroup)?.layoutTransition =
            LayoutTransition().apply { enableTransitionType(LayoutTransition.CHANGING) }

        // Registered once here (it used to be registered twice in onCreate).
        binding.cancelReplyButton.setOnClickListener { hideReplyPreview() }
    }

    private fun showReplyPreview(message: Message) {
        selectedReplyMessage = message

        binding.replySenderName.text =
            if (message.senderId == currentUserId) "You" else otherUserName
        binding.replyMessageText.text = message.previewText

        val preview = binding.replyPreview

        if (preview.visibility == View.VISIBLE) {
            // Already showing (user swiped another message): quick crossfade.
            preview.animate().cancel()
            preview.alpha = 0.4f
            preview.animate().alpha(1f).setDuration(150L).start()
            return
        }

        preview.apply {
            animate().cancel()
            alpha = 0f
            translationY = 24f * resources.displayMetrics.density
            visibility = View.VISIBLE
            animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator(1.5f))
                .start()
        }

        binding.messageInput.requestFocus()
    }

    private fun hideReplyPreview() {
        selectedReplyMessage = null

        binding.replyPreview.animate().cancel()
        binding.replyPreview.animate()
            .alpha(0f)
            .translationY(16f * resources.displayMetrics.density)
            .setDuration(180L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                binding.replyPreview.visibility = View.GONE
                binding.replyPreview.alpha = 1f
                binding.replyPreview.translationY = 0f
            }
            .start()
    }


    private fun launchCamera(forVideo: Boolean) {
        val uri = createMediaStoreUri(forVideo)
        if (uri == null) {
            Toast.makeText(this, "Couldn't prepare storage", Toast.LENGTH_SHORT).show()
            return
        }
        pendingCameraUri = uri

        try {
            if (forVideo) recordVideoLauncher.launch(uri) else takePhotoLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            contentResolver.delete(uri, null, null) // don't leave an empty entry behind
            pendingCameraUri = null
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show()
        }
    }

    /** Reserves an (empty) gallery entry; the camera app fills it with the capture. */
    private fun createMediaStoreUri(forVideo: Boolean): Uri? {
        val name = "SocialApp_${System.currentTimeMillis()}"

        val values = ContentValues().apply {
            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                if (forVideo) "$name.mp4" else "$name.jpg"
            )
            put(MediaStore.MediaColumns.MIME_TYPE, if (forVideo) "video/mp4" else "image/jpeg")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val folder =
                    if (forVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/SocialApp")

            }
        }

        val collection = if (forVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        return contentResolver.insert(collection, values)
    }

    private fun onCameraResult(saved: Boolean) {
        val uri = pendingCameraUri

        pendingCameraUri = null
        if (uri == null) return

        val size = runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull()

        val captured = saved || (size ?: 0L) > 0L

        if (!captured) {
            // contentResolver.delete(uri, null, null)   // disabled while testing
            return
        }

        mediaComposeLauncher.launch(MediaComposeActivity.createIntent(this, listOf(uri)))
    }
}
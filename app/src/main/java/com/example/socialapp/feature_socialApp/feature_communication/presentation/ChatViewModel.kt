package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.data.repository.UserPresenceRepository
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.BlockUserUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.UnblockUserUseCase
import com.example.socialapp.feature_socialApp.feature_communication.data.work.MediaFileStore
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationError
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationException
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.ChatListItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadState
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageFailureType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.AddOrUpdateMessageReactionUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.DeleteMessageReactionUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.DeleteMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.EditMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetCurrentUserIdUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetMessageIdUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ObserveMessageReactionUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ObserveMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ObserveOtherUserAccountUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.SendMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.UploadMediaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase,
    private val observeMessageUseCase: ObserveMessageUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val getMessageIdUseCase: GetMessageIdUseCase,
    private val userPresenceRepository: UserPresenceRepository,
    private val deleteMessageUseCase: DeleteMessageUseCase,
    private val editMessageUseCase: EditMessageUseCase,
    private val addOrUpdateMessageReactionUseCase: AddOrUpdateMessageReactionUseCase,
    private val deleteMessageReactionUseCase: DeleteMessageReactionUseCase,
    private val observeMessageReactionUseCase: ObserveMessageReactionUseCase,
    private val uploadMediaUseCase: UploadMediaUseCase,
    private val observeOtherUserAccountUseCase: ObserveOtherUserAccountUseCase,
    private val blockUserUseCase: BlockUserUseCase,
    private val unblockUserUseCase: UnblockUserUseCase,
    private val mediaFileStore: MediaFileStore,
    observeBlockedUserIdsUseCase: ObserveBlockedUserIdsUseCase
) : ViewModel() {

    // ═════════════════════════════════════════════════════════════════════
    // 1. UI STATE AND ONE-TIME EVENTS
    // ═════════════════════════════════════════════════════════════════════

    private val _uiState = MutableStateFlow(ChatState())
    val uiState = _uiState.asStateFlow()

    private val _editingMessage = MutableStateFlow<Message?>(null)
    val editingMessage = _editingMessage.asStateFlow()

    private val _events = Channel<ChatEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTime(event: ChatEvents) {
        viewModelScope.launch { _events.send(event) }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 2. SOURCES OF TRUTH (the only mutable state in this class)
    // ═════════════════════════════════════════════════════════════════════

    private val receiverId = MutableStateFlow("")

    /** Optimistic messages not yet confirmed by Firestore. */
    private val localMessages = MutableStateFlow<List<Message>>(emptyList())

    /** Temporary replacements for edit/delete in progress (or failed). */
    private val messageOverride = MutableStateFlow<Map<String, Message>>(emptyMap())

    /**
     * messageId -> one MediaUploadItem per attachment.
     * This is the single place that knows the local URIs AND their upload
     * states (it replaces the old pendingMedia map, which duplicated the URIs).
     */
    private val mediaUploads =
        MutableStateFlow<Map<String, List<MediaUploadItem>>>(emptyMap())

    // Guards against double work for the same message.
    private val activeMediaUploadMessageIds = mutableSetOf<String>()
    private val activeSendMessageIds = mutableSetOf<String>()

    // ═════════════════════════════════════════════════════════════════════
    // 3. DERIVED STATE (Firestore + local + overrides -> chat list)
    // ═════════════════════════════════════════════════════════════════════

    @OptIn(ExperimentalCoroutinesApi::class)
    private val firestoreMessages: StateFlow<List<Message>> = receiverId
        .filter { it.isNotBlank() }
        .flatMapLatest { id -> observeMessageUseCase(id) } // cancels the previous collection
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** Firestore messages, each combined with its own reactions. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesWithReactions: StateFlow<List<Message>> = firestoreMessages
        .flatMapLatest { messages ->
            if (messages.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(
                    messages.map { message ->
                        observeMessageReactionUseCase(message)
                            .map { reactions -> message.copy(reactions = reactions) }
                    }
                ) { updated -> updated.toList() }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /**
     * A local message is dropped once the SAME list that combinedMessages uses
     * (messagesWithReactions) contains it. Dropping it any earlier would make
     * the message vanish for a moment; any later would show it twice.
     *
     * mediaUploads is deliberately NOT cleared here: the sender keeps drawing
     * the local thumbnails, so the tile does not flicker when it switches to
     * the remote copy. It is freed when the ViewModel is cleared.
     */
    init {
        viewModelScope.launch {
            messagesWithReactions.collect { confirmed ->
                val confirmedIds = confirmed.map { it.messageId }.toSet()
                localMessages.update { local ->
                    local.filter { it.messageId !in confirmedIds }
                }
            }
        }
    }

    private val combinedMessages: StateFlow<List<Message>> = combine(
        messagesWithReactions,
        localMessages,
        messageOverride
    ) { remote, local, overrides ->
        val remoteIds = remote.map { it.messageId }.toSet()

        (remote + local.filter { it.messageId !in remoteIds })
            .map { overrides[it.messageId] ?: it }
            .sortedBy { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val chatListItems: StateFlow<List<ChatListItem>> = combine(
        combinedMessages,
        mediaUploads
    ) { messages, uploads ->
        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        var previousDate: String? = null

        buildList {
            for (message in messages) {
                val currentDate = dateFormat.format(Date(message.timestamp))
                if (currentDate != previousDate) {
                    add(ChatListItem.DateHeader(currentDate))
                    previousDate = currentDate
                }
                add(
                    ChatListItem.MessageItem(
                        message = message,
                        mediaUploadItems = uploads[message.messageId].orEmpty()
                    )
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val otherUserStatus: StateFlow<String> = receiverId
        .flatMapLatest { id ->
            val statusFlow =
                if (id.isBlank()) flowOf("offline")
                else userPresenceRepository.observeOtherUserStatus(id)
            statusFlow.catch { emit("offline") }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "offline")


    // Does the other person's account still exist? Starts as "yes" so the chat is usable while we check.
    @OptIn(ExperimentalCoroutinesApi::class)
    val otherUserAccountExists: StateFlow<Boolean> = receiverId
        .filter { it.isNotBlank() }
        .flatMapLatest { id -> observeOtherUserAccountUseCase(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // Did I block this person? Then the input bar gives way to a banner.
    val isOtherUserBlocked: StateFlow<Boolean> =
        combine(receiverId, observeBlockedUserIdsUseCase()) { id, blockedIds -> id in blockedIds }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private var blockInProgress = false

    fun setBlocked(block: Boolean) {
        val userId = receiverId.value
        if (userId.isBlank() || blockInProgress) return
        blockInProgress = true

        viewModelScope.launch {
            val result = if (block) blockUserUseCase(userId) else unblockUserUseCase(userId)
            blockInProgress = false
            if (result.isFailure) sendOneTime(ChatEvents.OneTimeEvents.BlockFailed)
            // On success, isOtherUserBlocked changes and the banner appears or disappears
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 4. EVENTS ENTRY POINT
    // ═════════════════════════════════════════════════════════════════════

    fun getCurrentUserId(): String = getCurrentUserIdUseCase()

    private val currentId: String = getCurrentUserId()

    private fun getMessageId(receiverId: String): String = getMessageIdUseCase(receiverId)

    fun onEvents(event: ChatEvents) {
        when (event) {
            ChatEvents.OneTimeEvents.OnMenuCopyClicked ->
                sendOneTime(ChatEvents.OneTimeEvents.OnMenuCopyClicked)

            is ChatEvents.MakeMessage ->
                _uiState.update { it.copy(messageText = event.message) }

            is ChatEvents.SendMessage -> handleSendMessage(event.message)

            is ChatEvents.ObserveMessages -> receiverId.value = event.receiverId

            is ChatEvents.DeleteMessage -> deleteMessage(event.message)

            is ChatEvents.OpenOtherUserProfile -> {
                // A deleted user has no profile to open, and the profile screen would crash on it
                if (otherUserAccountExists.value) sendOneTime(ChatEvents.OpenOtherUserProfile(event.receiverId))
            }


            else -> Unit
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 5. TEXT MESSAGES (send / edit)
    // ═════════════════════════════════════════════════════════════════════

    private fun handleSendMessage(draft: Message) {
        val text = draft.text.trim()
        if (text.isBlank()) return

        val editing = _editingMessage.value
        if (editing != null) submitEdit(editing, text) else sendTextMessage(draft, text)

        _uiState.update { it.copy(messageText = "") }
    }

    private fun sendTextMessage(draft: Message, text: String) {
        val messageId = getMessageId(draft.receiverId)

        // `draft.copy` keeps the reply fields the Activity filled in.
        val newMessage = draft.copy(
            messageId = messageId,
            senderId = currentId,
            text = text,
            timestamp = System.currentTimeMillis(),
            status = MessageStatus.SENDING
        )

        localMessages.update { it + newMessage }
        sendMessageToFirestore(messageId)
    }

    private fun submitEdit(original: Message, newText: String) {
        val edited = original.copy(text = newText, isEdited = true)

        // BUG FIX: the editing state was never cleared, so every later
        // message the user typed was treated as another edit.
        _editingMessage.value = null

        messageOverride.update { it + (edited.messageId to edited) }
        performEdit(edited)
    }

    fun startEditing(message: Message) {
        if (!message.isDeleted) _editingMessage.value = message
    }

    /** BUG FIX: the old EDIT retry called SendMessage, which created a NEW message. */
    fun retryEditMessage(failed: Message) {
        val retrying = failed.copy(
            status = MessageStatus.SENDING,
            messageFailureType = MessageFailureType.NONE
        )
        messageOverride.update { it + (retrying.messageId to retrying) }
        performEdit(retrying)
    }

    private fun performEdit(message: Message) {
        val messageId = message.messageId
        viewModelScope.launch {
            try {
                editMessageUseCase(message.text, message.receiverId, messageId)
                messageOverride.update { it - messageId }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("edit message $messageId", e)
                messageOverride.update {
                    it + (messageId to message.copy(
                        status = MessageStatus.FAILED,
                        // BUG FIX: the catch-all branch used to say DELETE.
                        messageFailureType = MessageFailureType.EDIT
                    ))
                }
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 6. FIRESTORE SEND (shared by text and media messages)
    // ═════════════════════════════════════════════════════════════════════

    /**
     * Sends the CURRENT version of the local message, read from localMessages
     * (never a stale parameter). A media message therefore carries the
     * mediaItems that finishMediaMessage attached just before calling this.
     *
     * The guard stops two concurrent sends of the same messageId. The
     * repository's transaction is also idempotent, so a retry after an
     * uncertain network result cannot double-count unread messages.
     */
    private fun sendMessageToFirestore(messageId: String) {
        if (!activeSendMessageIds.add(messageId)) return

        val message = localMessages.value.firstOrNull { it.messageId == messageId }
        if (message == null) {
            activeSendMessageIds.remove(messageId)
            return
        }

        updateLocalMessage(messageId) {
            it.copy(status = MessageStatus.SENDING, messageFailureType = MessageFailureType.NONE)
        }

        viewModelScope.launch {
            try {
                sendMessageUseCase(message)
                updateLocalMessage(messageId) {
                    it.copy(status = MessageStatus.SENT, messageFailureType = MessageFailureType.NONE)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CommunicationException) {
                logFailure("send message $messageId", e)
                if (e.communicationError == CommunicationError.RecipientDeleted) {
                    // This message can never be delivered, so a Retry button would only fail again.
                    // Remove it. The banner already tells the user why.
                    localMessages.update { list -> list.filter { it.messageId != messageId } }
                } else {
                    markSendFailed(messageId)
                    if (e.communicationError == CommunicationError.Unauthenticated) {
                        sendOneTime(ChatEvents.OneTimeEvents.UnauthenticatedUserToLogin)
                    }
                }
            } catch (e: Exception) {
                logFailure("send message $messageId", e)
                // BUG FIX: this branch used to set FAILED without a failure type,
                // which hid the retry button in the UI.
                markSendFailed(messageId)
            } finally {
                activeSendMessageIds.remove(messageId)
            }
        }
    }

    private fun markSendFailed(messageId: String) {
        updateLocalMessage(messageId) {
            it.copy(status = MessageStatus.FAILED, messageFailureType = MessageFailureType.SEND)
        }
    }

    /**
     * One retry entry point for every "send" failure.
     *
     *  - text only                       -> send to Firestore again
     *  - media, some upload failed       -> upload ONLY the incomplete ones, then send
     *  - media, uploads OK, send failed  -> no upload happens (all COMPLETED are
     *                                       skipped), the stored URLs are re-sent
     *
     * Cases 2 and 3 are the same code path on purpose: startMediaUpload skips
     * completed items and always ends in finishMediaMessage.
     */
    fun retrySendMessage(failedMessage: Message) {
        val messageId = failedMessage.messageId
        val uploads = mediaUploads.value[messageId]

        if (uploads.isNullOrEmpty()) {
            sendMessageToFirestore(messageId)
        } else {
            updateLocalMessage(messageId) {
                it.copy(status = MessageStatus.SENDING, messageFailureType = MessageFailureType.NONE)
            }
            startMediaUpload(messageId)
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 7. MEDIA MESSAGES (local preview -> Cloudinary -> Firestore)
    // ═════════════════════════════════════════════════════════════════════

    /** Called when the user taps Send in the media composer. */
    fun sendMediaMessage(localMediaItems: List<LocalMediaItem>, caption: String) {

        val currentReceiverId = receiverId.value
        if (localMediaItems.isEmpty() || currentReceiverId.isBlank()) return

        // ONE id, reused for the optimistic message, the upload tracking,
        // the Firestore document, and every retry.
        val messageId = getMessageId(currentReceiverId)

        // Upload tracking first, message second, so the very first frame that
        // contains the message already has its tiles.
        mediaUploads.update { current ->
            current + (messageId to localMediaItems.map { MediaUploadItem(localMedia = it) })
        }

        localMessages.update { current ->
            current + Message(
                messageId = messageId,
                senderId = currentId,
                receiverId = currentReceiverId,
                text = caption.trim(),
                mediaItems = emptyList(), // remote URLs do not exist yet
                status = MessageStatus.SENDING,
                timestamp = System.currentTimeMillis()
            )
        }

        startMediaUpload(messageId)
    }

    private fun startMediaUpload(messageId: String) {
        if (!activeMediaUploadMessageIds.add(messageId)) return

        viewModelScope.launch {
            try {
                uploadPendingMedia(messageId)
                finishMediaMessage(messageId)
            } finally {
                activeMediaUploadMessageIds.remove(messageId)
            }
        }
    }

    /** Uploads attachments one by one, skipping those already on Cloudinary. */
    private suspend fun uploadPendingMedia(messageId: String) {
        val count = mediaUploads.value[messageId]?.size ?: return

        for (index in 0 until count) {
            val item = mediaUploads.value[messageId]?.getOrNull(index) ?: continue
            if (item.isUploaded) continue // keep the URL we already have

            updateUploadItem(messageId, index) { it.copy(uploadState = MediaUploadState.UPLOADING) }

            val outcome: Result<String> = try {
                uploadMediaUseCase(item.localMedia)
            } catch (e: CancellationException) {
                updateUploadItem(messageId, index) { it.copy(uploadState = MediaUploadState.FAILED) }
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            outcome
                .onSuccess { url ->
                    updateUploadItem(messageId, index) {
                        it.copy(remoteUrl = url, uploadState = MediaUploadState.COMPLETED)
                    }
                }
                .onFailure { error ->
                    logFailure("upload media $index of $messageId", error)
                    updateUploadItem(messageId, index) {
                        it.copy(uploadState = MediaUploadState.FAILED)
                    }
                }
        }
    }

    /**
     * Copies every attachment into app storage and swaps the item's Uri to the
     * copy. Items that are already copies are skipped, so a retry never copies
     * twice. Returns false if any copy fails.
     */
    private suspend fun copyMediaToAppStorage(messageId: String): Boolean {
        val count = mediaUploads.value[messageId]?.size ?: return false

        for (index in 0 until count) {
            val item = mediaUploads.value[messageId]?.getOrNull(index) ?: continue
            if (mediaFileStore.isAppCopy(item.localMedia)) continue

            try {
                val copied = mediaFileStore.copyToAppStorage(item.localMedia)
                updateUploadItem(messageId, index) { it.copy(localMedia = copied) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("copy media $index of $messageId", e)
                return false
            }
        }
        return true
    }

    /**
     * Only runs the Firestore step when EVERY attachment is uploaded.
     * Otherwise the message is marked FAILED/SEND so the retry button appears
     * (before, it stayed on "sending" forever).
     */
    private fun finishMediaMessage(messageId: String) {
        val uploads = mediaUploads.value[messageId]

        if (uploads.isNullOrEmpty() || !uploads.all { it.isUploaded }) {
            markSendFailed(messageId)
            return
        }

        val finalMediaItems = uploads.map { upload ->
            MediaItem(url = upload.remoteUrl.orEmpty(), type = upload.localMedia.type)
        }

        updateLocalMessage(messageId) { it.copy(mediaItems = finalMediaItems) }
        sendMessageToFirestore(messageId)
    }

    // ═════════════════════════════════════════════════════════════════════
    // 8. DELETE
    // ═════════════════════════════════════════════════════════════════════

    private fun deleteMessage(message: Message) {
        val messageId = message.messageId

        messageOverride.update {
            it + (messageId to message.copy(
                status = MessageStatus.DELETING,
                messageFailureType = MessageFailureType.NONE
            ))
        }

        viewModelScope.launch {
            try {
                deleteMessageUseCase(messageId, message.receiverId)
                messageOverride.update { it - messageId }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure("delete message $messageId", e)
                messageOverride.update {
                    it + (messageId to message.copy(
                        status = MessageStatus.FAILED,
                        messageFailureType = MessageFailureType.DELETE
                    ))
                }
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 9. REACTIONS (Firestore offline persistence handles the optimism)
    // ═════════════════════════════════════════════════════════════════════

    fun addReaction(message: Message, emoji: String) =
        launchReactionOperation("add reaction ${message.messageId}") {
            addOrUpdateMessageReactionUseCase(message, emoji)
        }

    fun deleteMessageReaction(message: Message) =
        launchReactionOperation("delete reaction ${message.messageId}") {
            deleteMessageReactionUseCase(message)
        }

    private fun launchReactionOperation(label: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: CommunicationException) {
                if (e.communicationError == CommunicationError.Unauthenticated) {
                    sendOneTime(ChatEvents.OneTimeEvents.UnauthenticatedUserToLogin)
                } else {
                    logFailure(label, e)
                }
            } catch (e: Exception) {
                logFailure(label, e)
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 10. SMALL STATE HELPERS
    // ═════════════════════════════════════════════════════════════════════

    private fun updateLocalMessage(messageId: String, transform: (Message) -> Message) {
        localMessages.update { list ->
            list.map { if (it.messageId == messageId) transform(it) else it }
        }
    }

    private fun updateUploadItem(
        messageId: String,
        index: Int,
        transform: (MediaUploadItem) -> MediaUploadItem
    ) {
        mediaUploads.update { current ->
            val items = current[messageId] ?: return@update current
            if (index !in items.indices) return@update current

            current + (messageId to items.toMutableList().also { it[index] = transform(it[index]) })
        }
    }

    private fun logFailure(what: String, error: Throwable) {
        val detail = (error as? CommunicationException)?.communicationError ?: error
        Log.e("ChatViewModel", "Failed to $what: $detail", error)
    }
}
package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ForwardMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetMessageIdUseCase
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import com.example.socialapp.feature_socialApp.feature_conversations.domain.use_case.ObserveConversationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers:
// androidx.lifecycle.SavedStateHandle, androidx.lifecycle.ViewModel, androidx.lifecycle.viewModelScope,
// dagger.hilt.android.lifecycle.HiltViewModel, kotlinx.coroutines.async, kotlinx.coroutines.awaitAll,
// kotlinx.coroutines.CancellationException, kotlinx.coroutines.channels.Channel,
// kotlinx.coroutines.flow.*, javax.inject.Inject

/** One row in the sheet: a person you already chat with, ticked or not. */
data class ForwardTarget(
    val userId: String,
    val name: String,
    val imageUrl: String?,
    val isSelected: Boolean
)

data class ForwardUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val targets: List<ForwardTarget> = emptyList(),
    val selectedCount: Int = 0,
    val isSending: Boolean = false
)

sealed interface ForwardEvent {
    data class AllSent(val count: Int) : ForwardEvent
    data class SomeFailed(val failedCount: Int) : ForwardEvent
}

@HiltViewModel
class ForwardViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle, // Hilt fills it with the bottom sheet's arguments
    observeConversationUseCase: ObserveConversationUseCase,
    private val getMessageIdUseCase: GetMessageIdUseCase,
    private val forwardMessageUseCase: ForwardMessageUseCase,
    private val observeBlockedUserIdsUseCase: ObserveBlockedUserIdsUseCase
) : ViewModel() {

    /** The message being forwarded, rebuilt from the sheet's arguments. */
    private val original: Message = run {
        val urls = savedStateHandle.get<ArrayList<String>>(ForwardBottomSheet.ARG_MEDIA_URLS).orEmpty()
        val types = savedStateHandle.get<ArrayList<String>>(ForwardBottomSheet.ARG_MEDIA_TYPES).orEmpty()

        Message(
            text = savedStateHandle.get<String>(ForwardBottomSheet.ARG_TEXT).orEmpty(),
            mediaItems = urls.zip(types).map { (url, type) ->
                MediaItem(
                    url,
                    MediaType.valueOf(type)
                )
            }
        )
    }

    private data class Loaded(val conversations: List<Conversation>, val failed: Boolean)

    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val isSending = MutableStateFlow(false)

    /**
     * receiverId -> id of the new message. Kept until that send succeeds, so a
     * retry after a timeout reuses the id and cannot create a duplicate.
     */
    private val newMessageIds = mutableMapOf<String, String>()

    private val _events = Channel<ForwardEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // flow { emitAll(...) } also catches an exception thrown while creating the flow.
    private val conversations: Flow<Loaded> = flow { emitAll(observeConversationUseCase()) }
        .combine(observeBlockedUserIdsUseCase()) { list, blocked ->
            list.filterNot { it.otherUserId in blocked }
        }
        .map { list ->
            Loaded(
                conversations = list
                    .filter { it.otherUserId.isNotBlank() }
                    .distinctBy { it.otherUserId }
                    .sortedByDescending { it.textTime }, // most recent chat first
                failed = false
            )
        }
        .catch { emit(Loaded(emptyList(), failed = true)) }

    val uiState: StateFlow<ForwardUiState> = combine(
        conversations,
        selectedIds,
        isSending
    ) { loaded, selected, sending ->
        ForwardUiState(
            isLoading = false,
            loadFailed = loaded.failed,
            targets = loaded.conversations.map {
                ForwardTarget(
                    userId = it.otherUserId,
                    name = it.userName,
                    imageUrl = it.imagePicUrl,
                    isSelected = it.otherUserId in selected
                )
            },
            selectedCount = selected.size,
            isSending = sending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ForwardUiState()
    )

    fun toggle(userId: String) {
        if (isSending.value) return
        selectedIds.update { if (userId in it) it - userId else it + userId }
    }

    fun send() {
        val receivers = selectedIds.value
        if (receivers.isEmpty() || isSending.value) return
        isSending.value = true

        viewModelScope.launch {
            // All sends run at the same time; one failure does not stop the others.
            val failed = receivers
                .map { receiverId -> async { receiverId to forwardTo(receiverId) } }
                .awaitAll()
                .filter { (_, succeeded) -> !succeeded }
                .map { (receiverId, _) -> receiverId }
                .toSet()

            // Only the failed people stay ticked, so tapping Send again retries just them.
            selectedIds.value = failed
            isSending.value = false

            _events.send(
                if (failed.isEmpty()) ForwardEvent.AllSent(receivers.size)
                else ForwardEvent.SomeFailed(failed.size)
            )
        }
    }

    private suspend fun forwardTo(receiverId: String): Boolean =
        try {
            val messageId = newMessageIds.getOrPut(receiverId) { getMessageIdUseCase(receiverId) }
            forwardMessageUseCase(original, receiverId, messageId)
            newMessageIds.remove(receiverId)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ForwardViewModel", "Failed to forward message", e)
            false
        }
}
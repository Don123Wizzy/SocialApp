package com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers:
import android.util.Patterns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetCurrentUserIdUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ObserveMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem

// kotlinx.coroutines.flow.*, javax.inject.Inject

/** One photo or video in the "Media" tab. */
data class ChatMediaEntry(
    val item: MediaItem,
    val messageId: String,
    val timestamp: Long
)

/** One link in the "Links" tab. */
data class ChatLinkEntry(
    val url: String,
    val messageId: String,
    val senderId: String,
    val timestamp: Long
)

/**
 * Builds the "Media, links and files" lists from the conversation's messages.
 *
 * Files are not here yet because the app cannot send documents. Once it can,
 * a third list belongs next to media and links.
 */
@HiltViewModel
class ChatMediaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMessageUseCase: ObserveMessageUseCase,
    getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    val currentUserId: String = getCurrentUserIdUseCase()

    private val otherUserId: String =
        requireNotNull(savedStateHandle.get<String>(ChatMediaActivity.EXTRA_OTHER_USER_ID)) {
            "Missing other user id"
        }

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab

    fun selectTab(position: Int) {
        _selectedTab.value = position
    }

    // Newest first, deleted messages excluded.
    private val messages: Flow<List<Message>> = observeMessageUseCase(otherUserId)
        .catch { emit(emptyList()) }
        .map { list -> list.filter { !it.isDeleted }.sortedByDescending { it.timestamp } }

    val media: StateFlow<List<ChatMediaEntry>> = messages
        .map { list ->
            list.flatMap { message ->
                message.mediaItems.map { ChatMediaEntry(it, message.messageId, message.timestamp) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val links: StateFlow<List<ChatLinkEntry>> = messages
        .map { list ->
            list.flatMap { message ->
                extractLinks(message.text).map {
                    ChatLinkEntry(it, message.messageId, message.senderId, message.timestamp)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun extractLinks(text: String): List<String> {
        val matcher = Patterns.WEB_URL.matcher(text)
        val found = mutableListOf<String>()
        while (matcher.find()) found.add(matcher.group())
        return found.distinct()
    }
}
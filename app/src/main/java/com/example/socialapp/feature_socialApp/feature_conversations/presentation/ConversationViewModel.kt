package com.example.socialapp.feature_socialApp.feature_conversations.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationError
import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationException
import com.example.socialapp.feature_socialApp.feature_conversations.domain.use_case.ObserveConversationUseCase
import com.example.socialapp.feature_socialApp.feature_conversations.domain.use_case.ResetUnreadCountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConversationViewModel @Inject constructor(
    private val observeConversationUseCase: ObserveConversationUseCase,
    private val resetUnreadCountUseCase: ResetUnreadCountUseCase
) : ViewModel() {

    private val _events = Channel<ConversationEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    fun sendOneTimeEvent(events: ConversationEvents) {
        viewModelScope.launch {
            _events.send(events)
        }
    }

    private val retryTrigger = MutableStateFlow(0)
    private val clearedUnreadCounts = MutableStateFlow<Set<String>>(emptySet())


    fun onEvents(events: ConversationEvents) {
        when (events) {
            ConversationEvents.NavigateToLogin -> {
                sendOneTimeEvent(ConversationEvents.NavigateToLogin)

            }

            ConversationEvents.NavigateToDiscoverScreen -> {
                sendOneTimeEvent(ConversationEvents.NavigateToDiscoverScreen)
            }

            is ConversationEvents.NavigateToChatActivity -> {
                sendOneTimeEvent(ConversationEvents.NavigateToChatActivity(events.conversation))
            }
        }
    }

    val uiState: StateFlow<ConversationState> =
        retryTrigger
            .flatMapLatest {
                combine(
                    observeConversationUseCase(),
                    clearedUnreadCounts
                ) { conversations, clearedIds ->

                    val updatedConversations = conversations.map { conversation ->
                        if (conversation.conversationId in clearedIds) {
                            conversation.copy(unReadMessagesCount = 0)
                        } else {
                            conversation
                        }
                    }

                    ConversationState(
                        isLoading = false,
                        conversations = updatedConversations
                    )
                }
                    .catch { e ->
                        when (e) {
                            is ConversationException -> {
                                when (e.error) {
                                    is ConversationError.NetworkIssue -> {
                                        emit(
                                            ConversationState(
                                                isLoading = false,
                                                conversationError =
                                                    ConversationError.NetworkIssue
                                            )
                                        )
                                    }

                                    is ConversationError.UnidentifiedUser -> {
                                        emit(
                                            ConversationState(
                                                isLoading = false,
                                                conversationError =
                                                    ConversationError.UnidentifiedUser
                                            )
                                        )
                                    }

                                    is ConversationError.Unknown -> {
                                        emit(
                                            ConversationState(
                                                isLoading = false,
                                                conversationError =
                                                    ConversationError.Unknown
                                            )
                                        )
                                    }

                                    else -> {}
                                }
                            }

                            else -> {
                                emit(
                                    ConversationState(
                                        isLoading = false,
                                        conversationError =
                                            ConversationError.Unknown
                                    )
                                )
                            }
                        }
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ConversationState()
            )

    fun retry() {
        retryTrigger.update { it + 1 }
    }

    fun clearUnreadCount(conversationId: String) {
        clearedUnreadCounts.update { currentId ->
            currentId + conversationId
        }

        viewModelScope.launch {
            try {
                resetUnreadCountUseCase(conversationId)

                clearedUnreadCounts.update { currentIds ->
                    currentIds - conversationId
                }

            }catch (e: Exception){
                Log.e("ConversationViewModel", "Failed to reset unread count", e)
            }

        }

        // The function that update the count to zero in firestore
        // is called here

        //i think it is best to then clear here

    }

}
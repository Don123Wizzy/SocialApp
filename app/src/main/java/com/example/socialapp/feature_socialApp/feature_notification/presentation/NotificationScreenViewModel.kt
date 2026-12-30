package com.example.socialapp.feature_socialApp.feature_notification.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.feature_notification.domain.error.NotificationError
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationException
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationFailure
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.DeleteNotificationUseCase
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.MarkNotificationReadUseCase
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.ObserveNotificationsUseCase
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.ObserveUnreadCountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class NotificationScreenViewModel @Inject constructor(
    private val observeNotificationsUseCase: ObserveNotificationsUseCase,
    private val deleteNotificationUseCase: DeleteNotificationUseCase,
    private val markNotificationReadUseCase: MarkNotificationReadUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationScreenState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<NotificationUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // Latest list from Firestore, exactly as the server sent it
    private var latest: List<NotificationItem> = emptyList()
    private var observeJob: Job? = null

    // Swiped items waiting for their delete. Key = notification id.
    private val pendingDeletes = mutableMapOf<String, Job>()
    // Ids whose Firestore delete has already been sent (Undo is too late for these)
    private val committing = mutableSetOf<String>()

    init {
        observe()
    }


    fun onEvents(event: NotificationScreenEvent) {
        when (event) {
            is NotificationScreenEvent.NotificationSwiped -> onSwiped(event.notificationId)
            is NotificationScreenEvent.UndoDelete -> onUndo(event.notificationId)
            NotificationScreenEvent.Retry -> observe()
            is NotificationScreenEvent.NotificationClicked -> onClicked(event.item)
        }
    }


    private fun onClicked(item: NotificationItem) {
        if (!item.isRead) {
            viewModelScope.launch {
                markNotificationReadUseCase(item.id)
                    .onFailure { Log.w("NotificationVM", "Could not mark as read", it) }
            }
        }
        val destination = when (item.type) {
            NotificationType.FOLLOW -> NotificationUiEvent.OpenProfile(item.actorId)

            // LIKE: open the post only
            NotificationType.LIKE -> item.postId?.let { NotificationUiEvent.OpenPost(it) }

            // COMMENT: open the post AND its comment section, remembering which comment
            NotificationType.COMMENT, NotificationType.REPLY -> item.postId?.let {
                NotificationUiEvent.OpenPost(it, item.commentId, openComments = true)
            }
        }
        destination?.let { sendEvent(it) }
    }

    private fun observe() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, notificationError = NotificationError.None) }

        observeJob = viewModelScope.launch {
            observeNotificationsUseCase()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(isLoading = false, notificationError = throwable.toScreenError())
                    }
                }
                .collect { list ->
                    latest = list
                    publish()
                }
        }
    }

    // The screen list = what Firestore says, minus anything the user has swiped away
    private fun publish() {
        _uiState.update {
            it.copy(
                isLoading = false,
                notificationError = NotificationError.None,
                notifications = latest.filter { item -> item.id !in pendingDeletes }
            )
        }
    }

    private fun onSwiped(id: String) {
        if (pendingDeletes.containsKey(id)) return
        if (latest.none { it.id == id }) return

        pendingDeletes[id] = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            commitDelete(id)
        }
        publish()   // the row disappears now
        sendEvent(NotificationUiEvent.ShowUndoDelete(id))
    }

    private fun onUndo(id: String) {
        if (id in committing) return              // delete already sent, too late
        pendingDeletes.remove(id)?.cancel() ?: return
        publish()                                 // the row comes back in its original place
    }

    private suspend fun commitDelete(id: String) {
        committing += id
        val result = deleteNotificationUseCase(id)
        committing -= id
        pendingDeletes.remove(id)

        if (result.isFailure) {
            publish()                             // item is still in `latest`, so it returns
            sendEvent(NotificationUiEvent.ShowDeleteError)
        }
        // On success nothing to do: Firestore's next snapshot no longer contains it
    }

    // The user left the screen for good: finish deletes that were still counting down
    override fun onCleared() {
        pendingDeletes.keys
            .filter { it !in committing }
            .forEach { id -> appScope.launch { deleteNotificationUseCase(id) } }
    }

    private fun sendEvent(event: NotificationUiEvent) {
        viewModelScope.launch { _events.send(event) }

    }

    private fun Throwable.toScreenError(): NotificationError =
        when ((this as? NotificationException)?.failure) {
            NotificationFailure.NetworkIssue -> NotificationError.NetworkIssue
            else -> NotificationError.Unknown
        }

    companion object {
        const val UNDO_WINDOW_MS = 4_000L
    }
}
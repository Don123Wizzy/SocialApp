package com.example.socialapp.feature_socialApp.feature_communication.presentation.chat_search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetCurrentUserIdUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.ObserveMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers:
// androidx.lifecycle.SavedStateHandle, androidx.lifecycle.ViewModel, androidx.lifecycle.viewModelScope,
// dagger.hilt.android.lifecycle.HiltViewModel, kotlinx.coroutines.flow.*, javax.inject.Inject

/** One row of the results list. The query travels with it so the highlight can be drawn. */
data class SearchResultItem(
    val message: Message,
    val query: String
)

data class SearchUiState(
    val query: String = "",
    val results: List<SearchResultItem> = emptyList()
)

/**
 * Searches the conversation's messages (client-side).
 *
 * The chat already loads the whole conversation from Firestore, so searching
 * is just filtering that list. No extra Firestore query is needed.
 */
@HiltViewModel
class ChatSearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,          // Hilt fills it with the Activity's intent extras
    observeMessageUseCase: ObserveMessageUseCase,
    getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    val currentUserId: String = getCurrentUserIdUseCase()

    private val otherUserId: String =
        requireNotNull(savedStateHandle.get<String>(ChatSearchActivity.EXTRA_OTHER_USER_ID)) {
            "Missing other user id"
        }

    private val query = MutableStateFlow("")

    fun onQueryChanged(text: String) {
        query.value = text
    }

    val uiState: StateFlow<SearchUiState> = combine(
        observeMessageUseCase(otherUserId).catch { emit(emptyList()) },
        query
    ) { messages, rawQuery ->
        val needle = rawQuery.trim()

        if (needle.isEmpty()) {
            SearchUiState()
        } else {
            SearchUiState(
                query = needle,
                results = messages
                    .filter { !it.isDeleted && it.text.contains(needle, ignoreCase = true) }
                    .sortedByDescending { it.timestamp }          // newest match first
                    .map { SearchResultItem(it, needle) }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )
}
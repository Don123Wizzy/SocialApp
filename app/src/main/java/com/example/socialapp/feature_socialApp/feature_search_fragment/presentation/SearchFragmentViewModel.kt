package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchError
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchErrorException
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.use_case.SearchUsersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// How long to wait after the last letter before searching
private const val TYPING_PAUSE_MS = 300L

@HiltViewModel
class SearchFragmentViewModel @Inject constructor(
    private val searchUsersUseCase: SearchUsersUseCase
) : ViewModel() {

    private val _events = Channel<SearchFragmentEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _uiState = MutableStateFlow(SearchFragmentState())
    val uiState = _uiState.asStateFlow()

    // The search that is waiting or running. Only one exists at a time.
    private var searchJob: Job? = null

    fun onEvents(events: SearchFragmentEvents) {
        when (events) {
            is SearchFragmentEvents.SearchInputText -> onTextChanged(events.searchInput)

            // Enter was pressed: search now, without waiting
            is SearchFragmentEvents.SearchUsers -> search(events.query, waitMs = 0)

            is SearchFragmentEvents.ClickSearchedUser ->
                viewModelScope.launch { _events.send(events) }
        }
    }

    private fun onTextChanged(text: String) {
        // The same text again (for example after a rotation): nothing new to search
        if (text == _uiState.value.searchInputText) return
        _uiState.update { it.copy(searchInputText = text) }

        if (text.isBlank()) {
            searchJob?.cancel()
            _uiState.update { it.copy(searchResultState = SearchResultState.Initial) }
        } else {
            search(text, waitMs = TYPING_PAUSE_MS)
        }
    }

    private fun search(query: String, waitMs: Long) {
        searchJob?.cancel()          // forget the search for the earlier letters

        searchJob = viewModelScope.launch {
            delay(waitMs)            // another letter within this time cancels us here

            // Keep the current results on screen while the next ones load, so the list doesn't flash
            if (_uiState.value.searchResultState !is SearchResultState.Success) {
                show(SearchResultState.IsLoading)
            }

            val result = try {
                SearchResultState.Success(searchUsersUseCase(query))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = (e as? SearchErrorException)?.errorMessage
                SearchResultState.Error(
                    if (reason == SearchError.NetworkIssue)
                        "Unable to connect. Check your internet connection."
                    else "Unable to perform search right now."
                )
            }
            show(result)
        }
    }

    private fun show(result: SearchResultState) {
        _uiState.update { it.copy(searchResultState = result) }
    }
}
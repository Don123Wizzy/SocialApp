package com.example.socialapp.feature_socialApp.feature_search_fragment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchError
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchErrorException
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.use_case.SearchUsersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class SearchFragmentViewModel @Inject constructor(
    private val searchUsersUseCase: SearchUsersUseCase
) : ViewModel() {

    private val _events = Channel<SearchFragmentEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()


    private fun sendOneTimeEvents(events: SearchFragmentEvents) {
        viewModelScope.launch {
            _events.send(events)
        }
    }


    private val _uiState = MutableStateFlow(SearchFragmentState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(events: SearchFragmentEvents) {
        when (events) {
            is SearchFragmentEvents.SearchInputText -> {
                _uiState.value = _uiState.value.copy(
                    searchInputText = events.searchInput
                )
                if (events.searchInput.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            searchResultState = SearchResultState.Initial
                        )
                    }
                }
            }
            is SearchFragmentEvents.ClickSearchedUser -> {
                sendOneTimeEvents(SearchFragmentEvents.ClickSearchedUser(events.user))
            }
            is SearchFragmentEvents.SearchUsers -> {
                viewModelScope.launch {
                    try {
                        _uiState.update { state ->
                            state.copy(
                                searchResultState = SearchResultState.IsLoading
                            )

                        }
                        val result = searchUsersUseCase(events.query)
                        _uiState.update { state ->
                            state.copy(
                                searchResultState = SearchResultState.Success(result)
                            )
                        }


                    } catch (e: Exception) {
                        when (e) { //"What TYPE of exception is this?"
                            is SearchErrorException -> { // it is a SearchErrorException
                                when (e.errorMessage) {
                                    SearchError.NetworkIssue -> {
                                        _uiState.update { state ->
                                            state.copy(
                                                searchResultState = SearchResultState.Error("Unable to connect. Check your internet connection.")
                                            )

                                        }
                                    }

                                    SearchError.PermissionIssue -> {
                                        _uiState.update { state ->
                                            state.copy(
                                                searchResultState = SearchResultState.Error("Unable to perform search right now.")
                                            )

                                        }

                                    }
                                }
                            }
                        }

                    }
                }
            }
        }

    }
}
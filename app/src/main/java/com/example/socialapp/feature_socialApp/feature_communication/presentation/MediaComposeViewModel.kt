package com.example.socialapp.feature_socialApp.feature_communication.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MediaComposeViewModel : ViewModel() {

    private val _events = Channel<MediaComposeEvents>()
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(event : MediaComposeEvents){
        viewModelScope.launch {
            _events.send(event)
        }
    }

    private val _uiState = MutableStateFlow(MediaComposeState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(event : MediaComposeEvents){
        when (event){
            is MediaComposeEvents.CaptionText -> {
               _uiState.update{ state ->
                   state.copy(
                       caption = event.text
                   )
               }
            }
            is MediaComposeEvents.SelectedMedia -> {
                _uiState.update { state ->
                    state.copy(
                        selectedMedia = event.media,
                        currentMediaIndex = 0
                    )
                }
            }
            is MediaComposeEvents.CurrentMediaChanged -> {
                _uiState.update { state ->
                    state.copy(currentMediaIndex = event.index)
                }
            }
            is MediaComposeEvents.AddMoreMedia -> {
                _uiState.update { state ->
                    state.copy(
                        selectedMedia = state.selectedMedia + event.media
                    )
                }
            }

            is MediaComposeEvents.DeleteMedia -> {
                _uiState.update { state ->
                    if (event.position !in state.selectedMedia.indices) {
                        return@update state
                    }

                    val updatedMedia = state.selectedMedia.toMutableList()
                    updatedMedia.removeAt(event.position)

                    state.copy(
                        selectedMedia = updatedMedia,
                        currentMediaIndex = when {
                            updatedMedia.isEmpty() -> 0
                            event.position >= updatedMedia.size -> updatedMedia.lastIndex
                            else -> event.position
                        }
                    )
                }
            }

        }
    }
}
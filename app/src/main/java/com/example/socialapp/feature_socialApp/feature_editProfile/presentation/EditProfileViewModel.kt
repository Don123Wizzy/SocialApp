package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.error.EditProfileError
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.error.EditProfileException
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.use_case.SaveEditUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    val saveEditUseCase: SaveEditUseCase
) : ViewModel() {

    private val _events = Channel<EditProfileEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(events: EditProfileEvents) {
        viewModelScope.launch {
            _events.send(events)
        }
    }

    private val _uiState = MutableStateFlow(EditProfileState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(events: EditProfileEvents) {
        when (events) {
            is EditProfileEvents.FullName -> {
                _uiState.value = _uiState.value.copy(
                    fullName = events.message
                )
            }

            is EditProfileEvents.JobTitle -> {
                _uiState.value = _uiState.value.copy(
                    jobTitle = events.message
                )
            }

            is EditProfileEvents.ShortBio -> {
                _uiState.value = _uiState.value.copy(
                    shortBio = events.message
                )
            }

            is EditProfileEvents.SaveButton -> {
                if (_uiState.value.isSaving) return
                _uiState.value = _uiState.value.copy(isSaving = true)

                viewModelScope.launch {
                    val state = _uiState.value
                    saveEditUseCase(state.fullName, state.jobTitle, state.shortBio).fold(
                        onSuccess = {
                            // isSaving stays true: the screen is about to close
                            sendOneTimeEvents(EditProfileEvents.FireStoreSavedProfileSuccessEvent("Profile Saved!"))
                        },
                        onFailure = {
                            _uiState.value = _uiState.value.copy(isSaving = false)
                            sendOneTimeEvents(
                                EditProfileEvents.FireStoreSavedProfileFailedEvent(
                                    "Couldn't save your profile. Please try again 😞"
                                )
                            )
                        }
                    )
                }
            }

            else -> {}

        }

    }

}
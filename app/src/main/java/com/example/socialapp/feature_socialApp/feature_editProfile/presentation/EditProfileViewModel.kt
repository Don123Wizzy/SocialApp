package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.use_case.GetProfileUseCase
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.use_case.SaveEditUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

private const val LOAD_TIMEOUT_MS = 10_000L

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val saveEditUseCase: SaveEditUseCase,
    private val getProfileUseCase: GetProfileUseCase
) : ViewModel() {

    private val _events = Channel<EditProfileEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _uiState = MutableStateFlow(EditProfileState())
    val uiState = _uiState.asStateFlow()

    // Runs once, so rotating the phone doesn't replace what the user has typed
    init {
        loadProfile()
    }

    private fun sendOneTimeEvents(event: EditProfileEvents) {
        viewModelScope.launch { _events.send(event) }
    }

    fun onEvents(events: EditProfileEvents) {
        when (events) {
            is EditProfileEvents.FullName -> _uiState.update { it.copy(fullName = events.message) }
            is EditProfileEvents.JobTitle -> _uiState.update { it.copy(jobTitle = events.message) }
            is EditProfileEvents.ShortBio -> _uiState.update { it.copy(shortBio = events.message) }
            is EditProfileEvents.SaveButton -> save()
            else -> Unit
        }
    }

    // Puts the saved details in the fields
    private fun loadProfile() {
        viewModelScope.launch {
            val profile = try {
                // first(): we only need the details once, not live updates while the user types
                withTimeoutOrNull(LOAD_TIMEOUT_MS) { getProfileUseCase().first() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (profile == null) {
                // isLoading stays true, so Save can never overwrite details we couldn't load
                sendOneTimeEvents(
                    EditProfileEvents.ProfileLoadFailed("Couldn't load your profile. Please try again.")
                )
            } else {
                _uiState.update {
                    it.copy(
                        fullName = profile.name.orEmpty(),
                        jobTitle = profile.jobTitle,
                        shortBio = profile.bio,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun save() {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.fullName.isBlank()) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            saveEditUseCase(
                state.fullName.trim(), state.jobTitle.trim(), state.shortBio.trim()
            ).fold(
                onSuccess = {
                    // isSaving stays true: the screen is about to close
                    sendOneTimeEvents(EditProfileEvents.FireStoreSavedProfileSuccessEvent("Profile Saved!"))
                },
                onFailure = {
                    _uiState.update { it.copy(isSaving = false) }
                    sendOneTimeEvents(
                        EditProfileEvents.FireStoreSavedProfileFailedEvent(
                            "Couldn't save your profile. Please try again"
                        )
                    )
                }
            )
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_UserProfile.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.error.UserProfileException
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.use_case.EditProfileImageUseCase
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.use_case.GetProfileUseCase
import com.example.socialapp.feature_socialApp.feature_profileFragment.domain.model.UserDetailError
import com.example.socialapp.feature_socialApp.feature_profileFragment.domain.model.UserDetailException
import com.example.socialapp.feature_socialApp.feature_profileFragment.presentation.ProfileFragmentEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    private val getProfileUseCase: GetProfileUseCase,
    private val editProfileImageUseCase: EditProfileImageUseCase
) : ViewModel() {

    init {
        getUserProfile()
    }

    private val _events = Channel<UserProfileEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(events: UserProfileEvents) {
        viewModelScope.launch {
            _events.send(events)
        }
    }

    private val _uiState = MutableStateFlow(UserProfileState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(events: UserProfileEvents) {
        when (events) {
            is UserProfileEvents.EditUserVisualDetailsButton -> {
                sendOneTimeEvents(UserProfileEvents.EditUserVisualDetailsButton)
                getUserProfile()

            }

            is UserProfileEvents.EditUserWrittenDetailsButton -> {
                sendOneTimeEvents(UserProfileEvents.EditUserWrittenDetailsButton)
            }

            is UserProfileEvents.StartEditActivity -> {
                sendOneTimeEvents(UserProfileEvents.StartEditActivity)
            }

            is UserProfileEvents.UploadImage -> {
                val uri = events.uri ?: return
                if (_uiState.value.isUploadingPhoto) return
                // Show the chosen photo straight away, while it uploads
                _uiState.value = _uiState.value.copy(profileImage = uri, isUploadingPhoto = true)

                viewModelScope.launch {
                    try {
                        editProfileImageUseCase(uri)
                        _uiState.value = _uiState.value.copy(isUploadingPhoto = false)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Go back to the old photo
                        _uiState.value = _uiState.value.copy(profileImage = null, isUploadingPhoto = false)
                        sendOneTimeEvents(
                            UserProfileEvents.PhotoUploadFailed("Couldn't update your photo. Please try again.")
                        )
                    }
                }
            }
            else -> {}

        }
    }

    private fun getUserProfile() {
        viewModelScope.launch {
            try {
                val getUserDocument = getProfileUseCase()
                getUserDocument.collect { colletedUserDocument ->
                    val name = colletedUserDocument.name
                    val jobTitle = colletedUserDocument.jobTitle
                    val bio = colletedUserDocument.bio
                    _uiState.value = _uiState.value.copy(
                        userName = name,
                        jobTitle = jobTitle,
                        bio = bio,
                        uploadedUrl = colletedUserDocument.userProfileImage

                    )

                }
            } catch (e: Exception) {
                when (e){
                    is UserDetailException -> // checking whether the exception is my application error
                        when (e.error){  // if it is, which one of the children errors in the sealed interface it is??
                            is UserDetailError.FetchUserDetailsFailed -> {
                                sendOneTimeEvents(UserProfileEvents.FetchProfileFailedError("We couldn't load your profile. Please check your internet connection"))
                            }
                            is UserDetailError.UserNotLoggedIn -> {
                                sendOneTimeEvents(UserProfileEvents.UserNotLoggedInError("You’re not signed in. Please sign in and try again."))
                            }
                        }
                }

            }


        }
    }
}
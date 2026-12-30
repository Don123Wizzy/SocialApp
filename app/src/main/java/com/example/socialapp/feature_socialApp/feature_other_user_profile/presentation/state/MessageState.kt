package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

sealed interface MessageState {
    data object Initial : MessageState
    data object Enable : MessageState
}
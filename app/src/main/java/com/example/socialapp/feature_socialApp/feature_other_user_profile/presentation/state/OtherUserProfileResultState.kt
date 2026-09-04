package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

import com.example.socialapp.data.Users

sealed interface OtherUserProfileResultState {
    data object Initial : OtherUserProfileResultState
    data object IsLoading : OtherUserProfileResultState
    data class Success(val user : Users) : OtherUserProfileResultState
    data object Error : OtherUserProfileResultState
}
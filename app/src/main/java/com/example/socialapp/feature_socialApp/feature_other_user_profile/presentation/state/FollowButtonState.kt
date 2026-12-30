package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

interface FollowButtonState {
    data object Idle : FollowButtonState
    data object IsLoading : FollowButtonState
    data object Success : FollowButtonState
    data object Error : FollowButtonState
}
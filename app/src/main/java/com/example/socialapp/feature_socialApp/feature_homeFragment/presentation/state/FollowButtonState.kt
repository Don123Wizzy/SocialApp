package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state

sealed interface FollowButtonState {
    data object Initial : FollowButtonState
    data class IsLoading(val targetUserId : String) : FollowButtonState
    data class Following(val targetUserId : String) : FollowButtonState
    data class Error(
        val targetUserId: String
    ) : FollowButtonState
}
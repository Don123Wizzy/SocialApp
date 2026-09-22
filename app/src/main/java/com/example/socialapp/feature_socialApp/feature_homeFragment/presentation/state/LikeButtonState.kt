package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state

sealed interface LikeButtonState {
    object Idle : LikeButtonState
    data class IsLoading(val postDocumentId : String) : LikeButtonState

}
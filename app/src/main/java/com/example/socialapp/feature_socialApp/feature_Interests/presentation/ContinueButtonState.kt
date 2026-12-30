package com.example.socialapp.feature_socialApp.feature_Interests.presentation

sealed interface ContinueButtonState {
    data object Idle: ContinueButtonState
    data object IsLoading: ContinueButtonState
    data object Success: ContinueButtonState
}
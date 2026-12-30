package com.example.socialapp.feature_socialApp.feature_login.presentation

// VerifyEmailUiEvent.kt: one-time things the ViewModel tells the screen
sealed class VerifyEmailUiEvent {
    object ContinueToOnboarding : VerifyEmailUiEvent()     // new profile: go set it up
    object ContinueToMain : VerifyEmailUiEvent()           // profile already exists: go in
    object GoToSignUp : VerifyEmailUiEvent()
    object GoToLogin : VerifyEmailUiEvent()
}
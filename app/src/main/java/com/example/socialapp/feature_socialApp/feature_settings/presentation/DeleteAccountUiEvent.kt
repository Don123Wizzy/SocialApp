package com.example.socialapp.feature_socialApp.feature_settings.presentation

// DeleteAccountUiEvent.kt: one-time things the ViewModel tells the screen
sealed class DeleteAccountUiEvent {
    object Finished : DeleteAccountUiEvent()   // the account is gone: sign out of Google and go to Login
    object SignedOut : DeleteAccountUiEvent()
}
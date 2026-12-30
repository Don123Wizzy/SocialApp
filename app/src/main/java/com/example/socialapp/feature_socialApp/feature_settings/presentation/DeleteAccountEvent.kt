package com.example.socialapp.feature_socialApp.feature_settings.presentation

// DeleteAccountEvent.kt: what the screen tells the ViewModel
sealed class DeleteAccountEvent {
    data class PasswordChanged(val password: String) : DeleteAccountEvent()
    object ConfirmWithPassword : DeleteAccountEvent()
    data class GoogleTokenReceived(val idToken: String) : DeleteAccountEvent()
    object Retry : DeleteAccountEvent()
}
package com.example.socialapp.feature_socialApp.feature_login.presentation

// ForgotPasswordEvent.kt: what the sheet tells the ViewModel
sealed class ForgotPasswordEvent {
    data class EmailChanged(val email: String) : ForgotPasswordEvent()
    object SendClicked : ForgotPasswordEvent()
}
package com.example.socialapp.feature_socialApp.feature_login.presentation
// VerifyEmailEvent.kt: what the screen tells the ViewModel
sealed class VerifyEmailEvent {
    object CheckClicked : VerifyEmailEvent()               // the user tapped "I've verified my email"
    object AutoCheck : VerifyEmailEvent()                  // the screen checks quietly by itself
    object ResendClicked : VerifyEmailEvent()
    object UseDifferentEmailConfirmed : VerifyEmailEvent()
    object SignOutClicked : VerifyEmailEvent()
}

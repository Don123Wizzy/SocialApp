package com.example.socialapp.feature_socialApp.feature_login.presentation

// VerifyEmailState.kt
enum class VerifyMessage { NotVerifiedYet, ResendSent, TooManyRequests, NetworkIssue, Unknown }

data class VerifyEmailState(
    val email: String = "",
    val isChecking: Boolean = false,        // the user tapped "I've verified" and we are asking Firebase
    val isResending: Boolean = false,
    val resendCooldownSeconds: Int = 0,
    val isBusy: Boolean = false,            // moving on: preparing the profile, or deleting the account
    val message: VerifyMessage? = null      // one status line under the buttons
)

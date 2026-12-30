package com.example.socialapp.feature_socialApp.feature_login.presentation

import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetFailure

// ForgotPasswordState.kt
data class ForgotPasswordState(
    val email: String = "",
    val isSending: Boolean = false,
    val sent: Boolean = false,               // true once a link was requested
    val cooldownSeconds: Int = 0,            // how long until "send again" works
    val error: PasswordResetFailure? = null  // shown under the email box
)
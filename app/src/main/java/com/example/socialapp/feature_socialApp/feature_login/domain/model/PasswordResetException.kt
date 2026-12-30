package com.example.socialapp.feature_socialApp.feature_login.domain.model

// PasswordResetException.kt
// Why a reset request can fail, in words the screen can turn into a message
enum class PasswordResetFailure { InvalidEmail, TooManyRequests, NetworkIssue, Unknown }

class PasswordResetException(
    val failure: PasswordResetFailure,
    cause: Throwable? = null
) : Exception(cause)
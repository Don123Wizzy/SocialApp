package com.example.socialapp.feature_socialApp.feature_create_acct.domain.model

// SignUpException.kt
// Why a sign-up can fail, named for what went wrong. The screen turns each into a message.
enum class SignUpFailure {
    InvalidName, InvalidEmail, WeakPassword, PasswordMismatch,
    EmailAlreadyInUse, TooManyRequests, NetworkIssue, Timeout, Unknown
}

class SignUpException(
    val failure: SignUpFailure,
    cause: Throwable? = null
) : Exception(cause)
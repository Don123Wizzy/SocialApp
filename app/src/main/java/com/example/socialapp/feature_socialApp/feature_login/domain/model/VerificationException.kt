package com.example.socialapp.feature_socialApp.feature_login.domain.model

// VerificationException.kt
enum class VerificationFailure { NotSignedIn, AlreadyVerified, TooManyRequests, NetworkIssue, Unknown }

class VerificationException(
    val failure: VerificationFailure,
    cause: Throwable? = null
) : Exception(cause)
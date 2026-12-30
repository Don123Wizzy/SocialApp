package com.example.socialapp.feature_socialApp.feature_login.domain.model

// LoginException.kt
enum class LoginFailure { EmptyInput, InvalidCredentials, AccountDisabled, TooManyRequests, NetworkIssue, Unknown }

class LoginException(val failure: LoginFailure, cause: Throwable? = null) : Exception(cause)
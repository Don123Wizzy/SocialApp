package com.example.socialapp.feature_socialApp.feature_settings.domain.model

// AccountException.kt
// Why an account operation failed, in words the screen can turn into a message
enum class AccountFailure {
    NotSignedIn,
    WrongCredentials,   // wrong password
    WrongAccount,       // picked a different Google account than the one signed in
    TooManyAttempts,    // Firebase temporarily blocked the user
    NetworkIssue,
    Unknown,
    RecentLoginRequired,   // Firebase wants a fresher sign-in before it deletes the account
}

class AccountException(
    val failure: AccountFailure,
    cause: Throwable? = null
) : Exception(cause)
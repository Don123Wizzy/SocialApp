package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error

// PostException.kt
enum class PostFailure {
    NotSignedIn, NotAllowed, EmptyText, TooLong, PostUnavailable,
    NetworkIssue,
    EditQueued,      // no connection: the edit is saved on the phone and uploads when back online
    Unknown
}

class PostException(val failure: PostFailure, cause: Throwable? = null) : Exception(cause)
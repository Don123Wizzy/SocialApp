package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model

// CommentException.kt
enum class CommentFailure {
    NotSignedIn, CommentUnavailable, NetworkIssue, Unknown, EmptyText, TooLong, EditQueued, NotAllowed, SendFailed    }
//    NotAllowed ->  it isn't your comment
//    EditQueued ->  no connection: the edit is saved on the phone and will upload when back online

    class CommentException(val failure: CommentFailure, cause: Throwable? = null) : Exception(cause)
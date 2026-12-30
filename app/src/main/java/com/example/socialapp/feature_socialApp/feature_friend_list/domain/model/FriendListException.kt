package com.example.socialapp.feature_socialApp.feature_friend_list.domain.model

// FriendListException.kt
enum class FriendListFailure { NetworkIssue, UnidentifiedUser, Unknown }

class FriendListException(
    val failure: FriendListFailure,
    cause: Throwable? = null
) : Exception(cause)
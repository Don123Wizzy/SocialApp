package com.example.socialapp.feature_socialApp.domain.error

sealed interface FollowError {
    data object NetworkIssue : FollowError
    data object Unknown : FollowError
    data object UnidentifiedUser : FollowError
}
package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error

sealed interface GetPostFromLinkError {
    data object NetworkIssue : GetPostFromLinkError
    data object PostNotAvailable : GetPostFromLinkError
    data object Unknown : GetPostFromLinkError
}
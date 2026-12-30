package com.example.socialapp.feature_socialApp.feature_discover_users.domain.error

sealed interface DiscoveryError {
    data object None : DiscoveryError
    data object NetworkIssue : DiscoveryError
    data object SomethingWentWrong : DiscoveryError
    data object UnidentifiedUser : DiscoveryError
    data object Unknown : DiscoveryError
}
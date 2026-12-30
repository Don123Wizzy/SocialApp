package com.example.socialapp.feature_socialApp.feature_discover_users.presentation


sealed class DiscoveryScreenEvent {

    data class FollowUser(
        val targetUserId: String
    ) : DiscoveryScreenEvent()

    data class UnFollowUser(
        val targetUserId: String
    ) : DiscoveryScreenEvent()

    data class OpenUserProfile(
        val targetUserId: String
    ) : DiscoveryScreenEvent()

    data object ContinueToHome : DiscoveryScreenEvent()
}

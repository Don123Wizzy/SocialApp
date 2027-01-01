package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events

sealed class OtherUserProfileEvents {
    data class Follow(val otherUserId : String) : OtherUserProfileEvents()
    data class UnFollow ( val otherUserId : String) : OtherUserProfileEvents()
    data class ToggleFollow(val otherUserId: String) : OtherUserProfileEvents()
    data class Block(val otherUserId: String) : OtherUserProfileEvents()
    data class Unblock(val otherUserId: String) : OtherUserProfileEvents()
    data object BlockFailed : OtherUserProfileEvents()
}
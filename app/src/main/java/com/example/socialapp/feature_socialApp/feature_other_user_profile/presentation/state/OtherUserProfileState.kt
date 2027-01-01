package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

data class OtherUserProfileState(
    val otherUserProfileResultState: OtherUserProfileResultState = OtherUserProfileResultState.Initial,
    val messageState: MessageState = MessageState.Initial,
    val followButtonState: FollowButtonState = FollowButtonState.Idle,
    val isFollowing : Boolean = false,
    val isBlocked : Boolean = false,
    val isBlockLoading : Boolean = false
)

package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendUser

// What the screen tells the ViewModel
sealed class FriendListScreenEvent {
    data class TabSelected(val type: FriendListType) : FriendListScreenEvent()
    object SeeMore : FriendListScreenEvent()
    object Retry : FriendListScreenEvent()
    data class FollowClicked(val user: FriendUser) : FriendListScreenEvent()
    data class UnfollowClicked(val user: FriendUser) : FriendListScreenEvent()
    data class UserClicked(val userId: String) : FriendListScreenEvent()
}
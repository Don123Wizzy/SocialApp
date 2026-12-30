package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

// One-time things the ViewModel tells the screen
sealed class FriendListUiEvent {
    data class OpenProfile(val userId: String) : FriendListUiEvent()
    object ShowFollowError : FriendListUiEvent()
    object ShowLoadMoreError : FriendListUiEvent()
}
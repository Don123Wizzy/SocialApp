package com.example.socialapp.feature_socialApp.feature_friend_list.domain.model

// FriendUser.kt

// Which list to load
enum class FriendListType { FOLLOWING, FOLLOWERS, DISCOVER }

// One row on the screen
data class FriendUser(
    val userId: String,
    val name: String,
    val jobTitle: String,
    val profileImage: String?,
    val isFollowing: Boolean   // does the current user follow this person?
)

// One page of results.
// nextCursor: pass it back to get the following page (an opaque token to the caller)
// hasMore: false when this was the last page, so "See more" can be hidden
data class FriendPage(
    val users: List<FriendUser>,
    val nextCursor: String?,
    val hasMore: Boolean
)
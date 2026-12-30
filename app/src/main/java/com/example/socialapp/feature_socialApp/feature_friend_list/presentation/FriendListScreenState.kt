package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendUser

sealed class FriendListError {
    object None : FriendListError()
    object NetworkIssue : FriendListError()
    object Unknown : FriendListError()
}

// Everything one tab needs. Each tab has its own copy, so switching tabs loses nothing.
data class FriendTabState(
    val users: List<FriendUser> = emptyList(),
    val cursor: String? = null,          // bookmark for the next "See more"
    val hasMore: Boolean = false,        // show the "See more" button?
    val isLoading: Boolean = false,      // first page loading
    val isLoadingMore: Boolean = false,  // "See more" loading
    val loaded: Boolean = false,         // has the first page ever loaded?
    val error: FriendListError = FriendListError.None
) {
    val isEmpty: Boolean get() = loaded && !isLoading && error is FriendListError.None && users.isEmpty()
}

data class FriendListScreenState(
    val selectedTab: FriendListType = FriendListType.FOLLOWING,
    val tabs: Map<FriendListType, FriendTabState> =
        FriendListType.values().associateWith { FriendTabState() },
    val followLoadingIds: Set<String> = emptySet()   // users whose follow/unfollow is running
) {
    // The tab the screen is showing right now
    val current: FriendTabState get() = tabs.getValue(selectedTab)
}
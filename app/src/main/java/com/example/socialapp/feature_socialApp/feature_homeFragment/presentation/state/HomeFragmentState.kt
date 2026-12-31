package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state

import com.example.socialapp.data.Post

data class HomeFragmentState(
    val posts : List<Post> = emptyList(),
    val isInitialLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMorePosts : Boolean = true,
    val followButtonState: FollowButtonState = FollowButtonState.Initial,
    val likeButtonState: LikeButtonState = LikeButtonState.Idle,
    val loadPostFromLinkCallState: LoadPostFromLinkCallState = LoadPostFromLinkCallState.Initial,
    val isRefreshing: Boolean = false,       // pull to refresh, or "See new posts"
    val isDeletingPost: Boolean = false     // a post delete is running: the screen shows a progress dialog
)
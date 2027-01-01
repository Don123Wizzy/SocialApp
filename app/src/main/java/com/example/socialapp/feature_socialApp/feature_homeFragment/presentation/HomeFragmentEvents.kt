package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostFailure

sealed class HomeFragmentEvents {

    object FloatingActionButton : HomeFragmentEvents()
    data class LikeButton(val post: Post) : HomeFragmentEvents()
    data class ProfileButton(val userId: String?) : HomeFragmentEvents()
    data class FollowButton(val targetUserId: String) : HomeFragmentEvents()

    data class UnFollowButton(val targetUserId: String) : HomeFragmentEvents()
    data class ReadMoreReadLess(val userId: String?) : HomeFragmentEvents()
    data class OpenCommentBottomSheet(val post: Post) : HomeFragmentEvents()
    data class ThreeVerticalButton(val post: Post) : HomeFragmentEvents()

    data class EditPostSubmitted(val postId: String, val newText: String) : HomeFragmentEvents()
    data class DeletePostConfirmed(val postId: String) : HomeFragmentEvents()
    data class GetPosts(val post: Post) : HomeFragmentEvents()

    data class GetPostFromLinkCall(val postId: String) : HomeFragmentEvents()

    data class BlockUser(val userId: String) : HomeFragmentEvents()
    object RefreshFeed : HomeFragmentEvents()

    sealed class OneTimeEvents : HomeFragmentEvents() {
        data class LikeError(val errorMessage: String) : OneTimeEvents()
        data class PostActionFailed(val failure: PostFailure) : OneTimeEvents()

        data class FeedRefreshed(val newPosts: Int) : OneTimeEvents()
        object RefreshFailed : OneTimeEvents()
    }


}
package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import com.example.socialapp.data.Post

sealed class HomeFragmentEvents {

    object FloatingActionButton : HomeFragmentEvents()
    data class LikeButton(val post : Post) : HomeFragmentEvents()
    data class ProfileButton(val userId : String?) : HomeFragmentEvents()
    data class FollowButton(val targetUserId : String) : HomeFragmentEvents()

    data class UnFollowButton(val targetUserId: String)  : HomeFragmentEvents()
    data class ReadMoreReadLess(val userId : String?) : HomeFragmentEvents()
    data class OpenCommentBottomSheet(val post : Post) : HomeFragmentEvents()
    data class ThreeVerticalButton(val post : Post) : HomeFragmentEvents()
    data class DeleteButton(val post : Post): HomeFragmentEvents()
    data class EditButton(val post : Post) : HomeFragmentEvents()
    data class GetPosts(val post : Post) : HomeFragmentEvents()

    data class GetPostFromLinkCall (val postId : String) : HomeFragmentEvents()

    sealed class OneTimeEvents : HomeFragmentEvents(){
        data class LikeError(val errorMessage : String) : OneTimeEvents()
    }



}
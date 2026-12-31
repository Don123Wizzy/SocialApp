package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events

import com.example.socialapp.data.Post

sealed class ViewPagerPostEvents {
    data class LikeButton(val post: Post) : ViewPagerPostEvents()

    data class ProfileButton(val userId: String?) : ViewPagerPostEvents()

    data class FollowButton(val targetUserId: String) : ViewPagerPostEvents()

    data class UnFollowButton(val targetUserId: String) : ViewPagerPostEvents()

    data class ReadMoreReadLess(val userId: String?) : ViewPagerPostEvents()

    data class ShareButton(val userId: String?) : ViewPagerPostEvents()

    data class OpenCommentBottomSheet(val post: Post) : ViewPagerPostEvents()

    data class ThreeVerticalButton(val post: Post) : ViewPagerPostEvents()

    data class DeleteButton(val post: Post) : ViewPagerPostEvents()

    data class EditButton(val post: Post) : ViewPagerPostEvents()

    object LikeFailed : ViewPagerPostEvents()
}
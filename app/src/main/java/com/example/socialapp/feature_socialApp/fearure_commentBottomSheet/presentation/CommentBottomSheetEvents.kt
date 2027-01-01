package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure

sealed class CommentBottomSheetEvents {
    // What the screen tells the ViewModel
    data class SendComment(val documentId: String) : CommentBottomSheetEvents()
    data class MakeComment(val comment: String) : CommentBottomSheetEvents()
    data class LoadComment(val documentId: String) : CommentBottomSheetEvents()
    data class LikeClicked(val commentId: String, val parentId: String? = null) : CommentBottomSheetEvents()


    data class ReplyClicked(val commentId: String) : CommentBottomSheetEvents()
    object CancelReply : CommentBottomSheetEvents()
    data class ToggleReplies(val parentId: String) : CommentBottomSheetEvents()
    data class MoreReplies(val parentId: String) : CommentBottomSheetEvents()


    data class EditComment(val commentId: String, val newText: String, val parentId: String? = null) : CommentBottomSheetEvents()
    data class DeleteComment(val commentId: String, val parentId: String? = null) : CommentBottomSheetEvents()
    data class ProfileClicked(val userId: String) : CommentBottomSheetEvents()

    data class BlockUser(val userId: String) : CommentBottomSheetEvents()

    // One-time things the ViewModel tells the screen
    sealed class OneTimeEvents : CommentBottomSheetEvents() {
        data class OpenProfile(val userId: String, val isOwnProfile: Boolean) : OneTimeEvents()
        data class ShowMessage(val failure: CommentFailure) : OneTimeEvents()
    }
}
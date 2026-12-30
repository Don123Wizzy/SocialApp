package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel

// CommentListItem.kt
// One row of the comment list. A reply and a comment are the same kind of row.
enum class RepliesToggleMode { ShowReplies, ShowMore, HideReplies }

sealed interface CommentListItem {
    val key: String      // a stable id, so DiffUtil recognises the same row when its numbers change

    // A top-level comment, or a reply (when comment.parentId is not null)
    data class Comment(val comment: CommentModel) : CommentListItem {
        override val key: String get() = "c_${comment.commentId}"
    }

    // "View 3 replies" / "View more replies" / "Hide replies"
    data class RepliesToggle(
        val parentId: String, val replyCount: Int, val mode: RepliesToggleMode
    ) : CommentListItem {
        override val key: String get() = "t_$parentId"
    }
}
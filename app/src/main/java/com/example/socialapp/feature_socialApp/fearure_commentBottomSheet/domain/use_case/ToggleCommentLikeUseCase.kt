package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import javax.inject.Inject

// ToggleCommentLikeUseCase.kt
class ToggleCommentLikeUseCase @Inject constructor(
    private val commentRepository: CommentRepository
) {
    // parentId is null for a top-level comment, and the comment's id for a reply
    suspend operator fun invoke(postId: String, commentId: String, parentId: String? = null): Result<Boolean> =
        commentRepository.toggleCommentLike(postId, commentId, parentId)
}
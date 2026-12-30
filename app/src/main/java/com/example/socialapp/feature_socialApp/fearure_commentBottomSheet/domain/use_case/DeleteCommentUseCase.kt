package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import javax.inject.Inject

// DeleteCommentUseCase.kt
class DeleteCommentUseCase @Inject constructor(
    private val commentRepository: CommentRepository
) {
    suspend operator fun invoke(postId: String, commentId: String, parentId: String? = null): Result<Unit> =
        commentRepository.deleteComment(postId, commentId, parentId)
}
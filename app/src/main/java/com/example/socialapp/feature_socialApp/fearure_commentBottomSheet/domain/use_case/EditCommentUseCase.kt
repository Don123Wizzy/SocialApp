package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentException
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentRules
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import javax.inject.Inject

// EditCommentUseCase.kt
class EditCommentUseCase @Inject constructor(
    private val commentRepository: CommentRepository
) {
    suspend operator fun invoke(
        postId: String, commentId: String, rawText: String, parentId: String? = null
    ): Result<Unit> {
        // The rules for the text stay here, so a comment and a reply follow the same ones
        val text = CommentRules.normalize(rawText)
        if (text.isEmpty()) return Result.failure(CommentException(CommentFailure.EmptyText))
        if (text.length > CommentRules.MAX_LENGTH) return Result.failure(CommentException(CommentFailure.TooLong))
        return commentRepository.editComment(postId, commentId, text, parentId)
    }
}
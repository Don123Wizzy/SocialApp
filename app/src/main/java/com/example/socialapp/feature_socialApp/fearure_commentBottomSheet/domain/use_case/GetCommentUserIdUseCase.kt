package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import javax.inject.Inject

// Named for this feature, so the comment code doesn't depend on the chat feature
class GetCommentUserIdUseCase @Inject constructor(private val commentRepository: CommentRepository) {
    operator fun invoke(): String? = commentRepository.getCurrentUserId()
}
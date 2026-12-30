package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveLikedCommentsUseCase @Inject constructor(private val commentRepository: CommentRepository) {
    operator fun invoke(postId: String): Flow<Set<String>> = commentRepository.observeLikedCommentIds(postId)
}

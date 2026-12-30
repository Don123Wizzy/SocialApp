package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveRepliesUseCase @Inject constructor(private val commentRepository: CommentRepository) {
    operator fun invoke(postId: String, parentId: String, limit: Int): Flow<List<CommentModel>> =
        commentRepository.observeReplies(postId, parentId, limit)
}
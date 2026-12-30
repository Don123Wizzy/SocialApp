package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCommentUseCase @Inject constructor(
    val commentRepository: CommentRepository
)  {
     operator fun invoke(documentId : String) : Flow<List<CommentModel>> {
         return commentRepository.getComment(documentId)
    }
}
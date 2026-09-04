package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import javax.inject.Inject

class AddCommentUseCase @Inject constructor(
    val commentRepository: CommentRepository // This is called a constructor dependency, notice i am not creating an instance of the commentRepository as hilt does that for me, i am just declaring that the use case needs the commentRepository object
)  {
    suspend operator fun invoke (documentId : String, comment : String) {
        commentRepository.addComment(documentId,comment)
    }
}
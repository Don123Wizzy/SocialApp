package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import javax.inject.Inject

class CommentCountUseCase @Inject constructor(val commentRepository : CommentRepository) {
    suspend operator fun invoke (documentId : String){
        commentRepository.commentCount(documentId)
    }
}
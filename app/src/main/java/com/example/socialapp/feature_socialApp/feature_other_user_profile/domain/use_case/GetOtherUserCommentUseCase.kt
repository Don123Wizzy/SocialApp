package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case


import android.util.Log
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import javax.inject.Inject

class GetOtherUserCommentUseCase @Inject constructor(
    private val otherUserProfileRepository: OtherUserProfileRepository
) {
    suspend operator fun invoke (otherUserId : String) : List<CommentModel>{

        return otherUserProfileRepository.getComment(otherUserId)
    }
}
package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case

import android.util.Log
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import javax.inject.Inject

class GetOtherUserPostsUseCase @Inject constructor(
    val otherUserProfileRepository: OtherUserProfileRepository
) {
    suspend operator fun invoke (otherUserId : String) : List<Post>{

        return otherUserProfileRepository.getPost(otherUserId)
    }
}
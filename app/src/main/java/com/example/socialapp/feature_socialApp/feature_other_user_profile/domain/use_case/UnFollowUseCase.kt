package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case

import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import javax.inject.Inject

class UnFollowUseCase @Inject constructor(
    private val otherUserProfileRepository: OtherUserProfileRepository
) {
    suspend operator fun invoke (otherUserId : String){
        otherUserProfileRepository.unFollow(otherUserId)
    }
}
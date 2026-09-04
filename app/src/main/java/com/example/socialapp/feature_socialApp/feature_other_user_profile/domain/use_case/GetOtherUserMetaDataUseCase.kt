package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import javax.inject.Inject

class GetOtherUserMetaDataUseCase @Inject constructor(
    private val otherUserProfileRepository: OtherUserProfileRepository
)  {
    suspend operator fun invoke (otherUserId : String) : Users {
        return otherUserProfileRepository.getMetaData(otherUserId)
    }
}
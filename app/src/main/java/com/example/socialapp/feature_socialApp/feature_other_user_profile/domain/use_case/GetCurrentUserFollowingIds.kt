package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case

import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCurrentUserFollowingIds @Inject constructor(
    private val otherUserProfileRepository: OtherUserProfileRepository
) {
    operator fun invoke(): Flow<Set<String>> {
        return otherUserProfileRepository.getFollowingIds()
    }
}
package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.CurrentUserProfile
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// obtains the real time value for the user upload image (profile picture)
class GetCurrentUserProfileUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    operator fun invoke(): Flow<CurrentUserProfile> = homeFeedRepository.getCurrentUserProfile()
}
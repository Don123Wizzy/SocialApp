package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFollowingUserIdsUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    operator  fun invoke () : Flow<Set<String>> {
        return homeFeedRepository.getFollowingUserIds()
    }
}
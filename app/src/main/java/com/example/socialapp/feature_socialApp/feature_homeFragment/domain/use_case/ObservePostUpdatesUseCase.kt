package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostLiveUpdate
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// ObservePostUpdatesUseCase.kt
class ObservePostUpdatesUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    operator fun invoke(postIds: List<String>): Flow<PostLiveUpdate> =
        homeFeedRepository.observePostUpdates(postIds)
}
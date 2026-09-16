package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import javax.inject.Inject

class LikePostUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    suspend operator fun invoke (post : Post) : Result<Unit> {
        return homeFeedRepository.likePost(post)
    }
}
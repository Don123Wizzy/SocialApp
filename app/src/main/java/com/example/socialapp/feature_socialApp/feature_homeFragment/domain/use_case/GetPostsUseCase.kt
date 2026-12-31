package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case


import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetPostsUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    suspend operator fun invoke(refresh: Boolean = false): List<Post> {
        return homeFeedRepository.getPost(refresh)
    }
}
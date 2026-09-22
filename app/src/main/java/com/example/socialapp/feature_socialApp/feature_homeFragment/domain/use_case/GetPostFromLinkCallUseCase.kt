package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import javax.inject.Inject

class GetPostFromLinkCallUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository
) {
    suspend operator fun invoke (postId : String){
        homeFeedRepository.getPostFromLink(postId)
    }
}
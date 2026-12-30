package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostFailure
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostRules
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import javax.inject.Inject

class EditPostUseCase @Inject constructor(private val homeFeedRepository: HomeFeedRepository) {
    // Returns the text that was saved (tidied), so the screen can show it straight away
    suspend operator fun invoke(postId: String, rawText: String): Result<String> {
        val text = PostRules.normalize(rawText)
        if (text.isEmpty()) return Result.failure(PostException(PostFailure.EmptyText))
        if (text.length > PostRules.MAX_LENGTH) return Result.failure(PostException(PostFailure.TooLong))
        return homeFeedRepository.editPost(postId, text).map { text }
    }
}
package com.example.socialapp.feature_socialApp.feature_createPost.domain.use_case

import com.example.socialapp.feature_socialApp.feature_createPost.domain.repository.PostRepository
import com.example.socialapp.feature_socialApp.feature_createPost.presentation.model.CreatePostRequest
import com.example.socialapp.feature_socialApp.feature_createPost.result_model.CreatePostResult
import javax.inject.Inject

class CreatePostUseCase @Inject constructor(private val postRepository: PostRepository) {
    suspend operator fun invoke (post : CreatePostRequest) : CreatePostResult {
        return postRepository.createPost(post)
    }
}
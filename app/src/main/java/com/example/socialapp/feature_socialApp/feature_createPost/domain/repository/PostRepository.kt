package com.example.socialapp.feature_socialApp.feature_createPost.domain.repository

import com.example.socialapp.feature_socialApp.feature_createPost.presentation.model.CreatePostRequest
import com.example.socialapp.feature_socialApp.feature_createPost.result_model.CreatePostResult
interface PostRepository {
    suspend fun createPost(post : CreatePostRequest) : CreatePostResult

}
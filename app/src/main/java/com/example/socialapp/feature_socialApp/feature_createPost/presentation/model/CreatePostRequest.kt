package com.example.socialapp.feature_socialApp.feature_createPost.presentation.model

import com.example.socialapp.data.PostImage

data class CreatePostRequest(
    val content : String,
    val uploadedPostImages : List<PostImage>
)

package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import android.net.Uri

data class CreatePostState (
    val ideaMessage : String = "",
    val selectedUri : List<Uri>? = emptyList(),
    val uploadedUrls : List<String> = emptyList()
)

package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import android.net.Uri
import com.example.socialapp.data.PostImage

data class CreatePostState (
    val ideaMessage : String = "",
    val selectedUri : List<Uri>? = emptyList(),
    val uploadedPostImage : List<PostImage> = emptyList(),
    val isPosting: Boolean = false     // true while the post is being saved
)

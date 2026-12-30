package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model

import com.google.firebase.Timestamp

// PostLiveUpdate.kt
// One post's numbers and text, as the server has them right now
data class PostUpdate(
    val postId: String,
    val likeCount: Int,
    val commentCount: Int,
    val content: String,
    val editedAt: Timestamp? = null
)

// What one listener reports: posts that appeared or changed, and posts that were deleted
data class PostLiveUpdate(
    val changed: List<PostUpdate>,
    val removedIds: List<String>
)
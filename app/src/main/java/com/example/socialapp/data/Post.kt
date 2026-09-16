package com.example.socialapp.data

import android.net.Uri

data class Post(
    var name : String = "",
    var documentId: String = "",
    val userId: String? = null,
    val content: String = "",
    val profileImagePic : String? = null,
    val timestamp: Long = 0L,
    val isExpanded: Boolean = false,
    val isFollowing : Boolean = false,
    val imagePostList : List<PostImage> = emptyList(),
    val likeCount: Int = 0,
    val liked : Boolean = false,
    val commentCount : Int = 0
)


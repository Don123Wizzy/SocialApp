package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain

import com.google.firebase.Timestamp

data class CommentModel(
    val name : String? = null,
    val jobDescription : String? = null,
    val timestamp : Timestamp? = null,
    val likeCount : Int = 0,
    val commentText : String? = null,
    val imageProfilePic : String? = null,
    val postId : String? = null,
    val userId : String? = null,
    val isLiked : Boolean = false,
    var commentId : String? = null
)

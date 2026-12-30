package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model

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
    var commentId : String? = null,
    val editedAt: Timestamp? = null,    // set when the author edits the text (null = never edited)
    val ownedByMe: Boolean = false,      // screen-only, like isLiked: true when I wrote it
    val parentId: String? = null,        // set on a reply: the top-level comment it sits under
    val replyToName: String? = null,     // set when a reply answers another REPLY: shown as "@name"
    val replyToUserId: String? = null,   // who is being answered
    val replyCount: Int = 0,             // on a top-level comment: how many replies it has
    val deletedAt: Timestamp? = null     // used in 3c-2, for comments deleted while they still have replies
)
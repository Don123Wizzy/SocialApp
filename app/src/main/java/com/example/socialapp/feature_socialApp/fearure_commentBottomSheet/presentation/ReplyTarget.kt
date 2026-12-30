package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

// ReplyTarget.kt
// What the next message the user sends is answering
data class ReplyTarget(
    val parentId: String,           // the top-level comment the new reply will sit under
    val replyToName: String,        // the person being answered
    val replyToUserId: String?,
    val isReplyToReply: Boolean     // true: the new reply carries an "@name"
)
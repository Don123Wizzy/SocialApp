package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel

data class CommentBottomSheetState(
    val commentText : String = "",
    val items: List<CommentListItem> = emptyList(),   // the new list: comments, replies and toggle rows
    val replyTarget: ReplyTarget? = null              // set while the user is answering someone

)

package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel
import kotlinx.coroutines.flow.Flow

data class CommentBottomSheetState(
    val commentText : String = "",
    val commentForFeed : List<CommentModel> = emptyList()
)

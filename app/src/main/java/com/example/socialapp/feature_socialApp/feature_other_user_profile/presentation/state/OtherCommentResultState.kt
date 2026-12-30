package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel

sealed interface OtherCommentResultState {
    object Initial : OtherCommentResultState
    object IsLoading : OtherCommentResultState
    data class Success (val otherUserComments : List<CommentModel>) : OtherCommentResultState
    data class Error (val message : String) : OtherCommentResultState
}
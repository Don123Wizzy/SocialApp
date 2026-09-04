package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

sealed class CommentBottomSheetEvents {
    data class SendComment(val documentId : String) : CommentBottomSheetEvents()
    data class MakeComment(val comment : String) : CommentBottomSheetEvents()
    data class LoadComment(val documentId: String) : CommentBottomSheetEvents()
}
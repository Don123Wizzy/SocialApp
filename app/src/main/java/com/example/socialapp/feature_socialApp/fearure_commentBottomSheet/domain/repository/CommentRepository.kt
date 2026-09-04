package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel
import kotlinx.coroutines.flow.Flow

interface CommentRepository {
    suspend fun addComment(documentId : String, comment : String)
    fun getComment(documentId : String) : Flow<List<CommentModel>>
    suspend fun commentCount(documentId : String)
}
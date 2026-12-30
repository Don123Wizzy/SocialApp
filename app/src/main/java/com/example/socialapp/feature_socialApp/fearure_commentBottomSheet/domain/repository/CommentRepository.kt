package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import kotlinx.coroutines.flow.Flow

interface CommentRepository {
    // Returns the new comment's ID, or null if nothing was written (no logged-in user)
    suspend fun addComment(documentId: String, comment: String): String?
    fun getComment(documentId : String) : Flow<List<CommentModel>>
    suspend fun commentCount(documentId : String)

    fun getCurrentUserId(): String?

    // The ids of the comments on this post that the current user has liked, kept up to date
    fun observeLikedCommentIds(postId: String): Flow<Set<String>>

    // Like the comment if I haven't, unlike it if I have. true = it is now liked.
    suspend fun toggleCommentLike(postId: String, commentId: String, parentId: String? = null): Result<Boolean>

    // Changes the text of MY comment
    suspend fun editComment(postId: String, commentId: String, newText: String, parentId: String? = null): Result<Unit>

    // Deletes MY comment, its likes, and lowers the post's comment count. Deleting twice is fine.
    suspend fun deleteComment(postId: String, commentId: String, parentId: String? = null): Result<Unit>

    // Posts a reply under a top-level comment. Returns the new reply's id.
    suspend fun addReply(
        postId: String, parentId: String, text: String,
        replyToName: String?, replyToUserId: String?
    ): Result<String>

    // The first `limit` replies of one comment, oldest first, kept up to date
    fun observeReplies(postId: String, parentId: String, limit: Int): Flow<List<CommentModel>>
}
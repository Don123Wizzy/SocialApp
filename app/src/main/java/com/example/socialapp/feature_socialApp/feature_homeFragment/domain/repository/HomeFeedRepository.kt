package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.CurrentUserProfile
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostLiveUpdate
import kotlinx.coroutines.flow.Flow

interface HomeFeedRepository {

    // refresh = true starts again from the newest post
    suspend fun getPost(refresh: Boolean = false): List<Post>
    fun resetPagination()

    suspend fun likePost(postId: String): Result<Boolean>
    suspend fun deletePost(postId: String): Result<Unit>
    suspend fun editPost(postId: String, newText: String): Result<Unit>

    suspend fun followPost(targetUserId: String): Boolean
    suspend fun unFollowPost(targetUserId: String)

    fun getFollowingUserIds(): Flow<Set<String>>

    suspend fun getPostFromLink(postId: String)

    fun getCurrentUserProfile(): Flow<CurrentUserProfile>

    // Live numbers for a page of posts. ONE listener for the whole list of IDs.
    fun observePostUpdates(postIds: List<String>): Flow<PostLiveUpdate>
}
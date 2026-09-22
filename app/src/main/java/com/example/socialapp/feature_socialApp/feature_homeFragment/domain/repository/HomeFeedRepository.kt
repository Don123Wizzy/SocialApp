package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository
import com.example.socialapp.data.Post
import kotlinx.coroutines.flow.Flow

interface HomeFeedRepository {

    suspend fun getPost() : List<Post>
    fun resetPagination ()
    suspend fun likePost (post : Post) : Result<Unit>
    suspend fun deletePost(post: Post)
    suspend fun editPost(post: Post)

    suspend fun followPost (targetUserId : String)

    suspend fun unFollowPost (targetUserId: String)

    fun getFollowingUserIds(): Flow<Set<String>>

    suspend fun getPostFromLink (postId : String)


}

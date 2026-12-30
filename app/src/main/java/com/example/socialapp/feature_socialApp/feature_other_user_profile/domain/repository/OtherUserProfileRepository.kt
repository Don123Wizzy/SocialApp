package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository

import com.example.socialapp.data.Post
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import kotlinx.coroutines.flow.Flow

interface OtherUserProfileRepository {
    suspend fun getPost(otherUserId : String) : List<Post>
    suspend fun getComment(otherUserId : String) : List<CommentModel>
    fun getMetaData (otherId : String) : Flow<Users>

    //get the other user following List
    //check whether the currentUserId is in the list
    fun getFollowingIds () : Flow<Set<String>>

    // Returns true only if a new follow was actually written
    suspend fun follow(otherUserId: String): Boolean
    suspend fun unFollow (otherUserId : String)
}
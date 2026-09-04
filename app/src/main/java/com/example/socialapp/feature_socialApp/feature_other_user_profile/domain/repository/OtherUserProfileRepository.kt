package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository

import com.example.socialapp.data.Post
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel

interface OtherUserProfileRepository {
    suspend fun getPost(otherUserId : String) : List<Post>
    suspend fun getComment(otherUserId : String) : List<CommentModel>

    suspend fun getMetaData (otherId : String) : Users
}
package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state

import com.example.socialapp.data.Post

interface OtherPostsResultState {
    object Initial : OtherPostsResultState
    object IsLoading : OtherPostsResultState
    data class Success(val otherUserPost: List<Post>) : OtherPostsResultState
    data class Error(val errorMessage: String) : OtherPostsResultState
}
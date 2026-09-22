package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state

import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError

sealed interface LoadPostFromLinkCallState {
    data object Initial : LoadPostFromLinkCallState
    data object IsLoading : LoadPostFromLinkCallState
    data class Success(val postId : String): LoadPostFromLinkCallState
    data class Error (val error: GetPostFromLinkError) : LoadPostFromLinkCallState
}
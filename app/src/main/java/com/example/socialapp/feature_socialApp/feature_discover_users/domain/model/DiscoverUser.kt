package com.example.socialapp.feature_socialApp.feature_discover_users.domain.model

import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest

data class DiscoverUser(
    val userId: String,
    val name: String = "",
    val profileImage: String? = null,
    val jobTitle: String = "",
    val sharedInterests: List<Interest> = emptyList(),
    val isFollowing: Boolean = false,
    val isFollowingLoading : Boolean = false //
)
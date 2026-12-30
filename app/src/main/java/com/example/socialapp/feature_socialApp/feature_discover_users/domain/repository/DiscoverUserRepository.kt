package com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository

import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser

interface DiscoverUserRepository {
    suspend fun fetchDiscoverUser() : List<DiscoverUser>
    // Returns true only if a new follow was actually written
    suspend fun followUser(targetUserId: String): Boolean
    suspend fun unFollowUser (targetUserId: String)

}
package com.example.socialapp.feature_socialApp.feature_settings.domain.repository

// One function per deletion step. Each one throws AccountException if it fails,
// and is safe to run twice: a second run simply finds nothing left to delete.
interface AccountDeletionRepository {
    // Step 1: notifications this user caused in OTHER people's inboxes
    suspend fun deleteNotificationsCausedByUser()

    // Step 2: everyone this user follows (their follower entry and follower count)
    suspend fun removeFollowing()

    // Step 3: everyone who follows this user (their "following" entry)
    suspend fun removeFollowers()

    // Step 4: the user's own posts, with their comments and likes
    suspend fun deleteOwnPosts()

    // Step 5: the user's comments on other people's posts (and fix those posts' comment counts)
    suspend fun deleteOwnComments()

    // Step 6: the user's likes on other people's posts (and fix those posts' like counts)
    suspend fun deleteOwnLikes()

    // AccountDeletionRepository: add
    suspend fun deleteConversations()   // Step 7
    suspend fun deleteOwnData()         // Step 8: the user's own notifications and settings
    suspend fun deletePresence()        // Step 9: online/offline status in Realtime Database
    suspend fun deleteProfile()         // Step 10: the users/{uid} document.
    suspend fun deleteReports()
}
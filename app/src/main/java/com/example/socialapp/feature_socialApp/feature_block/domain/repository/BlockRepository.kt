package com.example.socialapp.feature_socialApp.feature_block.domain.repository

import kotlinx.coroutines.flow.Flow

interface BlockRepository {
    // The ids of everyone I have blocked, kept up to date
    fun observeBlockedUserIds(): Flow<Set<String>>
    suspend fun blockUser(targetId: String): Result<Unit>
    suspend fun unblockUser(targetId: String): Result<Unit>
}
package com.example.socialapp.feature_socialApp.feature_block.domain.use_case

import com.example.socialapp.feature_socialApp.feature_block.domain.model.BlockedUser
import com.example.socialapp.feature_socialApp.feature_block.domain.repository.BlockRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBlockedUsersUseCase @Inject constructor(private val repository: BlockRepository) {
    operator fun invoke(): Flow<List<BlockedUser>> = repository.observeBlockedUsers()
}
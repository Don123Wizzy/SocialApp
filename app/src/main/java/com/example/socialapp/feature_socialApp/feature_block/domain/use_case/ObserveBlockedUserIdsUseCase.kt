package com.example.socialapp.feature_socialApp.feature_block.domain.use_case

import com.example.socialapp.feature_socialApp.feature_block.domain.repository.BlockRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBlockedUserIdsUseCase @Inject constructor(private val repository: BlockRepository) {
    operator fun invoke(): Flow<Set<String>> = repository.observeBlockedUserIds()
}
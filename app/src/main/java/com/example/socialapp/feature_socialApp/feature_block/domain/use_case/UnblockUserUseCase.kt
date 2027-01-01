package com.example.socialapp.feature_socialApp.feature_block.domain.use_case

import com.example.socialapp.feature_socialApp.feature_block.domain.repository.BlockRepository
import javax.inject.Inject

class UnblockUserUseCase @Inject constructor(private val repository: BlockRepository) {
    suspend operator fun invoke(targetId: String): Result<Unit> = repository.unblockUser(targetId)
}
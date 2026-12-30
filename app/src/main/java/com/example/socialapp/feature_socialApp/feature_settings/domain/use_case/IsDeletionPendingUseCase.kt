package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import javax.inject.Inject

// IsDeletionPendingUseCase.kt
class IsDeletionPendingUseCase @Inject constructor(
    private val accountRepository: AccountRepository
) {
    operator fun invoke(): Boolean = accountRepository.isDeletionPending()
}
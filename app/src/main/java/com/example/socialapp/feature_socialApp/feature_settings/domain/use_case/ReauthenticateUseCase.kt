package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import javax.inject.Inject

class ReauthenticateUseCase @Inject constructor(
    private val accountRepository: AccountRepository
) {
    suspend fun withPassword(password: String): Result<Unit> =
        accountRepository.reauthenticateWithPassword(password)

    suspend fun withGoogle(idToken: String): Result<Unit> =
        accountRepository.reauthenticateWithGoogle(idToken)
}
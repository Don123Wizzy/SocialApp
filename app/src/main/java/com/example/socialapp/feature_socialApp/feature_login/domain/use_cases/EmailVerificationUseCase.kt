package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import com.example.socialapp.feature_socialApp.feature_login.domain.repository.EmailVerificationRepository
import javax.inject.Inject

// EmailVerificationUseCase.kt
// Groups the operations of this one screen, like your LoginUseCase groups the login ones
class EmailVerificationUseCase @Inject constructor(
    private val repository: EmailVerificationRepository
) {
    fun email(): String = repository.currentEmail().orEmpty()
    suspend fun refresh(): Result<Boolean> = repository.refreshVerificationStatus()
    suspend fun resend(): Result<Unit> = repository.sendVerificationEmail()
    suspend fun discardAccount(): Result<Unit> = repository.discardUnverifiedAccount()
    fun signOut() = repository.signOut()
}
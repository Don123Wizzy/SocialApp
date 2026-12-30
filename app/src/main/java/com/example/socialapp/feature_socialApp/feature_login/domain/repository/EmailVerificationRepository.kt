package com.example.socialapp.feature_socialApp.feature_login.domain.repository

// EmailVerificationRepository.kt
interface EmailVerificationRepository {
    // The address the verification link was sent to
    fun currentEmail(): String?

    // Asks Firebase for the newest version of the account. true = the email is now verified.
    suspend fun refreshVerificationStatus(): Result<Boolean>

    // Sends the verification email again
    suspend fun sendVerificationEmail(): Result<Unit>

    // For a typo in the email: deletes the unverified account so the user can sign up again
    suspend fun discardUnverifiedAccount(): Result<Unit>

    fun signOut()
}
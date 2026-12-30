package com.example.socialapp.feature_socialApp.feature_settings.domain.repository

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.SignInMethod

// AccountRepository.kt
interface AccountRepository {
    // EMAIL or GOOGLE, from the providers attached to the signed-in user
    fun getSignInMethod(): SignInMethod

    // Proves the user is really them. Failures carry an AccountException.
    suspend fun reauthenticateWithPassword(password: String): Result<Unit>
    suspend fun reauthenticateWithGoogle(idToken: String): Result<Unit>

    // The phone-side "deletion pending" marker (see the plan)
    fun markDeletionPending()
    fun clearDeletionPending()
    fun isDeletionPending(): Boolean

    // AccountRepository: add
    // Step 11: deletes the Firebase login itself. Always the last thing that happens.
    suspend fun deleteAuthAccount(): Result<Unit>


}
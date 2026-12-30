package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import javax.inject.Inject

// EnsureUserProfileUseCase.kt
// "Make sure this user has a profile document". Returns true if it had to be created
// (a brand-new account that still needs the profile and interests screens).
class EnsureUserProfileUseCase @Inject constructor(
    private val loginRepository: LoginRepository
) {
    suspend operator fun invoke(): Result<Boolean> = loginRepository.ensureUserProfile()
}
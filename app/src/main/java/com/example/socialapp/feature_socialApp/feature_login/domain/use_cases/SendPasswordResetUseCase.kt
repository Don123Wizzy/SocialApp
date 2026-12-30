package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import com.example.socialapp.feature_socialApp.feature_login.domain.util.EmailValidator
import javax.inject.Inject

// SendPasswordResetUseCase.kt
class SendPasswordResetUseCase @Inject constructor(
    private val loginRepository: LoginRepository
) {
    suspend operator fun invoke(rawEmail: String): Result<Unit> {
        val email = EmailValidator.normalize(rawEmail)

        // The rule lives here, so any screen that asks for a reset gets it
        if (!EmailValidator.isValid(email)) {
            return Result.failure(PasswordResetException(PasswordResetFailure.InvalidEmail))
        }
        return loginRepository.sendPasswordResetEmail(email)
    }
}
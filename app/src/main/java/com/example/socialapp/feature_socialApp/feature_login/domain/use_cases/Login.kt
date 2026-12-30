package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.model.SignInWithEmailAndPasswordResult
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import javax.inject.Inject

// Login.kt (replace)
class Login @Inject constructor(
    private val repository: LoginRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<SignInWithEmailAndPasswordResult> {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || password.isEmpty()) {
            return Result.failure(LoginException(LoginFailure.EmptyInput))
        }
        // No EmailValidator here on purpose: an older account with an unusual (but real) address
        // must never be locked out by OUR format rule. Firebase decides if the login is right.
        return repository.login(cleanEmail, password)
    }
}
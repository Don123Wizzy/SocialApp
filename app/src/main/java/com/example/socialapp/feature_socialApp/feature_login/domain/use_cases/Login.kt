package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import com.example.socialapp.feature_socialApp.feature_login.domain.model.SignInWithEmailAndPasswordResult
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import javax.inject.Inject

class Login @Inject constructor (
    val repository: LoginRepository
) {

    suspend operator fun invoke(email: String, password: String) : Result<SignInWithEmailAndPasswordResult> {
        return if (email.isNotEmpty() || password.isNotEmpty()) {
            repository.login(email,password)
        }else {
            Result.failure<SignInWithEmailAndPasswordResult>(Exception("Email or password cannot be empty"))
        }
    }
}
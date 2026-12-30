package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases

import android.util.Log
import com.example.socialapp.feature_socialApp.feature_login.domain.model.AuthState
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import javax.inject.Inject

// CheckAuthStateUseCase.kt (replace)
class CheckAuthStateUseCase @Inject constructor(
    private val loginRepository: LoginRepository
) {
    operator fun invoke(): AuthState = loginRepository.getAuthState()
}
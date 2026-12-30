package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.SignInMethod
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import javax.inject.Inject

class GetSignInMethodUseCase @Inject constructor(
    private val accountRepository: AccountRepository
) {
    operator fun invoke(): SignInMethod = accountRepository.getSignInMethod()
}
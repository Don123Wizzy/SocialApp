package com.example.socialapp.feature_socialApp.feature_create_acct.domain.use_case

import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.CreateAcctModel
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpException
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository.CreateAcctRepository
import com.example.socialapp.feature_socialApp.feature_login.domain.util.EmailValidator
import javax.inject.Inject

// SignUpUseCase.kt
class SignUpUseCase @Inject constructor(
    private val createAcctRepository: CreateAcctRepository
) {
    suspend operator fun invoke(
        fullName: String, email: String, password: String, confirmPassword: String
    ): Result<CreateAcctModel> {

        // Tidy what was typed: no stray spaces, one space between words, a lowercase email
        val name = fullName.trim().replace(Regex("\\s+"), " ")
        val cleanEmail = EmailValidator.normalize(email)

        // The rules, in the order the form shows its fields
        if (name.length !in 2..MAX_NAME_LENGTH) return fail(SignUpFailure.InvalidName)
        if (!EmailValidator.isValid(cleanEmail)) return fail(SignUpFailure.InvalidEmail)
        if (password.length < MIN_PASSWORD_LENGTH) return fail(SignUpFailure.WeakPassword)
        if (password != confirmPassword) return fail(SignUpFailure.PasswordMismatch)

        return createAcctRepository.createAcct(name, cleanEmail, password)
    }

    private fun fail(failure: SignUpFailure) = Result.failure<CreateAcctModel>(SignUpException(failure))
    //When any of my business logic is violated the above fail function called

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
        const val MAX_NAME_LENGTH = 50
    }
}
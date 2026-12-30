package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure

sealed class CreateAcctEvents {
    data class FullName (val fullName : String) : CreateAcctEvents()
    data class Email (val email : String) : CreateAcctEvents()
    data class Password (val password : String) : CreateAcctEvents()
    data class ConfirmPassword (val confirmPassword : String) : CreateAcctEvents()
    data class SignUp(val fullName: String, val email: String, val password : String, val confirmPassword : String) : CreateAcctEvents()
    sealed class OneTimeEvents : CreateAcctEvents() {
        data class ShowToast(val message: String) : OneTimeEvents()
        data class ShowError(val error: String) : OneTimeEvents()
        object NavigateToCompleteProfileScreen : OneTimeEvents()
        data class ShowFailure(val failure: SignUpFailure) : OneTimeEvents()
        object NavigateToVerifyEmail : OneTimeEvents()
        object BackToLogin : OneTimeEvents()
    }
}
package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

data class CreateAcctState(
    val fullName : String = "",
    val email : String = "",
    val password : String = "",
    val confirmPassword : String = ""
)

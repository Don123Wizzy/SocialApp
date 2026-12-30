package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure

// CreateAcctState.kt
data class CreateAcctState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,           // waiting for Firebase
    val error: SignUpFailure? = null          // a problem to show under one of the fields
)
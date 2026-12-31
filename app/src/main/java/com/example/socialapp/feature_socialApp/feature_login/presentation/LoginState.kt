package com.example.socialapp.feature_socialApp.feature_login.presentation

import com.example.socialapp.feature_socialApp.feature_login.domain.model.AuthState

// LoginState.kt
data class LoginState(
    val email: String = "",
    val password: String = "",
    val userName: String = "",
    val errorMessage: String = "",
    val isLoading: Boolean = false,          // an email login is running
    val authState: AuthState? = null,         // null = still checking (the splash screen stays up)
    val isGoogleLoading: Boolean = false    // a Google sign-in is running
)
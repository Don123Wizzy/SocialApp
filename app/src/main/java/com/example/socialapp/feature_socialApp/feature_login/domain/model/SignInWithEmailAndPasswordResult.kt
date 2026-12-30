package com.example.socialapp.feature_socialApp.feature_login.domain.model


data class SignInWithEmailAndPasswordResult (
    val userName : String,
    val userId : String,
    val isEmailVerified: Boolean

)

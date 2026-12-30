package com.example.socialapp.feature_socialApp.feature_login.domain.model

import android.net.Uri


// This model was intended to return the user google name and then display it when logging in the user
data class GoogleUserNameAndProfile(
    val googleUserName : String,
    val googleProfileUrl : Uri? = null,
    val isNewProfile: Boolean = false    // true: a profile was just created, so go to profile setup
)

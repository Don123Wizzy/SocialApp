package com.example.socialapp.feature_socialApp.feature_UserProfile.presentation

import android.net.Uri

data class UserProfileState (
    val profileImage : Uri? = null,
    val userName : String? = null,
    val jobTitle : String = "",
    val bio : String = "",
    val uploadedUrl : String? = null,
    val isUploadingPhoto : Boolean = false

)
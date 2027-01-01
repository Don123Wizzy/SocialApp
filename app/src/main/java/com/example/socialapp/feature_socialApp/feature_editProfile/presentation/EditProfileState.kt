package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

data class EditProfileState(
    val fullName : String = "",
    val jobTitle : String =  "",
    val shortBio : String = "",
    val isLoading : Boolean = true,      // the saved details are still being fetched
    val isSaving : Boolean = false
)
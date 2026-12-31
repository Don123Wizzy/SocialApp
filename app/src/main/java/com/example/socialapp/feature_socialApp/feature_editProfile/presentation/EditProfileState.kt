package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

data class EditProfileState(
    val fullName : String = "",
    val jobTitle : String =  "",
    val shortBio : String = "",
    val isSaving : Boolean = false
)
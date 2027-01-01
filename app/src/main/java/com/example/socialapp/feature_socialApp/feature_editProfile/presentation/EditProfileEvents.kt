package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

sealed class EditProfileEvents {

    data class FullName(val message: String) : EditProfileEvents()
    data class JobTitle(val message: String) : EditProfileEvents()
    data class ShortBio(val message: String) : EditProfileEvents()
    object SaveButton : EditProfileEvents()
    data class FireStoreSavedProfileFailedEvent(val errorMessage: String) : EditProfileEvents()

    data class FireStoreSavedProfileSuccessEvent(val successMessage: String) : EditProfileEvents()
    data class ProfileLoadFailed(val errorMessage: String) : EditProfileEvents()
}
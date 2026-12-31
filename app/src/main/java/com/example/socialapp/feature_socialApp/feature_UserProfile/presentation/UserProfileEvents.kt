package com.example.socialapp.feature_socialApp.feature_UserProfile.presentation

import android.net.Uri

sealed class UserProfileEvents {
    object EditUserWrittenDetailsButton : UserProfileEvents()
    object EditUserVisualDetailsButton : UserProfileEvents()
    data class FetchProfileFailedError (val errorMessage : String) : UserProfileEvents()

    data class UserNotLoggedInError (val errorMessage : String) : UserProfileEvents()
    object StartEditActivity : UserProfileEvents()

    data class UploadImage(var uri : Uri?) : UserProfileEvents()
    data class PhotoUploadFailed(val errorMessage : String) : UserProfileEvents()

}
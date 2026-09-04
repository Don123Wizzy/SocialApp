package com.example.socialapp.feature_socialApp.feature_UserProfile.domain.use_case

import android.net.Uri
import android.util.Log
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository.UserProfileRepository
import javax.inject.Inject

class EditProfileImageUseCase @Inject constructor(
    val repository: UserProfileRepository
) {
    suspend operator fun invoke (uri : Uri) {
        repository.editUserImage(uri)
    }
}
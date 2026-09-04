package com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository

import android.net.Uri
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.model.UserProfileData
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
     fun getUserProfile () : Flow<Users>
     suspend fun editUserImage(uri : Uri)

}
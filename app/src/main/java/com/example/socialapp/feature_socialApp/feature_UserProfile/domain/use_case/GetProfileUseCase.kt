package com.example.socialapp.feature_socialApp.feature_UserProfile.domain.use_case

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: UserProfileRepository
) {
    operator fun invoke(): Flow<Users> {
        return repository.getUserProfile()
    }

}
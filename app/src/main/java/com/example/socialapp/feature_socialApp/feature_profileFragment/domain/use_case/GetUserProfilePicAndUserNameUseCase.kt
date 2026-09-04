package com.example.socialapp.feature_socialApp.feature_profileFragment.domain.use_case

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_profileFragment.domain.repository.UserDetailRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetUserProfilePicAndUserNameUseCase @Inject constructor(
    private val userDetailRepository: UserDetailRepository
) {
    suspend operator fun invoke () : Flow<Users> {
        return userDetailRepository.getUserProfilePicAndUserName()
    }
}
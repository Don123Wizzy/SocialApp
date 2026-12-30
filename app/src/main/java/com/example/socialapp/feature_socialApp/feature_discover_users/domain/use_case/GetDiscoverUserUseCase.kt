package com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case

import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository.DiscoverUserRepository
import javax.inject.Inject

class GetDiscoverUserUseCase @Inject constructor(
    private val discoverUserRepository: DiscoverUserRepository
) {
    suspend operator fun invoke() : List<DiscoverUser> {
        return discoverUserRepository.fetchDiscoverUser()
    }
}
package com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case

import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository.DiscoverUserRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GetDiscoverUserUseCase @Inject constructor(
    private val discoverUserRepository: DiscoverUserRepository,
    private val observeBlockedUserIds: ObserveBlockedUserIdsUseCase
) {
    suspend operator fun invoke(): List<DiscoverUser> {
        val blocked = observeBlockedUserIds().first()
        return discoverUserRepository.fetchDiscoverUser().filterNot { it.userId in blocked }
    }
}
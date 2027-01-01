package com.example.socialapp.feature_socialApp.feature_search_fragment.domain.use_case

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SearchUsersUseCase @Inject constructor(
    private val repository: SearchRepository,
    private val observeBlockedUserIds: ObserveBlockedUserIdsUseCase
) {
    suspend operator fun invoke(query: String): List<Users> {
        val blocked = observeBlockedUserIds().first()
        return repository.searchUsers(query).filterNot { it.userId in blocked }
    }
}
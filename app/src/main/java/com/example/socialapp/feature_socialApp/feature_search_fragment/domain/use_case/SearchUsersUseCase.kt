package com.example.socialapp.feature_socialApp.feature_search_fragment.domain.use_case

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import javax.inject.Inject

class SearchUsersUseCase @Inject constructor(
    private val repository: SearchRepository
) {
    suspend operator fun invoke(query: String) : List<Users>{
        return repository.searchUsers(query)
    }
}
package com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository

import com.example.socialapp.data.Users


interface SearchRepository {
    suspend fun searchUsers(query : String) : List<Users>
}
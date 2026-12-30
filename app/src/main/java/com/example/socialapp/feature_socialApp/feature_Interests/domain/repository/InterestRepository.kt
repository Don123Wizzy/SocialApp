package com.example.socialapp.feature_socialApp.feature_Interests.domain.repository

import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest

interface InterestRepository {
    suspend fun saveUserInterests(
        interests: Set<Interest>
    )
}
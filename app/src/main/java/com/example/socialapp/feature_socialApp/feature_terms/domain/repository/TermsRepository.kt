package com.example.socialapp.feature_socialApp.feature_terms.domain.repository

interface TermsRepository {
    suspend fun needsToAccept(): Boolean
    suspend fun accept(): Result<Unit>
}
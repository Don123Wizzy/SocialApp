package com.example.socialapp.feature_socialApp.feature_editProfile.domain.repository

interface SaveRepository {
    suspend fun saveEdit (fullName : String, jobTitle : String, shortBio : String) : Result<Unit>
}
package com.example.socialapp.feature_socialApp.feature_editProfile.domain.use_case

import com.example.socialapp.feature_socialApp.feature_editProfile.domain.repository.SaveRepository
import javax.inject.Inject

class SaveEditUseCase @Inject constructor(
    val saveRepository: SaveRepository
) {
    suspend operator fun invoke ( fullName : String, jobTitle : String, shortBio : String) : Result<Unit> {
        return saveRepository.saveEdit(fullName,jobTitle,shortBio)

    }
}
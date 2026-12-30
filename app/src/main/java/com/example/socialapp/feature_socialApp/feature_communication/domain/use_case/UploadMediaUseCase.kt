package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import javax.inject.Inject

class UploadMediaUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {
    suspend operator fun invoke(
        mediaItem: LocalMediaItem
    ): Result<String> {
        return communicationRepository.uploadMedia(mediaItem)
    }
}
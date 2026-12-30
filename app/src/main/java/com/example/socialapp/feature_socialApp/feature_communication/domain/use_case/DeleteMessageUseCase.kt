package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import javax.inject.Inject

class DeleteMessageUseCase @Inject constructor(
    private val repository: CommunicationRepository
) {
    suspend operator fun invoke (messageId : String, receiverId : String) {
        repository.deleteMessage(messageId, receiverId)
    }
}
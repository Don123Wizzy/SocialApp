package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {

    suspend operator fun invoke(message: Message) {
        val hasContent = message.text.isNotBlank() || message.mediaItems.isNotEmpty()

        if (!hasContent) return

        communicationRepository.sendMessage(message)
    }
}
package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveMessageUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {
    operator fun invoke (receiverId: String) : Flow<List<Message>> {
        return communicationRepository.observeMessages(receiverId)
    }
}
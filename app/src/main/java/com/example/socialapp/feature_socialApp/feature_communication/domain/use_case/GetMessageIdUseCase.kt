package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import javax.inject.Inject

class GetMessageIdUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {
    operator fun invoke(receiverId : String) : String{
        return communicationRepository.getMessageId(receiverId)
    }
}
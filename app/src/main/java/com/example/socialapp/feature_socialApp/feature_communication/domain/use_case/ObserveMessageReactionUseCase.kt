package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageReaction
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveMessageReactionUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {
    operator fun invoke(message: Message): Flow<List<MessageReaction>> {
        return communicationRepository.observeMessageReaction(message)
    }
}
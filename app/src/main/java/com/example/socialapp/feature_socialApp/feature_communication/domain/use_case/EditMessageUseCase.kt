package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.data.repository.CommunicationRepositoryImpl
import javax.inject.Inject

class EditMessageUseCase @Inject constructor(
    private val communicationRepositoryImpl: CommunicationRepositoryImpl
) {
    suspend operator fun invoke (editedMessageText : String, receiverId: String, messageId : String){
        communicationRepositoryImpl.editMessage(editedMessageText, receiverId, messageId)
    }
}
package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import javax.inject.Inject

class ForwardMessageUseCase @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase
) {
    /** Sends a fresh copy of [original] to one person. */
    suspend operator fun invoke(original: Message, receiverId: String, newMessageId: String) {
        sendMessageUseCase(
            Message(
                messageId = newMessageId,
                receiverId = receiverId,
                text = original.text,
                mediaItems = original.mediaItems,
                isForwarded = true
            )
        )
    }
}
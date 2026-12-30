package com.example.socialapp.feature_socialApp.feature_communication.domain.repository

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageReaction
import kotlinx.coroutines.flow.Flow

interface CommunicationRepository {
    suspend fun sendMessage(message : Message)

    fun observeMessages(receiverId: String) : Flow<List<Message>>

    fun getCurrentUserId (): String

    fun getMessageId (receiverId: String) : String

    suspend fun deleteMessage (messageId : String, receiverId: String)
    suspend fun editMessage (editedMessageText : String, receiverId: String, messageId : String)

    suspend fun addOrUpdateMessageReaction(message : Message, emoji: String)

    suspend fun deleteMessageReaction (message: Message)

    fun observeMessageReaction (message : Message) : Flow<List<MessageReaction>>

    suspend fun uploadMedia(mediaItem: LocalMediaItem): Result<String>

    // true while the other person's account exists, false once it is deleted
    fun observeOtherUserAccountExists(userId: String): Flow<Boolean>
}
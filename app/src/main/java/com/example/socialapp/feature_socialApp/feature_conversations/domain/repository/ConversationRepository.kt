package com.example.socialapp.feature_socialApp.feature_conversations.domain.repository

import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeConversation () : Flow<List<Conversation>>
    suspend fun resetUnreadCount (conversationId : String)
}
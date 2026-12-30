package com.example.socialapp.feature_socialApp.feature_conversations.presentation

import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationError
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

data class ConversationState(
    val isLoading : Boolean = true,
    val conversations : List<Conversation> = emptyList(),
    val conversationError : ConversationError = ConversationError.None
)

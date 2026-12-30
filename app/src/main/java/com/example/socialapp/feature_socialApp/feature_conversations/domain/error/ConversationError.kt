package com.example.socialapp.feature_socialApp.feature_conversations.domain.error

sealed interface ConversationError {
    data object None : ConversationError
    data object NetworkIssue : ConversationError
    data object Unknown : ConversationError
    data object UnidentifiedUser : ConversationError
}
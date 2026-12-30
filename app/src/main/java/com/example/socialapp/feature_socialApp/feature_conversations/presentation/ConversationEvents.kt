package com.example.socialapp.feature_socialApp.feature_conversations.presentation

import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation

sealed class ConversationEvents {
    data object NavigateToLogin : ConversationEvents()
    data object NavigateToDiscoverScreen : ConversationEvents()
    data class NavigateToChatActivity(val conversation : Conversation) : ConversationEvents()

}
package com.example.socialapp.feature_socialApp.feature_conversations.domain.use_case

import com.example.socialapp.feature_socialApp.feature_conversations.domain.repository.ConversationRepository
import javax.inject.Inject

class ResetUnreadCountUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository
) {
    suspend operator fun invoke (conversationId : String ){
        conversationRepository.resetUnreadCount(conversationId)
    }
}
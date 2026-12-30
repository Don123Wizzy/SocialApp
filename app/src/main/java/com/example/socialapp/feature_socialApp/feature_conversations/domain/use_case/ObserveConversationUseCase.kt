package com.example.socialapp.feature_socialApp.feature_conversations.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import com.example.socialapp.feature_socialApp.feature_conversations.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveConversationUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository
) {
    operator fun invoke () : Flow<List<Conversation>> {
        return conversationRepository.observeConversation()
    }

}
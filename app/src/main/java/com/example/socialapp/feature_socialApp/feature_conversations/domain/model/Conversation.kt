package com.example.socialapp.feature_socialApp.feature_conversations.domain.model

data class Conversation(
    val conversationId : String = "",
    val imagePicUrl: String? = null,
    val userName: String = "",
    val lastMessage: String = "",
    val textTime: Long = 0L,
    val unReadMessagesCount: Int = 0,
    val otherUserId : String = "",
    val lastMessageId : String = ""
)
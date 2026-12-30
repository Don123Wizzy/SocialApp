package com.example.socialapp.feature_socialApp.feature_communication.presentation

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message

data class ChatState(
    val messageText : String = "",
    val messageChat : List<Message> = emptyList()
)

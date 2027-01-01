package com.example.socialapp.feature_socialApp.feature_communication.presentation

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message

sealed class ChatEvents {
    data class MakeMessage (val message : String) : ChatEvents()
    data class SendMessage (val message : Message) : ChatEvents()
    data class ObserveMessages (val receiverId : String) : ChatEvents()

    data class DeleteMessage (val message : Message) : ChatEvents()
    data class OpenOtherUserProfile (val receiverId: String) : ChatEvents()
    sealed class OneTimeEvents : ChatEvents() {
        data object UnauthenticatedUserToLogin : OneTimeEvents()
        data object OnMenuCopyClicked : OneTimeEvents()
        data object BlockFailed : OneTimeEvents()

    }
}
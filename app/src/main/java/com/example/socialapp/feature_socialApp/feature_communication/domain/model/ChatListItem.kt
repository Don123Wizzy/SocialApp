package com.example.socialapp.feature_socialApp.feature_communication.domain.model

sealed interface ChatListItem {

    data class MessageItem(
        val message: Message,
        val localMediaItems: List<LocalMediaItem> = emptyList(),
        val mediaUploadItems: List<MediaUploadItem> = emptyList()
    ) : ChatListItem

    data class DateHeader(
        val date: String
    ) : ChatListItem
}
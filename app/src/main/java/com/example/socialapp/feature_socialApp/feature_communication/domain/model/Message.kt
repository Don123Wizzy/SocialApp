package com.example.socialapp.feature_socialApp.feature_communication.domain.model

import com.cloudinary.android.uploadwidget.utils.MediaType

data class Message(
    val messageId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val text: String = "",
    val timestamp: Long = 0L,
    val status: MessageStatus = MessageStatus.SENT,
    val isDeleted: Boolean = false,
    val isEdited: Boolean = false,
    val isForwarded: Boolean = false,
    val messageFailureType: MessageFailureType = MessageFailureType.NONE,
    val reactions: List<MessageReaction> = emptyList(),

    // Persisted (remote) media only. Local upload progress lives in
    // MediaUploadItem, NOT here. The old `mediaUploadState` field was removed
    // because nothing could keep it accurate per attachment.
    // If the compiler complains somewhere, delete that reference.
    val mediaItems: List<MediaItem> = emptyList(),

    // Reply information
    val replyToMessageId: String? = null,
    val replyToMessageText: String? = null,
    val replyToSenderId: String? = null
) {

    val hasMedia: Boolean
        get() = mediaItems.isNotEmpty()

    /**
     * Short text describing the message: used for the conversation's
     * lastMessage and for reply previews. A media-only message has blank
     * text, so it falls back to "Photo", "Video", etc.
     * Text messages are unchanged: they return their own text.
     */
    val previewText: String
        get() {
            if (text.isNotBlank()) return text
            if (mediaItems.isEmpty()) return ""

            val images = mediaItems.count { it.type == MediaType.IMAGE }
            val videos = mediaItems.size - images

            return when {
                videos == 0 -> if (images == 1) "📷 Photo" else "📷 $images photos"
                images == 0 -> if (videos == 1) "🎥 Video" else "🎥 $videos videos"
                else -> "📎 ${mediaItems.size} attachments"
            }
        }
}
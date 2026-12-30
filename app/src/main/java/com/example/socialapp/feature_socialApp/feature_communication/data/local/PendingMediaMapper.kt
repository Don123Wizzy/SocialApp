package com.example.socialapp.feature_socialApp.feature_communication.data.local

import android.net.Uri
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageFailureType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus

// MAPPING: database rows -> what the chat screen already understands
// ═════════════════════════════════════════════════════════════════════════

data class PendingMediaMessage(
    val message: Message,
    val uploads: List<MediaUploadItem>
)

fun PendingMessageWithAttachments.toPendingMediaMessage(): PendingMediaMessage =
    PendingMediaMessage(
        message = Message(
            messageId = message.messageId,
            senderId = message.senderId,
            receiverId = message.receiverId,
            text = message.text,
            timestamp = message.timestamp,
            status = message.status,
            messageFailureType = if (message.status == MessageStatus.FAILED) {
                MessageFailureType.SEND
            } else {
                MessageFailureType.NONE
            },
            mediaItems = emptyList() // remote items only come from Firestore
        ),
        uploads = attachments.sortedBy { it.position }.map { attachment ->
            MediaUploadItem(
                localMedia = LocalMediaItem(Uri.parse(attachment.uri), attachment.type),
                remoteUrl = attachment.remoteUrl,
                uploadState = attachment.uploadState
            )
        }
    )

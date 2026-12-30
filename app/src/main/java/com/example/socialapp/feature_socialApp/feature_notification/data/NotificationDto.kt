package com.example.socialapp.feature_socialApp.feature_notification.data

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.google.firebase.database.PropertyName
import com.google.firebase.Timestamp

// Mirrors the Firestore document exactly. Used only for reading.
data class NotificationDto(
    val type: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorProfileImage: String? = null,
    val postId: String? = null,
    val postPreviewImage: String? = null,
    val commentId: String? = null,
    val createdAt: Timestamp? = null
)

// Returns null for unknown types so one bad document can't break the whole list
//The toDomain main work is to convert DTO to domain model
fun NotificationDto.toDomain(id: String, isRead: Boolean): NotificationItem? {
    val notificationType = runCatching { NotificationType.valueOf(type) }.getOrNull()
        ?: return null
    return NotificationItem(
        id = id,
        type = notificationType,
        actorId = actorId,
        actorName = actorName,
        actorProfileImage = actorProfileImage,
        postId = postId,
        postPreviewImage = postPreviewImage,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isRead = isRead,
        // Copy the stored comment ID into the screen model so the click can pass it on
        commentId = commentId
    )
}
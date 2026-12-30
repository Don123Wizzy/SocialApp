package com.example.socialapp.feature_socialApp.feature_notification.domain.model

enum class NotificationType { FOLLOW, LIKE, COMMENT, REPLY }

data class NotificationItem(
    val id: String,
    val type: NotificationType,
    val actorId: String,
    val actorName: String,
    val actorProfileImage: String?,
    val postId: String?,            // null for FOLLOW
    val postPreviewImage: String?,  // null for FOLLOW or text-only posts
    val timestamp: Long,             // epoch millis; formatting is the adapter's job
    val isRead: Boolean,
    // ID of the comment that triggered this notification (null for FOLLOW and LIKE)
    val commentId: String?
)
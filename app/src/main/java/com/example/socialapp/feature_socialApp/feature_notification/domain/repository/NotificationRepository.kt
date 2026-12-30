package com.example.socialapp.feature_socialApp.feature_notification.domain.repository

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {

    // Real-time list for the current user, newest first.
    // Failures are thrown inside the Flow and mapped in the data layer.
    fun observeNotifications(): Flow<List<NotificationItem>>

    // The actor is always the current user, taken from FirebaseAuth in the data layer.
    suspend fun createNotification(
        type: NotificationType,
        targetUserId: String? = null,   // FOLLOW only
        postId: String? = null,         // LIKE and COMMENT
        commentId: String? = null,       // COMMENT only
        replyId: String? = null
    ): Result<Unit>

    suspend fun deleteNotification(notificationId: String): Result<Unit>

    // For marking a notification objet AsRead
    suspend fun markAsRead(notificationId: String): Result<Unit>

    // NotificationRepository: add
    fun observeUnreadCount(): Flow<Int>
}
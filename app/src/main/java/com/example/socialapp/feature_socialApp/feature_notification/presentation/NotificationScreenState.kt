package com.example.socialapp.feature_socialApp.feature_notification.presentation

import com.example.socialapp.feature_socialApp.feature_notification.domain.error.NotificationError
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem

data class NotificationScreenState(
    val isLoading: Boolean = true,
    val notifications: List<NotificationItem> = emptyList(),
    val notificationError: NotificationError = NotificationError.None
) {
    val isEmpty: Boolean
        get() = !isLoading && notificationError is NotificationError.None && notifications.isEmpty()

    val unreadCount: Int
        get() = notifications.count { !it.isRead }
}
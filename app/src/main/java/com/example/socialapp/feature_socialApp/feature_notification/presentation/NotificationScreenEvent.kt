package com.example.socialapp.feature_socialApp.feature_notification.presentation

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem

sealed class NotificationScreenEvent {
    data class NotificationSwiped(val notificationId: String) : NotificationScreenEvent()
    data class UndoDelete(val notificationId: String) : NotificationScreenEvent()
    object Retry : NotificationScreenEvent()
    data class NotificationClicked(val item: NotificationItem) : NotificationScreenEvent()
}
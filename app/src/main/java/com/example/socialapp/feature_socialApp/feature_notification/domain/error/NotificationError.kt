package com.example.socialapp.feature_socialApp.feature_notification.domain.error

sealed class NotificationError {
    object None : NotificationError()
    object NetworkIssue : NotificationError()
    object Unknown : NotificationError()
}
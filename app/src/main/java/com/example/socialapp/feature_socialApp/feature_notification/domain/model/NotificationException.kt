package com.example.socialapp.feature_socialApp.feature_notification.domain.model

enum class NotificationFailure { NetworkIssue, UnidentifiedUser, Unknown }

class NotificationException(
    val failure: NotificationFailure,
    cause: Throwable? = null
) : Exception(cause)
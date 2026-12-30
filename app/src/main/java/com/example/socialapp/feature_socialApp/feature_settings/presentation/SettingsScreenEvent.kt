package com.example.socialapp.feature_socialApp.feature_settings.presentation

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode

sealed class SettingsScreenEvent {
    data class NotificationToggled(val type: NotificationType, val enabled: Boolean) : SettingsScreenEvent()
    data class ThemeSelected(val mode: ThemeMode) : SettingsScreenEvent()
}
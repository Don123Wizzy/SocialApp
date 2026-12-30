package com.example.socialapp.feature_socialApp.feature_settings.presentation

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.NotificationSettings
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode

data class SettingsScreenState(
    val notifications: NotificationSettings = NotificationSettings(),
    // false until the saved switches arrive. Until then the switches are disabled,
    // so the user can't see a wrong "on" and tap it.
    val notificationsLoaded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

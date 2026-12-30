package com.example.socialapp.feature_socialApp.feature_settings.domain.repository

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.NotificationSettings
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    // Live values: emits again whenever a switch changes
    fun observeNotificationSettings(): Flow<NotificationSettings>

    // Saves one switch for the current user
    suspend fun setNotificationEnabled(type: NotificationType, enabled: Boolean): Result<Unit>

    fun getThemeMode(): ThemeMode                  // saved choice; SYSTEM if none
    fun setThemeMode(mode: ThemeMode)              // remember the choice on this phone

}
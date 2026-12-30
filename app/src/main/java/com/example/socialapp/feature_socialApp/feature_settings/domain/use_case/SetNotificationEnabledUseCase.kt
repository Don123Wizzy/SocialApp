package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.SettingsRepository
import javax.inject.Inject

class SetNotificationEnabledUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(type: NotificationType, enabled: Boolean): Result<Unit> =
        settingsRepository.setNotificationEnabled(type, enabled)
}
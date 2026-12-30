package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.SettingsRepository
import javax.inject.Inject


class GetThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    operator fun invoke(): ThemeMode = settingsRepository.getThemeMode()
}
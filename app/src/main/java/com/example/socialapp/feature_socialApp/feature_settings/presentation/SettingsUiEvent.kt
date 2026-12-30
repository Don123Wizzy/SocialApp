package com.example.socialapp.feature_socialApp.feature_settings.presentation

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode

// One-time things the ViewModel tells the screen
sealed class SettingsUiEvent {
    data class ApplyTheme(val mode: ThemeMode) : SettingsUiEvent()
    object ShowSaveError : SettingsUiEvent()
    object ShowLoadError : SettingsUiEvent()
}
package com.example.socialapp.feature_socialApp.feature_settings.presentation

import androidx.appcompat.app.AppCompatDelegate
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode

object ThemeApplier {
    // Tells Android which theme to use. If the mode changed, Android recreates open screens by itself.
    fun apply(mode: ThemeMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }
}
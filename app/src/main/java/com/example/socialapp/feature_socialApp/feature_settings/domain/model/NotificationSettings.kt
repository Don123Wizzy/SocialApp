package com.example.socialapp.feature_socialApp.feature_settings.domain.model

// What the user has switched on. Everything is on by default.
data class NotificationSettings(
    val follows: Boolean = true,
    val likes: Boolean = true,
    val comments: Boolean = true
)
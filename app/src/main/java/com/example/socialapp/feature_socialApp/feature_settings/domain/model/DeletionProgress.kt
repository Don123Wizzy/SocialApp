package com.example.socialapp.feature_socialApp.feature_settings.domain.model

// DeletionProgress.kt

// The steps in the order they run. The screen turns each one into a label.
enum class DeletionStep {
    NOTIFICATIONS_SENT, FOLLOWING, FOLLOWERS, POSTS, COMMENTS, LIKES,
    CONVERSATIONS, OWN_DATA, PRESENCE, PROFILE, ACCOUNT, REPORTS
}

// What the screen hears while the deletion runs
sealed class DeletionProgress {
    data class Running(val step: DeletionStep, val number: Int, val total: Int) : DeletionProgress()
    data class Failed(val step: DeletionStep, val failure: AccountFailure) : DeletionProgress()
    object Done : DeletionProgress()
}
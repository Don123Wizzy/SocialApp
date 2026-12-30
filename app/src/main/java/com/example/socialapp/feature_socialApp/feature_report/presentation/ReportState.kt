package com.example.socialapp.feature_socialApp.feature_report.presentation

import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure

// ReportState.kt
// Everything the screen needs to draw itself. The screen reads this and decides nothing.
data class ReportState(
    val message: String = "",                 // what the user has typed so far
    val isSending: Boolean = false,           // true while we wait for the save
    val fieldError: ReportFailure? = null     // a problem with the TEXT itself (shown under the box)
)
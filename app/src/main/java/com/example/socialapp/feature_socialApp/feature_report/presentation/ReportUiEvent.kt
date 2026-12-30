package com.example.socialapp.feature_socialApp.feature_report.presentation

import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure

// ReportUiEvent.kt
// One-time things the ViewModel tells the screen
sealed class ReportUiEvent {
    object Sent : ReportUiEvent()                                  // saved: thank the user and close
    data class ShowError(val failure: ReportFailure) : ReportUiEvent()   // a problem that isn't about the text
}
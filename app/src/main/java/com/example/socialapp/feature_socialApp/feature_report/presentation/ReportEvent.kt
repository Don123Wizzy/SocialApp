package com.example.socialapp.feature_socialApp.feature_report.presentation

// ReportEvent.kt
// What the screen tells the ViewModel. It only reports what the user DID.
sealed class ReportEvent {
    data class MessageChanged(val message: String) : ReportEvent()
    object SendClicked : ReportEvent()
}
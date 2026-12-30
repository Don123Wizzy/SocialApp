package com.example.socialapp.feature_socialApp.feature_report.domain.model

// ReportException.kt

// The reasons a report can fail, named for what went wrong, not for how it was detected.
// The screen turns each one into a message, so it never has to know about Firebase.
enum class ReportFailure { EmptyMessage, MessageTooLong, NotSignedIn, NetworkIssue, Unknown }

class ReportException(
    val failure: ReportFailure,
    cause: Throwable? = null
) : Exception(cause)
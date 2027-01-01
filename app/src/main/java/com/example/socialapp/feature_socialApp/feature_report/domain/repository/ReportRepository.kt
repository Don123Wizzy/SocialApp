package com.example.socialapp.feature_socialApp.feature_report.domain.repository

import com.example.socialapp.feature_socialApp.feature_report.domain.model.UserReport

// ReportRepository.kt

// The contract. The domain layer says WHAT it needs ("save this report") and leaves HOW
// (Firestore, an email, anything else) to whoever implements it.
interface ReportRepository {
    // Saves one report. Who sent it, when, and the device details are added by the
    // implementation, so no screen can pretend to be someone else.
    suspend fun submitReport(message: String): Result<Unit>

    // A report about a person, a post or a comment
    suspend fun reportUser(report: UserReport): Result<Unit>
}
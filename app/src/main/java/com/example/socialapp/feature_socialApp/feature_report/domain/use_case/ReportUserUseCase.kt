package com.example.socialapp.feature_socialApp.feature_report.domain.use_case

import com.example.socialapp.feature_socialApp.feature_report.domain.model.UserReport
import com.example.socialapp.feature_socialApp.feature_report.domain.repository.ReportRepository
import javax.inject.Inject

class ReportUserUseCase @Inject constructor(private val repository: ReportRepository) {
    suspend operator fun invoke(report: UserReport): Result<Unit> =
        repository.reportUser(report.copy(details = report.details.trim().take(MAX_DETAILS)))

    companion object {
        const val MAX_DETAILS = 500
    }
}
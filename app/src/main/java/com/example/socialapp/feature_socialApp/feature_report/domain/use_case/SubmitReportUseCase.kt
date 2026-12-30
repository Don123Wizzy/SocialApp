package com.example.socialapp.feature_socialApp.feature_report.domain.use_case

import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportException
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure
import com.example.socialapp.feature_socialApp.feature_report.domain.repository.ReportRepository
import javax.inject.Inject

class SubmitReportUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    suspend  operator fun invoke(rawMessage :String) : Result<Unit> {
        val message = rawMessage.trim()

        if (message.isEmpty()) {
            return Result.failure(ReportException(ReportFailure.EmptyMessage))
        }

        if (message.length > MAX_LENGTH){
            return Result.failure(ReportException(ReportFailure.MessageTooLong))
        }

        return reportRepository.submitReport(message)
    }

    companion object {
        // Public so the screen can show the same number (a character counter), not a copy that could drift
        const val MAX_LENGTH = 2000

    }
}
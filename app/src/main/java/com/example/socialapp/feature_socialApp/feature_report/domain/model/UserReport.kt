package com.example.socialapp.feature_socialApp.feature_report.domain.model

enum class ReportType { USER, POST, COMMENT }

// The names are stored in Firestore and checked by the rules, so don't rename them
enum class ReportReason {
    SPAM, HARASSMENT, HATE, NUDITY, VIOLENCE, CHILD_SAFETY, SCAM, FAKE_ACCOUNT, OTHER
}

data class UserReport(
    val type: ReportType,
    val reportedUserId: String,
    val reason: ReportReason,
    val details: String,
    val postId: String? = null,
    val commentId: String? = null,
    val parentId: String? = null      // set when the comment is a reply
)
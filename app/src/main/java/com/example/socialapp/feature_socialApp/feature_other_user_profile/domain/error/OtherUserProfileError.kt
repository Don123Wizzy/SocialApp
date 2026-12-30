package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.error

interface OtherUserProfileError {
    data object NetworkIssue : OtherUserProfileError
    data object SomethingWentWrong : OtherUserProfileError
    data object Unknown : OtherUserProfileError
}
package com.example.socialapp.feature_socialApp.feature_communication.domain.error

sealed interface CommunicationError {
    data object NetworkIssue : CommunicationError
    data object RequestTimeout : CommunicationError
    data object Unauthenticated : CommunicationError
    data object PermissionDenied : CommunicationError
    data object Unknown : CommunicationError
    data object RecipientDeleted : CommunicationError   // the other person's account no longer exists

}
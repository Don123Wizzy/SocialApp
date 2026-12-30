package com.example.socialapp.feature_socialApp.feature_Interests.domain.error

sealed interface Error {
    data object None : Error
    data object Network : Error
    data object PermissionDenied : Error
    data object Unknown : Error
    data object UserNotAuthenticated : Error
}
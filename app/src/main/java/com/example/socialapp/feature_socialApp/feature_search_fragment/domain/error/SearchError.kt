package com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error

sealed interface SearchError {
    data object NetworkIssue : SearchError
    data object PermissionIssue : SearchError
}
package com.example.socialapp.feature_socialApp.feature_Interests.presentation

sealed class InterestEvents {
    data class InterestsChanged(
        val interests: Set<Interest>
    ) : InterestEvents()

    data object Continue: InterestEvents()
    data object SkipLater : InterestEvents()

}

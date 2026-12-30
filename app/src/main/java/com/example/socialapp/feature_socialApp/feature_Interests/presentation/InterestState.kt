package com.example.socialapp.feature_socialApp.feature_Interests.presentation

import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.Error

data class InterestState(
   val selectedInterest : Set<Interest> = emptySet(),
   val continueButtonState: ContinueButtonState = ContinueButtonState.Idle,
   val error : Error = Error.None
)

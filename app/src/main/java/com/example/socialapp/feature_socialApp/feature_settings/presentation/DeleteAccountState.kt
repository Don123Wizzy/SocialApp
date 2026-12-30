package com.example.socialapp.feature_socialApp.feature_settings.presentation

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.DeletionStep
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.SignInMethod

// DeleteAccountState.kt
enum class DeleteAccountStage { CONFIRM, RUNNING, FAILED }

data class DeleteAccountState(
    val stage: DeleteAccountStage = DeleteAccountStage.CONFIRM,
    val signInMethod: SignInMethod = SignInMethod.UNKNOWN,
    val password: String = "",
    val isVerifying: Boolean = false,          // checking the password or Google account
    val verifyError: AccountFailure? = null,   // why that check failed
    val runningStep: DeletionStep? = null,     // which step is running now
    val stepNumber: Int = 0,
    val stepTotal: Int = 0,
    val failedStep: DeletionStep? = null,      // which step stopped the deletion
    val failure: AccountFailure? = null        // and why
)
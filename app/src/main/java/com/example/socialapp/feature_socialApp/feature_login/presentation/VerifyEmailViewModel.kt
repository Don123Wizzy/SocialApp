package com.example.socialapp.feature_socialApp.feature_login.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.EmailVerificationUseCase
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.EnsureUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// VerifyEmailViewModel.kt
@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    private val emailVerification: EmailVerificationUseCase,
    private val ensureUserProfile: EnsureUserProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyEmailState(email = emailVerification.email()))
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<VerifyEmailUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // True while a check is running, so the 5-second timer and a button tap can't overlap
    private var checkInFlight = false

    fun onEvents(event: VerifyEmailEvent) {
        when (event) {
            VerifyEmailEvent.CheckClicked -> check(manual = true)
            VerifyEmailEvent.AutoCheck -> check(manual = false)
            VerifyEmailEvent.ResendClicked -> resend()
            VerifyEmailEvent.UseDifferentEmailConfirmed -> discardAccount()
            VerifyEmailEvent.SignOutClicked -> {
                emailVerification.signOut()
                sendEvent(VerifyEmailUiEvent.GoToLogin)
            }
        }
    }

    // manual = the user pressed the button: show progress, and say so if it isn't verified yet.
    // not manual = the quiet background check: show nothing unless it succeeds.
    private fun check(manual: Boolean) {
        if (checkInFlight || _uiState.value.isBusy) return
        checkInFlight = true
        if (manual) _uiState.update { it.copy(isChecking = true, message = null) }

        viewModelScope.launch {
            try {
                emailVerification.refresh().fold(
                    onSuccess = { verified ->
                        if (verified) finishVerification()
                        else if (manual) _uiState.update { it.copy(message = VerifyMessage.NotVerifiedYet) }
                    },
                    onFailure = { error ->
                        val failure = (error as? VerificationException)?.failure
                        when {
                            // The account no longer exists (deleted elsewhere): nothing left to verify
                            failure == VerificationFailure.NotSignedIn -> sendEvent(VerifyEmailUiEvent.GoToLogin)
                            manual -> _uiState.update { it.copy(message = messageFor(failure)) }
                        }
                    }
                )
            } finally {
                checkInFlight = false
                if (manual) _uiState.update { it.copy(isChecking = false) }
            }
        }
    }

    // Verified. Make sure the profile document exists, then decide where to send the user.
    // If this fails (say, no signal), the next automatic check simply tries again.
    private suspend fun finishVerification() {
        _uiState.update { it.copy(isBusy = true, message = null) }
        ensureUserProfile().fold(
            onSuccess = { created ->
                sendEvent(
                    if (created) VerifyEmailUiEvent.ContinueToOnboarding
                    else VerifyEmailUiEvent.ContinueToMain
                )
            },
            onFailure = { error ->
                _uiState.update { it.copy(isBusy = false, message = messageFor((error as? VerificationException)?.failure)) }
            }
        )
    }

    private fun resend() {
        val current = _uiState.value
        if (current.isResending || current.resendCooldownSeconds > 0 || current.isBusy) return
        _uiState.update { it.copy(isResending = true, message = null) }

        viewModelScope.launch {
            emailVerification.resend().fold(
                onSuccess = {
                    _uiState.update { it.copy(isResending = false, message = VerifyMessage.ResendSent) }
                    startCooldown()
                },
                onFailure = { error ->
                    val failure = (error as? VerificationException)?.failure
                    _uiState.update { it.copy(isResending = false, message = messageFor(failure)) }
                    // Firebase said "too many": wait before letting the user try again
                    if (failure == VerificationFailure.TooManyRequests) startCooldown()
                }
            )
        }
    }

    // "Use a different email": delete the unverified account so the user can sign up again
    private fun discardAccount() {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, message = null) }

        viewModelScope.launch {
            emailVerification.discardAccount().fold(
                onSuccess = { sendEvent(VerifyEmailUiEvent.GoToSignUp) },
                onFailure = { error ->
                    when ((error as? VerificationException)?.failure) {
                        // The email was verified in the meantime: keep the account and carry on
                        VerificationFailure.AlreadyVerified -> {
                            _uiState.update { it.copy(isBusy = false) }
                            check(manual = false)
                        }
                        // The account is already gone: signing up again is exactly what is wanted
                        VerificationFailure.NotSignedIn -> sendEvent(VerifyEmailUiEvent.GoToSignUp)
                        else -> _uiState.update {
                            it.copy(isBusy = false, message = messageFor((error as? VerificationException)?.failure))
                        }
                    }
                }
            )
        }
    }

    // A courtesy countdown. Firebase also limits how many emails it sends.
    private fun startCooldown() {
        viewModelScope.launch {
            for (secondsLeft in COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(resendCooldownSeconds = secondsLeft) }
                delay(1_000)
            }
            _uiState.update { it.copy(resendCooldownSeconds = 0) }
        }
    }

    private fun messageFor(failure: VerificationFailure?): VerifyMessage = when (failure) {
        VerificationFailure.TooManyRequests -> VerifyMessage.TooManyRequests
        VerificationFailure.NetworkIssue -> VerifyMessage.NetworkIssue
        else -> VerifyMessage.Unknown
    }

    private fun sendEvent(event: VerifyEmailUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    private companion object { const val COOLDOWN_SECONDS = 60 }
}
package com.example.socialapp.feature_socialApp.feature_login.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.SendPasswordResetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ForgotPasswordViewModel.kt
@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val sendPasswordResetUseCase: SendPasswordResetUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(event: ForgotPasswordEvent) {
        when (event) {
            // Typing clears the old error, so it doesn't nag while the user fixes the address
            is ForgotPasswordEvent.EmailChanged ->
                _uiState.update { it.copy(email = event.email, error = null) }
            ForgotPasswordEvent.SendClicked -> send()
        }
    }

    private fun send() {
        val current = _uiState.value
        // Guards: already sending, or still cooling down after the last request
        if (current.isSending || current.cooldownSeconds > 0) return

        _uiState.update { it.copy(isSending = true, error = null) }

        viewModelScope.launch {
            sendPasswordResetUseCase(current.email).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSending = false, sent = true) }
                    startCooldown()
                },
                onFailure = { error ->
                    val failure = (error as? PasswordResetException)?.failure ?: PasswordResetFailure.Unknown
                    _uiState.update { it.copy(isSending = false, error = failure) }
                }
            )
        }
    }

    // Counts down once a second. This is a courtesy: Firebase also limits requests on its side.
    private fun startCooldown() {
        viewModelScope.launch {
            for (secondsLeft in COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(cooldownSeconds = secondsLeft) }
                delay(1_000)
            }
            _uiState.update { it.copy(cooldownSeconds = 0) }
        }
    }

    private companion object { const val COOLDOWN_SECONDS = 60 }
}
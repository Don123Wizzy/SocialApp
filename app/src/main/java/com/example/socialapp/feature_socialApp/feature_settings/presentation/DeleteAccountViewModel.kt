package com.example.socialapp.feature_socialApp.feature_settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountException
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.DeletionProgress
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.DeleteAccountUseCase
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.GetSignInMethodUseCase
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.ReauthenticateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// DeleteAccountViewModel.kt
@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    getSignInMethodUseCase: GetSignInMethodUseCase,
    private val reauthenticateUseCase: ReauthenticateUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DeleteAccountState(signInMethod = getSignInMethodUseCase())
    )
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<DeleteAccountUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var deletionJob: Job? = null

    fun onEvents(event: DeleteAccountEvent) {
        when (event) {
            is DeleteAccountEvent.PasswordChanged ->
                _uiState.update { it.copy(password = event.password, verifyError = null) }

            DeleteAccountEvent.ConfirmWithPassword -> {
                val password = _uiState.value.password
                if (password.isNotBlank()) verifyThenDelete { reauthenticateUseCase.withPassword(password) }
            }

            is DeleteAccountEvent.GoogleTokenReceived ->
                verifyThenDelete { reauthenticateUseCase.withGoogle(event.idToken) }

            DeleteAccountEvent.Retry -> onRetry()
        }
    }

    // Step A: prove who the user is. Only if that works does the deletion start.
    private fun verifyThenDelete(verify: suspend () -> Result<Unit>) {
        if (_uiState.value.isVerifying) return   // already checking
        _uiState.update { it.copy(isVerifying = true, verifyError = null) }

        viewModelScope.launch {
            verify()
                .onSuccess {
                    // The password is not kept any longer than needed
                    _uiState.update { it.copy(isVerifying = false, password = "") }
                    startDeletion()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isVerifying = false,
                            verifyError = (error as? AccountException)?.failure ?: AccountFailure.Unknown
                        )
                    }
                }
        }
    }

    // Step B: run the eleven steps and show each one as it starts
    private fun startDeletion() {
        if (deletionJob?.isActive == true) return
        _uiState.update { it.copy(stage = DeleteAccountStage.RUNNING, failure = null, failedStep = null) }

        deletionJob = viewModelScope.launch {
            deleteAccountUseCase().collect { progress ->
                when (progress) {
                    is DeletionProgress.Running -> _uiState.update {
                        it.copy(runningStep = progress.step, stepNumber = progress.number, stepTotal = progress.total)
                    }
                    // DeleteAccountViewModel.startDeletion: replace the Failed branch
                    is DeletionProgress.Failed ->
                        if (progress.failure == AccountFailure.NotSignedIn) {
                            // Retrying can never work without a login, so don't offer it
                            _events.send(DeleteAccountUiEvent.SignedOut)
                        } else {
                            _uiState.update {
                                it.copy(stage = DeleteAccountStage.FAILED, failedStep = progress.step, failure = progress.failure)
                            }
                        }
                    DeletionProgress.Done -> _events.send(DeleteAccountUiEvent.Finished)
                }
            }
        }
    }

    // Retry usually just runs everything again: finished steps find nothing to delete.
    // But if Firebase says the sign-in is too old, the user must confirm again first.
    private fun onRetry() {
        if (_uiState.value.failure == AccountFailure.RecentLoginRequired) {
            _uiState.update {
                it.copy(stage = DeleteAccountStage.CONFIRM, password = "", verifyError = null)
            }
        } else {
            startDeletion()
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_report.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportException
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure
import com.example.socialapp.feature_socialApp.feature_report.domain.use_case.SubmitReportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ReportViewModel.kt
@HiltViewModel
class ReportViewModel @Inject constructor(
    private val submitReportUseCase: SubmitReportUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<ReportUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEvents(event: ReportEvent) {
        when (event) {
            is ReportEvent.MessageChanged ->
                // Typing again clears the old error, so it doesn't nag while the user fixes the text
                _uiState.update { it.copy(message = event.message, fieldError = null) }
            ReportEvent.SendClicked -> send()
        }
    }

    private fun send() {
        // Guard: a second tap while the first is still saving would send a duplicate report
        if (_uiState.value.isSending) return

        _uiState.update { it.copy(isSending = true, fieldError = null) }

        viewModelScope.launch {
            // The ViewModel doesn't check the text. The use case does: those are the rules.
            submitReportUseCase(_uiState.value.message).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSending = false) }
                    sendEvent(ReportUiEvent.Sent)
                },
                onFailure = { error ->
                    val failure = (error as? ReportException)?.failure ?: ReportFailure.Unknown
                    _uiState.update { it.copy(isSending = false) }

                    // Where should the problem appear?
                    //  - about the text itself -> under the text box (state, stays until the user edits)
                    //  - anything else (network...) -> a message that appears once (event)
                    when (failure) {
                        ReportFailure.EmptyMessage, ReportFailure.MessageTooLong ->
                            _uiState.update { it.copy(fieldError = failure) }
                        else -> sendEvent(ReportUiEvent.ShowError(failure))
                    }
                }
            )
        }
    }

    private fun sendEvent(event: ReportUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }
}
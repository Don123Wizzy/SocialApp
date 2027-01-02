package com.example.socialapp.feature_socialApp.feature_terms.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_terms.domain.use_case.AcceptTermsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TermsState(val isChecked: Boolean = false, val isSaving: Boolean = false)

enum class TermsResult { Accepted, Failed }

@HiltViewModel
class TermsViewModel @Inject constructor(
    private val acceptTermsUseCase: AcceptTermsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TermsState())
    val uiState = _uiState.asStateFlow()

    private val _results = Channel<TermsResult>(Channel.BUFFERED)
    val results = _results.receiveAsFlow()

    fun setChecked(checked: Boolean) = _uiState.update { it.copy(isChecked = checked) }

    fun accept() {
        val state = _uiState.value
        if (!state.isChecked || state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val result = acceptTermsUseCase()
            _uiState.update { it.copy(isSaving = false) }
            _results.send(if (result.isSuccess) TermsResult.Accepted else TermsResult.Failed)
        }
    }
}


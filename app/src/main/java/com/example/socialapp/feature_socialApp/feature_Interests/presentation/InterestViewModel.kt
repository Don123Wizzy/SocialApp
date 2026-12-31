package com.example.socialapp.feature_socialApp.feature_Interests.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.Error
import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.InterestException
import com.example.socialapp.feature_socialApp.feature_Interests.domain.use_case.SaveUserInterestsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InterestViewModel @Inject constructor(
    private val saveUserInterestsUseCase: SaveUserInterestsUseCase
) : ViewModel() {
    private val _events = Channel<InterestEvents>(Channel.BUFFERED)
    val event = _events.receiveAsFlow()

    private fun sendOneTimeFunction(interestEvent: InterestEvents) {
        viewModelScope.launch {
            _events.send(interestEvent)
        }
    }

    private val _uiState = MutableStateFlow(InterestState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(event: InterestEvents) {
        when (event) {
            is InterestEvents.InterestsChanged -> {
                _uiState.update { state ->
                    state.copy(
                        selectedInterest = event.interests
                    )
                }

            }

            is InterestEvents.Continue -> {
                if (_uiState.value.continueButtonState == ContinueButtonState.IsLoading) return
                // Clearing the error brings the normal screen back, with its spinner
                _uiState.update {
                    it.copy(continueButtonState = ContinueButtonState.IsLoading, error = Error.None)
                }

                viewModelScope.launch {
                    try {
                        saveUserInterestsUseCase(_uiState.value.selectedInterest)
                        _uiState.update { it.copy(continueButtonState = ContinueButtonState.Success) }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                error = (e as? InterestException)?.error ?: Error.Unknown,
                                continueButtonState = ContinueButtonState.Idle
                            )
                        }
                    }
                }
            }

            else -> {

            }

        }

    }


    // i had an issue
    //whenever i navigated bak to the Interest screen, The success state and its characteristic behavior
    // was recollected and reconsumed by the collector so i just kept on seeing the discoveryScreen
    // The function below solves that problem,
    fun onNavigationHandled() {
        _uiState.update { it.copy(continueButtonState = ContinueButtonState.Idle) }
    }
}
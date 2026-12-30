package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpException
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.use_case.SignUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

import kotlinx.coroutines.launch
import javax.inject.Inject

// CreateAcctViewModel.kt (replace the whole class)
@HiltViewModel
class CreateAcctViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(CreateAcctState())
    val state = _state.asStateFlow()

    private val _events = Channel<CreateAcctEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(events: CreateAcctEvents) {
        viewModelScope.launch { _events.send(events) }
    }

    fun onEvents(createAcctEvent: CreateAcctEvents) {
        when (createAcctEvent) {
            // Typing clears the old error, so it doesn't nag while the user fixes the field
            is CreateAcctEvents.FullName -> _state.update { it.copy(fullName = createAcctEvent.fullName, error = null) }
            is CreateAcctEvents.Email -> _state.update { it.copy(email = createAcctEvent.email, error = null) }
            is CreateAcctEvents.Password -> _state.update { it.copy(password = createAcctEvent.password, error = null) }
            is CreateAcctEvents.ConfirmPassword -> _state.update { it.copy(confirmPassword = createAcctEvent.confirmPassword, error = null) }
            is CreateAcctEvents.SignUp -> signUp(createAcctEvent)
            is CreateAcctEvents.OneTimeEvents.BackToLogin ->
                sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.BackToLogin)
            else -> {}
        }
    }

    private fun signUp(event: CreateAcctEvents.SignUp) {
        // Guard: a second tap while the first is still running would try to create the account twice
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            signUpUseCase(event.fullName, event.email, event.password, event.confirmPassword).fold(
                onSuccess = {
                    // isLoading stays true on purpose: the screen is about to be replaced,
                    // and the button must not be tappable meanwhile
                    sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.NavigateToVerifyEmail)
                },
                onFailure = { error ->
                    val failure = (error as? SignUpException)?.failure ?: SignUpFailure.Unknown
                    _state.update { it.copy(isLoading = false) }

                    // Where does the problem belong?
                    //  - about one field   -> under that field (state: stays until the user edits)
                    //  - anything else     -> a message that appears once (event)
                    when (failure) {
                        SignUpFailure.InvalidName, SignUpFailure.InvalidEmail,
                        SignUpFailure.EmailAlreadyInUse, SignUpFailure.WeakPassword,
                        SignUpFailure.PasswordMismatch -> _state.update { it.copy(error = failure) }
                        else -> sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.ShowFailure(failure))
                    }
                }
            )
        }
    }
}
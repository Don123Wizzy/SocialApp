package com.example.socialapp.feature_socialApp.feature_login.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.CheckAuthStateUseCase
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.EnsureUserProfileUseCase
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.Login
import com.example.socialapp.feature_socialApp.feature_login.domain.use_cases.SignInWithGoogle
import com.example.socialapp.feature_socialApp.feature_settings.domain.use_case.IsDeletionPendingUseCase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// LoginViewModel.kt (replace the whole class)
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val login: Login,
    private val signInWithGoogle: SignInWithGoogle,
    private val checkAuthStateUseCase: CheckAuthStateUseCase,
    private val ensureUserProfile: EnsureUserProfileUseCase,
    private val isDeletionPendingUseCase: IsDeletionPendingUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state = _state.asStateFlow()

    private val _event = Channel<LoginEvents>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    init {
        // The very first thing: where does this person belong? (The splash waits for this.)
        _state.update { it.copy(authState = checkAuthStateUseCase()) }
    }

    private fun sendOneTimeEvents(event: LoginEvents) {
        viewModelScope.launch { _event.send(event) }
    }

    fun onEvents(loginEvents: LoginEvents) {
        when (loginEvents) {
            is LoginEvents.UserEmail -> _state.update { it.copy(email = loginEvents.email) }
            is LoginEvents.UserPassword -> _state.update { it.copy(password = loginEvents.password) }
            is LoginEvents.LoginClicked -> signInWithEmail(loginEvents.email, loginEvents.password)
            is LoginEvents.SignInWithGoogleClicked -> signInWithGoogleToken(loginEvents.googleToken)
            is LoginEvents.OneTimeEvents.CreateAcct ->
                sendOneTimeEvents(LoginEvents.OneTimeEvents.CreateAcct)
            else -> {}
        }
    }

    private fun signInWithEmail(email: String, password: String) {
        // Guard: a second tap while the first is running would send two logins
        if (_state.value.isLoading || _state.value.isGoogleLoading) return
        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            login(email, password).fold(
                onSuccess = { result ->
                    if (!result.isEmailVerified) {
                        // Logged in, but the email was never confirmed: finish that first
                        _state.update { it.copy(isLoading = false) }
                        sendOneTimeEvents(LoginEvents.OneTimeEvents.NavigateToVerifyEmail)
                    } else {
                        // Verified. Make sure a profile exists (it may not, if the app was closed
                        // right after verifying), then decide where to go.
                        ensureUserProfile().fold(
                            onSuccess = { created ->
                                _state.update { it.copy(isLoading = false, userName = result.userName) }
                                sendOneTimeEvents(LoginEvents.OneTimeEvents.ShowToast("Welcome ${result.userName}"))
                                sendOneTimeEvents(
                                    if (created) LoginEvents.OneTimeEvents.NavigateToCompleteProfile
                                    else LoginEvents.OneTimeEvents.NavigateToMain
                                )
                            },
                            onFailure = { error ->
                                _state.update { it.copy(isLoading = false) }
                                val failure = if ((error as? VerificationException)?.failure == VerificationFailure.NetworkIssue)
                                    LoginFailure.NetworkIssue else LoginFailure.Unknown
                                sendOneTimeEvents(LoginEvents.OneTimeEvents.ShowLoginFailure(failure))
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(isLoading = false) }
                    val failure = (error as? LoginException)?.failure ?: LoginFailure.Unknown
                    sendOneTimeEvents(LoginEvents.OneTimeEvents.ShowLoginFailure(failure))
                }
            )
        }
    }

    private fun signInWithGoogleToken(token: String?) {
        if (_state.value.isLoading || _state.value.isGoogleLoading) return
        _state.update { it.copy(isGoogleLoading = true) }

        viewModelScope.launch {
            val result = signInWithGoogle(token)
            _state.update { it.copy(isGoogleLoading = false) }
            result.fold(
                onSuccess = { google ->
                    // New profile: set it up (the Google photo comes along). Returning user: straight in.
                    sendOneTimeEvents(
                        if (google.isNewProfile)
                            LoginEvents.OneTimeEvents.NavigateToCompleteProfileScreenUsingGoogleSIgnIn(google.googleProfileUrl)
                        else LoginEvents.OneTimeEvents.NavigateToMain
                    )
                },
                onFailure = { error ->
                    val message = when (error) {
                        is FirebaseAuthInvalidCredentialsException -> "Your Google sign-in credentials are invalid."
                        is FirebaseAuthException -> "We couldn't find your account."
                        else -> "Something went wrong. Please try again."
                    }
                    sendOneTimeEvents(LoginEvents.OneTimeEvents.ShowError(message))
                }
            )
        }
    }

    // True if the signed-in user started deleting their account and it never finished
    fun isDeletionPending(): Boolean = isDeletionPendingUseCase()
}
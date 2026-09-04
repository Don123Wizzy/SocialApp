package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.use_case.SignUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateAcctViewModel @Inject constructor(
    val signUpUseCase: SignUpUseCase

) : ViewModel() {


    private val _state = MutableStateFlow(CreateAcctState())
    val state = _state.asStateFlow()

//    private val _event = MutableLiveData<GeneralEventClass<OneTimeEvents>>()
//    val event : LiveData<GeneralEventClass<OneTimeEvents>> = _event

    private val _events = Channel<CreateAcctEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents (events : CreateAcctEvents){
        viewModelScope.launch {
            _events.send(events)
        }
    }

// The viewModel

//Once createAcctEvent is confirmed to be of type FullName,
// you can directly access its properties (like fullName)
// because Kotlin knows that createAcctEvent is of type CreateAcctEvents and also of type FullName(don't be confused that is how sealed lasses works in that scope.
    fun onEvents(createAcctEvent : CreateAcctEvents){
        when (createAcctEvent){
            is CreateAcctEvents.FullName ->{
                _state.value = _state.value.copy(
                    fullName = createAcctEvent.fullName
                )

            }
            is CreateAcctEvents.Email ->{
                _state.value = _state.value.copy(
                    email = createAcctEvent.email
                )

            }
            is CreateAcctEvents.Password ->{
                _state.value = _state.value.copy(
                    password = createAcctEvent.password
                )

            }
            is CreateAcctEvents.ConfirmPassword -> {
                _state.value = _state.value.copy(
                    confirmPassword = createAcctEvent.confirmPassword
                )

            }
            is CreateAcctEvents.SignUp -> {
                viewModelScope.launch {
                    val loginResult = signUpUseCase(createAcctEvent.fullName, createAcctEvent.email, createAcctEvent.password,createAcctEvent.confirmPassword )
                    loginResult.fold(
                        onSuccess = { createAcctModel->
                            sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.ShowToast("Welcome ${createAcctModel.fullName}"))
                            sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.NavigateToCompleteProfileScreen)

                        },
                        onFailure = {error->
                            sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.ShowError("${error.message}"))
                        }

                    )

                }

            }
            is CreateAcctEvents.OneTimeEvents.BackToLogin -> {
                sendOneTimeEvents(CreateAcctEvents.OneTimeEvents.BackToLogin)
            }
            else -> {}

        }

    }

}
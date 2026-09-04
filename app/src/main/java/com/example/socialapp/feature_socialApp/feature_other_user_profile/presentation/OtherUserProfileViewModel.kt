package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetOtherUserMetaDataUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.OtherUserProfileEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherUserProfileResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherUserProfileState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class OtherUserProfileViewModel @Inject constructor(
    private val getOtherUserMetaDataUseCase : GetOtherUserMetaDataUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(OtherUserProfileState())
    val uiState = _uiState.asStateFlow()


    fun getOtherUserMetaData (otherUserId : String){
       viewModelScope.launch {
           try {
               _uiState.update { state ->
                   state.copy(
                       otherUserProfileResultState = OtherUserProfileResultState.Initial
                   )
               }

               val result = getOtherUserMetaDataUseCase(otherUserId)
               _uiState.update { state ->
                   state.copy(
                       otherUserProfileResultState = OtherUserProfileResultState.Success(result)
                   )

               }

           }catch (e : Exception){
               _uiState.update { state ->
                   state.copy(
                       otherUserProfileResultState = OtherUserProfileResultState.Error
                   )

               }


           }
       }

    }
}
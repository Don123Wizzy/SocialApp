package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetOtherUserCommentUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherCommentResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.ViewPagerCommentState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ViewPagerCommentViewModel @Inject constructor(
    private val getOtherUserCommentUseCase: GetOtherUserCommentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ViewPagerCommentState())
    val uiState = _uiState.asStateFlow()


    fun getComment(otherUserId: String) {

        viewModelScope.launch {
            try {
                _uiState.update { state ->
                    state.copy(
                        otherCommentResultState = OtherCommentResultState.IsLoading
                    )
                }
                val result = getOtherUserCommentUseCase(otherUserId)

                _uiState.update { state ->
                    state.copy(
                        otherCommentResultState = OtherCommentResultState.Success(result)
                    )
                }

            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        otherCommentResultState = OtherCommentResultState.Error("Unable to load comments, try again later")
                    )

                }


            }

        }
    }


}
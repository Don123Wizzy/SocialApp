package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetOtherUserPostsUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.ViewPagerPostEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherPostsResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.ViewPagerPostState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ViewPagerPostViewModel @Inject constructor(
    val getOtherUserPostsUseCase: GetOtherUserPostsUseCase
) : ViewModel() {

    private val _events = Channel<ViewPagerPostEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()


    private fun sendOneTimeEvents(events : ViewPagerPostEvents){
        viewModelScope.launch {
            _events.send(events)
        }
    }

    private val _uiState = MutableStateFlow(ViewPagerPostState())
    val uiState = _uiState.asStateFlow()

    fun onEvents(events : ViewPagerPostEvents){
        when (events){
            is ViewPagerPostEvents.ProfileButton -> {}
            is ViewPagerPostEvents.OpenCommentBottomSheet -> {}
            is ViewPagerPostEvents.LikeButton -> {}
            is ViewPagerPostEvents.ThreeVerticalButton -> {}
            is ViewPagerPostEvents.ShareButton -> {}
            is ViewPagerPostEvents.DeleteButton -> {}
            is ViewPagerPostEvents.UnFollowButton -> {}
            is ViewPagerPostEvents.FollowButton -> {}
            is ViewPagerPostEvents.EditButton -> {}
            is ViewPagerPostEvents.ReadMoreReadLess -> {}

        }

    }

    fun getPosts(otherUserId : String){
        viewModelScope.launch {
            try {
                _uiState.update { state ->
                    state.copy(
                        otherPostsResultState = OtherPostsResultState.IsLoading
                    )

                }

                val result = getOtherUserPostsUseCase(otherUserId)
                _uiState.update {  state ->
                    state.copy(
                        otherPostsResultState = OtherPostsResultState.Success(result)
                    )
                }

            }catch (e : Exception){
                _uiState.update { state ->
                    state.copy(
                        otherPostsResultState = OtherPostsResultState.Error("Unable to load post, try again later")
                    )

                }


            }



        }
    }
}
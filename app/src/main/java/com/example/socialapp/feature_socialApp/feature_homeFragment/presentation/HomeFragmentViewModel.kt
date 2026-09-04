package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.DeletePostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.EditPostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.FollowPostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetFollowingUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetPostsUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.LikePostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.UnFollowUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.collect

@HiltViewModel
class HomeFragmentViewModel @Inject constructor(
    private val likePostUseCase: LikePostUseCase,
    private val deletePostUseCase: DeletePostUseCase,
    private val editPostUseCase: EditPostUseCase,
    private val getPostsUseCase: GetPostsUseCase,
    private val followPostUseCase: FollowPostUseCase,
    private val unFollowUserUseCase: UnFollowUserUseCase,
    private val getFollowingUserIdsUseCase: GetFollowingUserIdsUseCase
) : ViewModel() {


    private val _event = Channel<HomeFragmentEvents>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    fun sendOneTimeEvents(event: HomeFragmentEvents) {
        viewModelScope.launch {
            _event.send(event)
        }
    }

    private val _uiState = MutableStateFlow(HomeFragmentState())
    val uiState = _uiState.asStateFlow()

    init {
        getPosts()
    }

    fun onEvents(homeFragmentEvents: HomeFragmentEvents) {
        when (homeFragmentEvents) {
            is HomeFragmentEvents.FloatingActionButton -> {
                sendOneTimeEvents(homeFragmentEvents)
            }

            is HomeFragmentEvents.LikeButton -> {
                viewModelScope.launch {
                    likePostUseCase(homeFragmentEvents.post)
                }
            }

            is HomeFragmentEvents.OpenCommentBottomSheet -> {
                sendOneTimeEvents(homeFragmentEvents)
            }

            is HomeFragmentEvents.ProfileButton -> {

            }

            is HomeFragmentEvents.FollowButton -> {
                viewModelScope.launch {

                    val targetUserId = homeFragmentEvents.targetUserId

                    _uiState.update { state ->
                        state.copy(
                            followButtonState = FollowButtonState.IsLoading(targetUserId)
                        )
                    }

                    try {
                        followPostUseCase(targetUserId)
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Following(targetUserId)
                            )
                        }

                    } catch (e: Exception) {

                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Error(targetUserId)
                            )
                        }
                    }


                }
            }

            is HomeFragmentEvents.UnFollowButton -> {
                viewModelScope.launch {
                    val targetUserId = homeFragmentEvents.targetUserId

                    _uiState.update { state ->
                        state.copy(
                            followButtonState = FollowButtonState.IsLoading(targetUserId)
                        )
                    }
                    try {
                        unFollowUserUseCase(targetUserId)

                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Initial
                            )
                        }
                    } catch (e: Exception) {
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Error(targetUserId)
                            )
                        }
                    }
                }
            }

            is HomeFragmentEvents.ShareButton -> {

            }

            is HomeFragmentEvents.ReadMoreReadLess -> {

            }

            is HomeFragmentEvents.DeleteButton -> {
                viewModelScope.launch {
                    deletePostUseCase(homeFragmentEvents.post)
                }
            }

            is HomeFragmentEvents.EditButton -> {
                viewModelScope.launch {
                    editPostUseCase(homeFragmentEvents.post)
                }

            }

            is HomeFragmentEvents.ThreeVerticalButton -> {
                sendOneTimeEvents(homeFragmentEvents)
            }

            else -> {}
        }

    }

    private fun getPosts() {
        viewModelScope.launch {
            // we used the collect here because when the function (getPostsUseCase()) is called,
            // it returns a flow type hence, it can call any function (e.g collect) in the Flow interface
            // Since it returns a Flow, we can collect it to receive
            // every new list of posts emitted by FireStore.

            combine(
                getPostsUseCase(),
                getFollowingUserIdsUseCase()
            ) { posts, followingIds ->
                //Because combine takes the latest emitted values from those Flows and gives those values to your lambda.

                posts.map { post ->
                    post.copy(
                        isFollowing = followingIds.contains(post.userId)
                    )
                }

            }.collect { postsWithFollowState ->
                _uiState.update { state ->
                    state.copy(
                        posts = postsWithFollowState
                    )
                }
            }

        }
    }

}
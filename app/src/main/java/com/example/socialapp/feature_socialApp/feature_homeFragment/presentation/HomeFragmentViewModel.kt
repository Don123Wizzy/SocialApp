package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val LIMIT_SIZE = 10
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


    // Here getFollowingUserIdsUseCase() is a Flow
    //i am then converting the Flow to a immutable, read only state flow
    //The main reason is just to get the latest value of the followingUserIds
    private val followingUserIds: StateFlow<Set<String>?> =
        getFollowingUserIdsUseCase()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null
            )

    init {
        getInitialPaginatedPosts()
    }

    fun onEvents(homeFragmentEvents: HomeFragmentEvents) {
        when (homeFragmentEvents) {
            is HomeFragmentEvents.FloatingActionButton -> {
                sendOneTimeEvents(homeFragmentEvents)
            }

            is HomeFragmentEvents.LikeButton -> {
                viewModelScope.launch {

                    _uiState.update { state ->
                        state.copy(
                            likeButtonState =
                                LikeButtonState.IsLoading(
                                    homeFragmentEvents.post.documentId
                                )
                        )
                    }

                    val result = likePostUseCase(homeFragmentEvents.post)

                    result.fold(

                        onSuccess = {
                            _uiState.update { state ->
                                state.copy(
                                    posts = state.posts.map { post ->
                                        if (post.documentId ==
                                            homeFragmentEvents.post.documentId
                                        ) {
                                            post.copy(
                                                liked = !post.liked,
                                                likeCount = if (post.liked) {
                                                    post.likeCount - 1
                                                } else {
                                                    post.likeCount + 1
                                                }
                                            )
                                        } else {
                                            post
                                        }
                                    },
                                    likeButtonState = LikeButtonState.Idle
                                )
                            }
                        },

                        onFailure = {
                            _uiState.update { state ->
                                state.copy(
                                    likeButtonState = LikeButtonState.Idle
                                )
                            }

                            sendOneTimeEvents(
                                HomeFragmentEvents.OneTimeEvents.LikeError(
                                    "Couldn't update like. Please try again."
                                )
                            )
                        }
                    )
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
                        //What is happening here is that
                        //due to pagination, I was not using Flow and hence ombine() function again
                        // So nobody is auto doing the dirty work again
                        //Manually updated the isFollowing state for already loaded post.

                        _uiState.update { state ->
                            state.copy(
                                posts = state.posts.map { post ->
                                    if (post.userId == targetUserId) {
                                        post.copy(isFollowing = true)
                                    } else {
                                        post
                                    }

                                }
                            )

                        }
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
                            posts = state.posts.map { post ->
                                if (post.userId == targetUserId) {
                                    post.copy(isFollowing = false)
                                } else {
                                    post
                                }

                            }
                        )

                    }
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

    private fun getInitialPaginatedPosts() {

        _uiState.update { state ->
            state.copy(
                isInitialLoading = true
            )
        }
        viewModelScope.launch {
            val latestFollowingUserIds = followingUserIds.filterNotNull().first()

            val initialPosts = getPostsUseCase()
            val initialPostsWithFollowState = initialPosts.map { post ->
                post.copy(
                    isFollowing = latestFollowingUserIds.contains(post.userId)
                )
            }
            _uiState.update { state ->
                state.copy(
                    posts = initialPostsWithFollowState,
                    isInitialLoading = false,
                    hasMorePosts = initialPosts.size == LIMIT_SIZE
                )

            }
        }

    }

    fun getNextPaginatedPosts() {

        if (_uiState.value.isLoadingMore) return

        viewModelScope.launch {

            //progressBarPagination is made true here
            _uiState.update { state ->
                state.copy(
                    isLoadingMore = true
                )
            }

            val currentFollowingUserIds = followingUserIds.value ?: emptySet()

            // get the nextPaginatedPost (remember limit is 10)
            val receivedPosts = getPostsUseCase()

            // transform the gotten paginatedPost to have a followState
            val receivedPostsWithFollowState = receivedPosts.map { post ->
                post.copy(
                    isFollowing = currentFollowingUserIds.contains(post.userId)
                )
            }

            val currentPosts = _uiState.value.posts
            val combinedPosts = currentPosts + receivedPostsWithFollowState


            // update the post state
            // in this case hasMorePost is used as a checkpoint
            _uiState.update { state ->
                state.copy(
                    posts = combinedPosts,
                    isLoadingMore = false,
                    hasMorePosts = receivedPosts.size == LIMIT_SIZE
                )
            }

        }
    }
}
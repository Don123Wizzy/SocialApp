package com.example.socialapp.feature_socialApp.feature_discover_users.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryError
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryUserException
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case.FollowUserUseCase
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case.GetDiscoverUserUseCase
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case.UnFollowUserUseCase
import com.example.socialapp.feature_socialApp.feature_discover_users.presentation.state.DiscoveryScreenState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class DiscoveryScreenViewModel @Inject constructor(
    private val getDiscoverUserUseCase: GetDiscoverUserUseCase,
    private val followUserUseCase: FollowUserUseCase,
    private val unFollowUserUseCase: UnFollowUserUseCase
) : ViewModel() {

    // 1. ALL properties first
    private val _events = Channel<DiscoveryScreenEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _uiState = MutableStateFlow(DiscoveryScreenState())
    val uiState = _uiState.asStateFlow()

//    // 2. init after the properties
//    init {
//        getDiscoverUsers()
//    }

    // 3. functions
    private fun sendOneTimeEvents(events: DiscoveryScreenEvent) {
        viewModelScope.launch { _events.send(events) }
    }

    private val followInProgress = mutableSetOf<String>()
    private val alreadyFollowed = mutableSetOf<String>()

    private val unFollowingInProgress = mutableSetOf<String>()


    fun onEvents(event: DiscoveryScreenEvent) {
        when (event) {
            DiscoveryScreenEvent.ContinueToHome -> {
                sendOneTimeEvents(DiscoveryScreenEvent.ContinueToHome)
            }
            is DiscoveryScreenEvent.FollowUser -> {

                val targetUserId = event.targetUserId

                // Find this user's row in the current list (stop if not found)
                val currentUser = _uiState.value.discoverUser
                    .firstOrNull { it.userId == targetUserId } ?: return

                // CHECK + MARK in one step:
                // stop if already following, or a follow for this user is already running
                if (currentUser.isFollowing || !followInProgress.add(targetUserId)) return


                _uiState.update { state ->
                    state.copy(
                        discoverUser = state.discoverUser.map { user ->
                            if (user.userId == targetUserId) {
                                user.copy(isFollowingLoading = true)  // changed copy
                            } else {
                                user                                   // everyone else unchanged
                            }
                        }
                    )
                }

                viewModelScope.launch {
                    try {
                        followUserUseCase(targetUserId)
                        alreadyFollowed.add(targetUserId)
                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(
                                            isFollowing = true,
                                            isFollowingLoading = false
                                        )  // changed copy
                                    } else {
                                        user                                   // everyone else unchanged
                                    }
                                }
                            )
                        }

                    } catch (e: TimeoutCancellationException) {
                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(isFollowingLoading = false)   // stop loading, stay "Following"
                                    } else {
                                        user
                                    }
                                }
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: DiscoveryUserException) {

                        when (e.discoveryError) {
                            is DiscoveryError.NetworkIssue -> {
                                _uiState.update { state ->
                                    state.copy(
                                        discoverUser = state.discoverUser.map { user ->
                                            if (user.userId == targetUserId) {
                                                user.copy(isFollowingLoading = false)
                                            } else {
                                                user
                                            }
                                        }
                                    )
                                }
                            }

                            else -> {
                                _uiState.update { state ->
                                    state.copy(
                                        discoverUser = state.discoverUser.map { user ->
                                            if (user.userId == targetUserId) {
                                                user.copy(isFollowingLoading = false)
                                            } else {
                                                user
                                            }
                                        }
                                    )
                                }
                            }
                        }

                    } catch (e: Exception) {

                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(isFollowingLoading = false)
                                    } else {
                                        user
                                    }
                                }
                            )
                        }
                    } finally {
                        followInProgress.remove(targetUserId)
                    }

                }

            }

            is DiscoveryScreenEvent.UnFollowUser -> {

                val targetUserId = event.targetUserId

                val currentUser = _uiState.value.discoverUser
                    .firstOrNull { it.userId == targetUserId } ?: run {
                    return
                }



                // Stop if NOT following (nothing to unfollow), or an unfollow is already running
                if (!currentUser.isFollowing || !unFollowingInProgress.add(targetUserId)) {
                    return
                }

                _uiState.update { state ->
                    state.copy(
                        discoverUser = state.discoverUser.map { user ->
                            if (user.userId == targetUserId) {
                                user.copy(isFollowingLoading = true)  // changed copy
                            } else {
                                user                                   // everyone else unchanged
                            }
                        }
                    )
                }


                viewModelScope.launch {
                    try {
                        unFollowUserUseCase(targetUserId)
                        alreadyFollowed.add(targetUserId)
                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(
                                            isFollowing = false,
                                            isFollowingLoading = false
                                        )  // changed copy
                                    } else {
                                        user                                   // everyone else unchanged
                                    }
                                }
                            )
                        }

                    } catch (e: TimeoutCancellationException) {
                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(isFollowingLoading = false)   // stop loading, stay "Following"
                                    } else {
                                        user
                                    }
                                }
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: DiscoveryUserException) {
                        when (e.discoveryError) {
                            is DiscoveryError.NetworkIssue -> {
                                _uiState.update { state ->
                                    state.copy(
                                        discoverUser = state.discoverUser.map { user ->
                                            if (user.userId == targetUserId) {
                                                user.copy(isFollowingLoading = false)
                                            } else {
                                                user
                                            }
                                        }
                                    )
                                }

                            }

                            else -> {
                                _uiState.update { state ->
                                    state.copy(
                                        discoverUser = state.discoverUser.map { user ->
                                            if (user.userId == targetUserId) {
                                                user.copy(isFollowingLoading = false)
                                            } else {
                                                user
                                            }
                                        }
                                    )
                                }

                            }
                        }

                    } catch (e: Exception) {
                        _uiState.update { state ->
                            state.copy(
                                discoverUser = state.discoverUser.map { user ->
                                    if (user.userId == targetUserId) {
                                        user.copy(isFollowingLoading = false)
                                    } else {
                                        user
                                    }
                                }
                            )
                        }
                    } finally {
                        unFollowingInProgress.remove(targetUserId)
                    }
                }

            }

            is DiscoveryScreenEvent.OpenUserProfile -> {
                sendOneTimeEvents(DiscoveryScreenEvent.OpenUserProfile(event.targetUserId))
            }


        }
    }

    fun getDiscoverUsers() {
        _uiState.update { state ->
            state.copy(
                isLoading = true
            )
        }

        viewModelScope.launch {

            try {
                val getDiscoverUser = getDiscoverUserUseCase()

                if (getDiscoverUser.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            discoverUser = emptyList(),

                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            discoverUser = getDiscoverUser

                        )
                    }
                }

            } catch (e: DiscoveryUserException) {
                when (e.discoveryError) {
                    is DiscoveryError.None -> {}
                    is DiscoveryError.NetworkIssue -> {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                discoveryError = DiscoveryError.NetworkIssue
                            )
                        }
                    }

                    is DiscoveryError.SomethingWentWrong -> {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                discoveryError = DiscoveryError.SomethingWentWrong
                            )

                        }
                    }

                    else -> {}
                }

            }

        }


    }

}
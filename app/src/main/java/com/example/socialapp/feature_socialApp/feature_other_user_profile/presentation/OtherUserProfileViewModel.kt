package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.BlockUserUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.UnblockUserUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetCurrentUserIdUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.error.OtherUserProfileError
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.error.OtherUserProfileException
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.FollowUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetCurrentUserFollowingIds
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetOtherUserMetaDataUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.UnFollowUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.OtherUserProfileEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.FollowButtonState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.MessageState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherUserProfileResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherUserProfileState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException


@HiltViewModel
class OtherUserProfileViewModel @Inject constructor(
    private val getOtherUserMetaDataUseCase: GetOtherUserMetaDataUseCase,
    private val getCurrentUserFollowingIds: GetCurrentUserFollowingIds,
    private val followUseCase: FollowUseCase,
    private val unFollowUseCase: UnFollowUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeBlockedUserIdsUseCase: ObserveBlockedUserIdsUseCase,
    private val blockUserUseCase: BlockUserUseCase,
    private val unblockUserUseCase: UnblockUserUseCase
) : ViewModel() {

    // True when you opened your own profile from one of your posts
    fun isMyProfile(userId: String): Boolean = userId == getCurrentUserIdUseCase()

    private val _events = Channel<OtherUserProfileEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(event: OtherUserProfileEvents) {
        viewModelScope.launch {
            _events.send(event)
        }
    }

    private val _uiState = MutableStateFlow(OtherUserProfileState())
    val uiState = _uiState.asStateFlow()

    private val followInProgress = mutableSetOf<String>()
    private val alreadyFollowed = mutableSetOf<String>()



    fun onEvents(event: OtherUserProfileEvents) {
        when (event) {
            is OtherUserProfileEvents.ToggleFollow -> {
                val otherUserId = event.otherUserId

                // Prevent another operation while one is running.
                if (otherUserId in followInProgress) return

                if (otherUserId in alreadyFollowed) {
                    onEvents(OtherUserProfileEvents.UnFollow(otherUserId))

                } else {
                    onEvents(OtherUserProfileEvents.Follow(otherUserId))
                }
            }

            is OtherUserProfileEvents.Follow -> {
                val otherUserId = event.otherUserId

                if (otherUserId in alreadyFollowed || !followInProgress.add(otherUserId)) {
                    return
                }
                _uiState.update { state ->
                    state.copy(
                        followButtonState = FollowButtonState.IsLoading
                    )
                }
                viewModelScope.launch {
                    try {
                        followUseCase(otherUserId)
                        alreadyFollowed.add(otherUserId)
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Success,
                                isFollowing = true
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: OtherUserProfileException) {
                        when (e.otherUserProfileError) {
                            is OtherUserProfileError.NetworkIssue -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }

                            }

                            is OtherUserProfileError.SomethingWentWrong -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }

                            }

                            is OtherUserProfileError.Unknown -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }
                            }

                        }

                    } catch (e: Exception) {
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Error
                            )
                        }
                    } finally {
                        followInProgress.remove(otherUserId)
                    }
                }

            }

            is OtherUserProfileEvents.UnFollow -> {
                val otherUserId = event.otherUserId
                if (otherUserId !in alreadyFollowed || !followInProgress.add(otherUserId)) {
                    return
                }

                _uiState.update { state ->
                    state.copy(
                        followButtonState = FollowButtonState.IsLoading
                    )
                }
                viewModelScope.launch {
                    try {
                        unFollowUseCase(otherUserId)
                        alreadyFollowed.remove(otherUserId)
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Success,
                                isFollowing = false
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: OtherUserProfileException) {
                        when (e.otherUserProfileError) {
                            is OtherUserProfileError.NetworkIssue -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }

                            }

                            is OtherUserProfileError.SomethingWentWrong -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }

                            }

                            is OtherUserProfileError.Unknown -> {
                                _uiState.update { state ->
                                    state.copy(
                                        followButtonState = FollowButtonState.Error
                                    )
                                }
                            }

                        }

                    } catch (e: Exception) {
                        _uiState.update { state ->
                            state.copy(
                                followButtonState = FollowButtonState.Error
                            )
                        }
                    } finally {
                        followInProgress.remove(otherUserId)
                    }
                }
            }
            is OtherUserProfileEvents.Block -> changeBlock(event.otherUserId, block = true)
            is OtherUserProfileEvents.Unblock -> changeBlock(event.otherUserId, block = false)
            OtherUserProfileEvents.BlockFailed -> Unit      // only sent to the screen
        }
    }

    private fun changeBlock(userId: String, block: Boolean) {
        if (_uiState.value.isBlockLoading) return
        _uiState.update { it.copy(isBlockLoading = true) }

        viewModelScope.launch {
            val result = if (block) blockUserUseCase(userId) else unblockUserUseCase(userId)
            _uiState.update { it.copy(isBlockLoading = false) }
            if (result.isFailure) sendOneTimeEvents(OtherUserProfileEvents.BlockFailed)
            // On success, observeBlockState() below updates the screen
        }
    }

    fun observeBlockState(userId: String) {
        viewModelScope.launch {
            observeBlockedUserIdsUseCase().collect { blockedIds ->
                _uiState.update { it.copy(isBlocked = userId in blockedIds) }
            }
        }
    }


    fun getOtherUserMetaData(otherUserId: String) {
        viewModelScope.launch {
            try {
                _uiState.update { state ->
                    state.copy(
                        otherUserProfileResultState = OtherUserProfileResultState.Initial
                    )
                }
                 getOtherUserMetaDataUseCase(otherUserId).collect { user ->
                    _uiState.update { state ->
                        state.copy(
                            otherUserProfileResultState = OtherUserProfileResultState.Success(user)
                        )

                    }
                }

            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        otherUserProfileResultState = OtherUserProfileResultState.Error
                    )

                }


            }
        }

    }

    fun determineMessageButtonState(otherUserId: String) {
        viewModelScope.launch {
            val followingUserIds: Flow<Set<String>> = getCurrentUserFollowingIds()
            followingUserIds.collect { it ->
                if (it.contains(otherUserId)) {
                    alreadyFollowed.add(otherUserId)
                    _uiState.update { state ->
                        state.copy(
                            messageState = MessageState.Enable,
                            isFollowing = true
                        )
                    }
                }else {
                    alreadyFollowed.remove(otherUserId)
                    _uiState.update { state ->
                        state.copy(
                            messageState = MessageState.Initial,
                            isFollowing = false
                        )

                    }
                }
            }

        }

    }
}
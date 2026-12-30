package com.example.socialapp.feature_socialApp.feature_friend_list.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case.FollowUserUseCase
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case.UnFollowUserUseCase
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListException
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListFailure
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendUser
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.use_case.GetFriendPageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException


@HiltViewModel
class FriendListScreenViewModel @Inject constructor(
    private val getFriendPageUseCase: GetFriendPageUseCase,
    private val followUserUseCase: FollowUserUseCase,
    private val unFollowUserUseCase: UnFollowUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendListScreenState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<FriendListUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // Users with a follow/unfollow running, so a double tap can't send it twice
    private val followInProgress = mutableSetOf<String>()

    init {
        loadFirstPage(FriendListType.FOLLOWING)   // the tab that opens first
    }

    fun onEvents(event: FriendListScreenEvent) {
        when (event) {
            is FriendListScreenEvent.TabSelected -> onTabSelected(event.type)
            FriendListScreenEvent.SeeMore -> loadMore()
            FriendListScreenEvent.Retry -> loadFirstPage(_uiState.value.selectedTab)
            is FriendListScreenEvent.FollowClicked -> onFollowToggle(event.user, follow = true)
            is FriendListScreenEvent.UnfollowClicked -> onFollowToggle(event.user, follow = false)
            is FriendListScreenEvent.UserClicked -> sendEvent(FriendListUiEvent.OpenProfile(event.userId))
        }
    }

    // Switch tabs, and load the new tab only if it has never been loaded
    private fun onTabSelected(type: FriendListType) {
        _uiState.update { it.copy(selectedTab = type) }
        val tab = _uiState.value.tabs.getValue(type)
        if (!tab.loaded && !tab.isLoading) loadFirstPage(type)
    }

    private fun loadFirstPage(type: FriendListType) = loadPage(type, isFirst = true)

    private fun loadMore() {
        val type = _uiState.value.selectedTab
        if (_uiState.value.tabs.getValue(type).hasMore) loadPage(type, isFirst = false)
    }

    private fun loadPage(type: FriendListType, isFirst: Boolean) {
        val tab = _uiState.value.tabs.getValue(type)
        if (tab.isLoading || tab.isLoadingMore) return   // already loading


        //updateTab is a helper so the ViewModel can update one tab without rewriting the whole tabs map each time
        updateTab(type) {
            if (isFirst) it.copy(isLoading = true, error = FriendListError.None)
            else it.copy(isLoadingMore = true)
        }

        viewModelScope.launch {
            try {
                var cursor = if (isFirst) null else tab.cursor
                var collected = emptyList<FriendUser>()
                var hasMore: Boolean
                var attempts = 0

                // Discover hides people you already follow, so a page can come back empty
                // while more exist. Keep fetching (a few times at most) instead of
                // showing an empty list with a "See more" button.
                do {
                    val page = getFriendPageUseCase(type, cursor)
                    collected = collected + page.users
                    cursor = page.nextCursor
                    hasMore = page.hasMore
                    attempts++
                } while (collected.isEmpty() && hasMore && attempts < MAX_EMPTY_PAGES)

                updateTab(type) {
                    it.copy(
                        users = if (isFirst) collected else it.users + collected,
                        cursor = cursor,
                        hasMore = hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        loaded = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateTab(type) {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        // A failed first page shows the error screen;
                        // a failed "See more" keeps the list and shows a message
                        error = if (isFirst) e.toScreenError() else it.error
                    )
                }
                if (!isFirst) sendEvent(FriendListUiEvent.ShowLoadMoreError)
            }
        }
    }

    private fun onFollowToggle(user: FriendUser, follow: Boolean) {
        if (user.isFollowing == follow) return                 // already in that state
        if (!followInProgress.add(user.userId)) return         // already running
        _uiState.update { it.copy(followLoadingIds = it.followLoadingIds + user.userId) }

        viewModelScope.launch {
            try {
                if (follow) followUserUseCase(user.userId) else unFollowUserUseCase(user.userId)

                // Update this person in every tab, so the button agrees everywhere
                _uiState.update { state ->
                    state.copy(
                        tabs = state.tabs.mapValues { (type, tab) ->
                            tab.copy(users = tab.users.afterFollowChange(type, user.userId, follow))
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendEvent(FriendListUiEvent.ShowFollowError)
            } finally {
                followInProgress.remove(user.userId)
                _uiState.update { it.copy(followLoadingIds = it.followLoadingIds - user.userId) }
            }
        }
    }

    // After unfollowing, the person leaves the Following tab; elsewhere only the button changes
    private fun List<FriendUser>.afterFollowChange(
        type: FriendListType, userId: String, follow: Boolean
    ): List<FriendUser> =
        if (!follow && type == FriendListType.FOLLOWING) filter { it.userId != userId }
        else map { if (it.userId == userId) it.copy(isFollowing = follow) else it }

    // Change one tab's state without touching the others
    private fun updateTab(type: FriendListType, transform: (FriendTabState) -> FriendTabState) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs + (type to transform(state.tabs.getValue(type))))
        }
    }

    private fun Throwable.toScreenError(): FriendListError =
        when ((this as? FriendListException)?.failure) {
            FriendListFailure.NetworkIssue -> FriendListError.NetworkIssue
            else -> FriendListError.Unknown
        }

    private fun sendEvent(event: FriendListUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    private companion object {
        const val MAX_EMPTY_PAGES = 5
    }
}
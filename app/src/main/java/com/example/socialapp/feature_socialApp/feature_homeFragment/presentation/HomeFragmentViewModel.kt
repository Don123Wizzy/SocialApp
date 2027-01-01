package com.example.socialapp.feature_socialApp.feature_homeFragment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.data.repository.UserPresenceRepository
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.BlockUserUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostFailure
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.CurrentUserProfile
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostLiveUpdate
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.DeletePostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.EditPostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.FollowPostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetCurrentUserProfileUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetFollowingUserIdsUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetPostFromLinkCallUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.GetPostsUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.LikePostUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.ObservePostUpdatesUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.UnFollowUserUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.FollowButtonState
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.HomeFragmentState
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.LikeButtonState
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.state.LoadPostFromLinkCallState
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.ObserveUnreadCountUseCase
import com.google.firebase.Timestamp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

private const val LIMIT_SIZE = 10

// Only the newest pages are watched. Older ones stay as loaded until the next refresh.
private const val MAX_LIVE_PAGES = 5

@HiltViewModel
class HomeFragmentViewModel @Inject constructor(
    private val likePostUseCase: LikePostUseCase,
    private val deletePostUseCase: DeletePostUseCase,
    private val editPostUseCase: EditPostUseCase,
    private val getPostsUseCase: GetPostsUseCase,
    private val followPostUseCase: FollowPostUseCase,
    private val unFollowUserUseCase: UnFollowUserUseCase,
    private val getFollowingUserIdsUseCase: GetFollowingUserIdsUseCase,
    private val getPostFromLinkCallUseCase: GetPostFromLinkCallUseCase,
    private val observeUnreadCountUseCase: ObserveUnreadCountUseCase,
    private val getCurrentUserProfileUseCase: GetCurrentUserProfileUseCase,
    private val observePostUpdatesUseCase: ObservePostUpdatesUseCase,
    private val observeBlockedUserIdsUseCase: ObserveBlockedUserIdsUseCase,
    private val userPresenceRepository: UserPresenceRepository,  // tracks whether the signed-in user is online
    private val blockUserUseCase: BlockUserUseCase
) : ViewModel() {

    // Posts with an edit running right now (stops a double tap)
    private val editInProgress = mutableSetOf<String>()

    // ═════════════════════════════════════════════════════════════════════
    // 1. STATE AND ONE-TIME EVENTS
    // ═════════════════════════════════════════════════════════════════════

    private val _uiState = MutableStateFlow(HomeFragmentState())
    val uiState = _uiState.asStateFlow()

    private val _event = Channel<HomeFragmentEvents>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    fun sendOneTimeEvents(event: HomeFragmentEvents) {
        viewModelScope.launch { _event.send(event) }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 2. SMALL LIVE STREAMS (follow list, header, notification badge)
    // ═════════════════════════════════════════════════════════════════════

    // The ids of everyone the user follows, kept up to date.
    // Used to mark "Following" on posts as they load. null = not loaded yet.
    private val followingUserIds: StateFlow<Set<String>?> =
        getFollowingUserIdsUseCase()
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Everyone I blocked. Their posts never appear in my feed.
    private val blockedUserIds: StateFlow<Set<String>> =
        observeBlockedUserIdsUseCase()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    // The user's own name and photo for the header, updated live
    val currentUserProfile: StateFlow<CurrentUserProfile> =
        getCurrentUserProfileUseCase()
            .stateIn(viewModelScope, SharingStarted.Eagerly, CurrentUserProfile(null, null))

    // The number on the notification bell
    val unreadNotificationCount: StateFlow<Int> =
        observeUnreadCountUseCase()
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)


    // ═════════════════════════════════════════════════════════════════════
    // 3. BOOKKEEPING
    // ═════════════════════════════════════════════════════════════════════

    // Posts whose like is being processed right now (stops a double tap)
    private val likeInProgress = mutableSetOf<String>()

    // The post ids of each page loaded so far, oldest page first. Each page gets its own listener.
    private val loadedPages = MutableStateFlow<List<List<String>>>(emptyList())

    // Everything above must be declared BEFORE init, because init starts loading straight away
    init {
        observeFollowRelationship()
        observeBlockedUsers()
        getInitialPaginatedPosts()
        userPresenceRepository.observeConnection()
    }

    // ═════════════════════════════════════════════════════════════════════
    // 4. THE ENTRY POINT: every user action arrives here
    // ═════════════════════════════════════════════════════════════════════

    fun onEvents(homeFragmentEvents: HomeFragmentEvents) {
        when (homeFragmentEvents) {
            // Things only the Fragment can do (open a screen, show a menu): hand them straight back
            is HomeFragmentEvents.FloatingActionButton,
            is HomeFragmentEvents.OpenCommentBottomSheet,
            is HomeFragmentEvents.ProfileButton,
            is HomeFragmentEvents.ThreeVerticalButton -> sendOneTimeEvents(homeFragmentEvents)

            is HomeFragmentEvents.LikeButton -> onLikeClicked(homeFragmentEvents.post)
            is HomeFragmentEvents.FollowButton -> onFollowClicked(homeFragmentEvents.targetUserId)
            is HomeFragmentEvents.UnFollowButton -> onUnfollowClicked(homeFragmentEvents.targetUserId)
            is HomeFragmentEvents.GetPostFromLinkCall -> loadPostFromLink(homeFragmentEvents.postId)

            // These two are replaced in the post-management step (confirmation, real editing)
            is HomeFragmentEvents.EditPostSubmitted -> editPost(
                homeFragmentEvents.postId,
                homeFragmentEvents.newText
            )

            is HomeFragmentEvents.DeletePostConfirmed -> deletePost(homeFragmentEvents.postId)

            // Not handled here (yet)
            is HomeFragmentEvents.ReadMoreReadLess -> Unit
            is HomeFragmentEvents.RefreshFeed -> refreshFeed()

            is HomeFragmentEvents.BlockUser -> viewModelScope.launch {
                // On success observeBlockedUsers() removes their posts
                blockUserUseCase(homeFragmentEvents.userId).onFailure { reportPostFailure(it) }
            }

            else -> Unit
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 5. LIKING A POST
    // ═════════════════════════════════════════════════════════════════════

    private fun onLikeClicked(post: Post) {
        val postId = post.documentId

        // Ignore a tap while this post's like is still being processed
        if (!likeInProgress.add(postId)) return

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(likeButtonState = LikeButtonState.IsLoading(postId)) }

                likePostUseCase(postId).fold(
                    onSuccess = { nowLiked ->
                        val watched = isLiveWatched(postId)
                        _uiState.update { state ->
                            state.copy(
                                posts = state.posts.map { p ->
                                    when {
                                        p.documentId != postId -> p

                                        // A watched post: only the HEART changes here. The NUMBER arrives from
                                        // the server through the live listener, so one like can't be counted twice.
                                        watched -> p.copy(liked = nowLiked)

                                        // An old page with no listener: nobody else will report the new number,
                                        // so adjust it here (and only if the heart really changes).
                                        p.liked == nowLiked -> p
                                        else -> p.copy(
                                            liked = nowLiked,
                                            likeCount = (p.likeCount + if (nowLiked) 1 else -1).coerceAtLeast(
                                                0
                                            )
                                        )
                                    }
                                },
                                likeButtonState = LikeButtonState.Idle
                            )
                        }
                    },
                    onFailure = {
                        _uiState.update { it.copy(likeButtonState = LikeButtonState.Idle) }
                        sendOneTimeEvents(
                            HomeFragmentEvents.OneTimeEvents.LikeError("Couldn't update like. Please try again.")
                        )
                    }
                )
            } finally {
                likeInProgress.remove(postId)
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 6. FOLLOWING AND UNFOLLOWING
    // ═════════════════════════════════════════════════════════════════════

    private fun onFollowClicked(targetUserId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(followButtonState = FollowButtonState.IsLoading(targetUserId)) }

            try {
                followPostUseCase(targetUserId)

                // Pagination means the posts are loaded once and not recombined with the follow list,
                // so nobody updates the "Following" state of the posts already on screen.
                // We do it by hand: every loaded post by this person.
                _uiState.update { state ->
                    state.copy(
                        posts = state.posts.map { post ->
                            if (post.userId == targetUserId) post.copy(isFollowing = true) else post
                        }
                    )
                }
                _uiState.update {
                    it.copy(
                        followButtonState = FollowButtonState.Following(
                            targetUserId
                        )
                    )
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(followButtonState = FollowButtonState.Error(targetUserId)) }
            }
        }
    }

    private fun onUnfollowClicked(targetUserId: String) {
        viewModelScope.launch {
            // The button flips straight away, before the server confirms
            _uiState.update { state ->
                state.copy(
                    posts = state.posts.map { post ->
                        if (post.userId == targetUserId) post.copy(isFollowing = false) else post
                    }
                )
            }
            _uiState.update { it.copy(followButtonState = FollowButtonState.IsLoading(targetUserId)) }

            try {
                unFollowUserUseCase(targetUserId)
                _uiState.update { it.copy(followButtonState = FollowButtonState.Initial) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The server still has the follow, so the flip was wrong: put the buttons back to what is TRUE
                followingUserIds.value?.let { markFollowing(it) }
                _uiState.update { it.copy(followButtonState = FollowButtonState.Error(targetUserId)) }
            }
        }
    }

    // The follow list in Firestore is the source of truth. Whenever it changes (a tap here, Discover, a profile,
    // the Friend List, another phone), every post on screen is re-marked from it.
    private fun observeFollowRelationship() {
        viewModelScope.launch {
            followingUserIds.filterNotNull().collect { following -> markFollowing(following) }
        }
    }

    // Sets "Following" or "Follow" on every loaded post from the given list.
    // A post that is already right is left as it is, so nothing is redrawn needlessly.
    // Sets "Following" or "Follow" on every loaded post from the given list
    private fun markFollowing(following: Set<String>) {
        _uiState.update { state -> state.copy(posts = state.posts.withFollowState(following)) }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 7. OPENING A POST FROM A LINK OR A NOTIFICATION
    // ═════════════════════════════════════════════════════════════════════

    // The post is already in the list: just check it still exists on the server
    private fun loadPostFromLink(postId: String) {
        _uiState.update { it.copy(loadPostFromLinkCallState = LoadPostFromLinkCallState.IsLoading) }

        viewModelScope.launch {
            try {
                getPostFromLinkCallUseCase(postId)
                _uiState.update {
                    it.copy(loadPostFromLinkCallState = LoadPostFromLinkCallState.Success(postId))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The exception says which kind of problem it was; anything unexpected is "unknown"
                val error = (e as? GetPostFromLinkException)?.error ?: GetPostFromLinkError.Unknown
                _uiState.update {
                    it.copy(loadPostFromLinkCallState = LoadPostFromLinkCallState.Error(error))
                }
            }
        }
    }

    // The post isn't in the list yet: load page after page until it appears, or until there are no more
    fun checkAndGetPostFromLinkCallFromNextPaginatedState(postId: String) {
        viewModelScope.launch {
            while (true) {
                val currentPosts = _uiState.value.posts

                // Found it
                if (currentPosts.any { it.documentId == postId }) {
                    _uiState.update {
                        it.copy(loadPostFromLinkCallState = LoadPostFromLinkCallState.Success(postId))
                    }
                    break
                }

                // Not found and no more pages
                if (!_uiState.value.hasMorePosts) {
                    _uiState.update {
                        it.copy(
                            loadPostFromLinkCallState =
                                LoadPostFromLinkCallState.Error(GetPostFromLinkError.PostNotAvailable)
                        )
                    }
                    break
                }

                // Load exactly ONE more page and WAIT for it
                loadNextPageSuspend()
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 8. PAGINATION (10 posts at a time)
    // ═════════════════════════════════════════════════════════════════════


    // First page
    private fun getInitialPaginatedPosts() {
        _uiState.update { it.copy(isInitialLoading = true) }
        loadMoreIfEmpty()

        viewModelScope.launch {
            // Wait (briefly) until the follow list has loaded once, so the buttons don't flash the wrong state.
            // The wait is ONLY for that: the value used below is read again after the posts arrive.
            withTimeoutOrNull(FOLLOW_LIST_WAIT) { followingUserIds.filterNotNull().first() }

            val initialPosts = getPostsUseCase()
            registerPage(initialPosts)                    // start watching this page's numbers live

            _uiState.update { state ->
                state.copy(
                    // The follow list is read NOW, inside the update, not before the fetch. If a newer list
                    // arrived while the posts were downloading, it is used. If one arrives right after,
                    // the live collector corrects it.
                    posts = initialPosts.withFollowState(followingUserIds.value ?: emptySet()),
                    isInitialLoading = false,
                    hasMorePosts = initialPosts.size == LIMIT_SIZE
                )
            }
        }
    }

    // Pull to refresh and "See new posts": replaces the feed with the newest page
    private fun refreshFeed() {
        if (_uiState.value.isRefreshing || _uiState.value.isInitialLoading) return
        _uiState.update { it.copy(isRefreshing = true) }

        viewModelScope.launch {
            // If a next page is loading, let it finish, so it can't be added to the new list
            _uiState.first { !it.isLoadingMore }

            val newestBefore = _uiState.value.posts.maxOfOrNull { it.timestamp } ?: 0L

            // null = it failed or took too long
            val fresh = try {
                withTimeoutOrNull(REFRESH_TIMEOUT) { getPostsUseCase(refresh = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (fresh == null) {
                _uiState.update { it.copy(isRefreshing = false) }      // the old feed stays
                sendOneTimeEvents(HomeFragmentEvents.OneTimeEvents.RefreshFailed)
                return@launch
            }

            // Watch only the new first page for live counts
            loadedPages.value = emptyList()
            registerPage(fresh)

            _uiState.update { state ->
                state.copy(
                    posts = fresh.withFollowState(followingUserIds.value ?: emptySet()),
                    isRefreshing = false,
                    hasMorePosts = fresh.size == LIMIT_SIZE,
                    // A post opened from a link is done with, so the feed stops scrolling back to it
                    loadPostFromLinkCallState = LoadPostFromLinkCallState.Initial
                )
            }
            sendOneTimeEvents(
                HomeFragmentEvents.OneTimeEvents.FeedRefreshed(
                    fresh.count { it.timestamp > newestBefore && it.userId !in blockedUserIds.value }
                )
            )
            loadMoreIfEmpty()
        }
    }

    // Next page, as the user scrolls
    fun getNextPaginatedPosts() {
        if (_uiState.value.isLoadingMore || _uiState.value.isRefreshing) return

        viewModelScope.launch {
            val before = _uiState.value.posts.size
            do {
                _uiState.update { it.copy(isLoadingMore = true) }   // shows the pagination spinner
                loadNextPageSuspend()
                // A page with only blocked people's posts adds nothing, so get the one after it
            } while (_uiState.value.posts.size == before && _uiState.value.hasMorePosts)
        }
    }

    // Blocking someone removes their posts from the screen straight away
    private fun observeBlockedUsers() {
        viewModelScope.launch {
            blockedUserIds.collect { blocked ->
                _uiState.update { state ->
                    state.copy(posts = state.posts.filterNot { it.userId in blocked })
                }
                loadMoreIfEmpty()
            }
        }
    }

    // Everything loaded so far was by blocked people, but older posts exist
    private fun loadMoreIfEmpty() {
        val state = _uiState.value
        if (state.posts.isEmpty() && state.hasMorePosts && !state.isInitialLoading) getNextPaginatedPosts()
    }

    // Shared by getNextPaginatedPosts() and the "find a post from a link" loop
    private suspend fun loadNextPageSuspend() {
        val receivedPosts = getPostsUseCase()             // the next 10
        registerPage(receivedPosts)                       // start watching this page's numbers live

        _uiState.update { state ->
            // The follow list is read NOW (after the fetch), inside the update
            val following = followingUserIds.value ?: emptySet()
            state.copy(
                posts = state.posts + receivedPosts.withFollowState(following),
                isLoadingMore = false,
                // A full page means there may be more
                hasMorePosts = receivedPosts.size == LIMIT_SIZE
            )
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // 9. LIVE NUMBERS (likes, comments, edited text, deleted posts)
    // ═════════════════════════════════════════════════════════════════════

    // Called when a page is loaded, so that page starts being watched
    private fun registerPage(posts: List<Post>) {
        val ids = posts.map { it.documentId }
        if (ids.isNotEmpty()) loadedPages.update { it + listOf(ids) }   // listOf(ids): append ONE page
    }

    // Is this post on a page that has a live listener right now? (the newest MAX_LIVE_PAGES pages)
    private fun isLiveWatched(postId: String): Boolean =
        loadedPages.value.takeLast(MAX_LIVE_PAGES).any { page -> postId in page }

    // The Fragment runs this while Home is visible (it stops when Home leaves the screen).
    // One listener per page, started for each NEW page only. Pages that are already being watched
    // keep their listener, so scrolling to the next page doesn't re-read the earlier ones.
    suspend fun observeLiveUpdates() {
        channelFlow {
            val running = mutableMapOf<List<String>, Job>()
            loadedPages.collect { pages ->
                val wanted = pages.takeLast(MAX_LIVE_PAGES)
                // stop the listeners that fell out of the window
                running.keys.filter { it !in wanted }.forEach { running.remove(it)?.cancel() }
                // start the ones that are new
                wanted.forEach { ids ->
                    if (ids !in running) {
                        running[ids] =
                            launch { observePostUpdatesUseCase(ids).collect { send(it) } }
                    }
                }
            }
        }.collect { applyLiveUpdate(it) }
    }

    // Puts the server's numbers into the list the screen shows.
    // Only the live fields change: the heart, the follow state and "expanded" stay as they are.
    private fun applyLiveUpdate(update: PostLiveUpdate) {
        val changes = update.changed.associateBy { it.postId }
        val removed = update.removedIds.toSet()
        if (changes.isEmpty() && removed.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                posts = state.posts
                    .filter { it.documentId !in removed }          // deleted posts leave the feed
                    .map { post ->
                        changes[post.documentId]?.let { live ->
                            post.copy(
                                likeCount = live.likeCount,
                                commentCount = live.commentCount,
                                content = live.content,
                                editedAt = live.editedAt
                            )
                        } ?: post
                    }
            )
        }
    }

    private fun editPost(postId: String, newText: String) {
        if (!editInProgress.add(postId)) return

        viewModelScope.launch {
            try {
                editPostUseCase(postId, newText).fold(
                    onSuccess = { savedText ->
                        // Show it now. The live listener confirms it from the server a moment later.
                        _uiState.update { state ->
                            state.copy(
                                posts = state.posts.map { post ->
                                    if (post.documentId == postId) post.copy(
                                        content = savedText,
                                        editedAt = Timestamp.now()
                                    )
                                    else post
                                }
                            )
                        }
                    },
                    onFailure = { reportPostFailure(it) }
                )
            } finally {
                editInProgress.remove(postId)
            }
        }
    }

    private fun deletePost(postId: String) {
        if (_uiState.value.isDeletingPost) return            // one at a time
        _uiState.update { it.copy(isDeletingPost = true) }

        viewModelScope.launch {
            try {
                deletePostUseCase(postId).fold(
                    onSuccess = {
                        // Off the screen now (the live listener would also report it, which is harmless)
                        _uiState.update { state -> state.copy(posts = state.posts.filter { it.documentId != postId }) }
                    },
                    // The post stays in the feed, so the user can simply try again
                    onFailure = { reportPostFailure(it) }
                )
            } finally {
                _uiState.update { it.copy(isDeletingPost = false) }
            }
        }
    }

    private fun reportPostFailure(error: Throwable) {
        val failure = (error as? PostException)?.failure ?: PostFailure.Unknown
        sendOneTimeEvents(HomeFragmentEvents.OneTimeEvents.PostActionFailed(failure))
    }

    // Every post passes through here on its way to the screen: posts by blocked people are dropped,
    // and "Following" / "Follow" is set from the CURRENT follow list.
    private fun List<Post>.withFollowState(following: Set<String>): List<Post> =
        filterNot { it.userId in blockedUserIds.value }
            .map { post ->
                val nowFollowing = post.userId != null && post.userId in following
                if (post.isFollowing == nowFollowing) post else post.copy(isFollowing = nowFollowing)
            }

    private companion object {
        // Only the newest pages are watched live. Older ones stay as loaded until the next refresh.
        const val MAX_LIVE_PAGES = 5
        val FOLLOW_LIST_WAIT = 5.seconds
        val REFRESH_TIMEOUT = 15.seconds
    }
}
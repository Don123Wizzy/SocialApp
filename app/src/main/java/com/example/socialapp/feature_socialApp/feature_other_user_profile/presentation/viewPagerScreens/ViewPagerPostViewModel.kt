package com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.viewPagerScreens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.GetCurrentUserIdUseCase
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case.LikePostUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case.GetOtherUserPostsUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.events.ViewPagerPostEvents
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.OtherPostsResultState
import com.example.socialapp.feature_socialApp.feature_other_user_profile.presentation.state.ViewPagerPostState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ViewPagerPostViewModel @Inject constructor(
    private val getOtherUserPostsUseCase: GetOtherUserPostsUseCase,
    private val likePostUseCase: LikePostUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase
) : ViewModel() {

    val currentUserId: String = getCurrentUserIdUseCase()

    private val _events = Channel<ViewPagerPostEvents>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun sendOneTimeEvents(events: ViewPagerPostEvents) {
        viewModelScope.launch { _events.send(events) }
    }

    private val _uiState = MutableStateFlow(ViewPagerPostState())
    val uiState = _uiState.asStateFlow()

    // Posts whose like is being processed right now (stops a double tap)
    private val likeInProgress = mutableSetOf<String>()

    fun onEvents(events: ViewPagerPostEvents) {
        when (events) {
            is ViewPagerPostEvents.LikeButton -> onLikeClicked(events.post)
            // Comments and sharing are opened by the screen itself.
            // The rest does not apply on someone else's profile.
            else -> Unit
        }
    }

    fun getPosts(otherUserId: String) {
        // Already loading or loaded: the screen was only recreated (rotation, swiping between tabs)
        val current = _uiState.value.otherPostsResultState
        if (current is OtherPostsResultState.IsLoading || current is OtherPostsResultState.Success) return

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(otherPostsResultState = OtherPostsResultState.IsLoading) }

                val result = getOtherUserPostsUseCase(otherUserId)
                _uiState.update { it.copy(otherPostsResultState = OtherPostsResultState.Success(result)) }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        otherPostsResultState = OtherPostsResultState.Error("Unable to load posts, try again later")
                    )
                }
            }
        }
    }

    private fun onLikeClicked(post: Post) {
        val postId = post.documentId
        if (!likeInProgress.add(postId)) return

        viewModelScope.launch {
            try {
                likePostUseCase(postId).fold(
                    onSuccess = { nowLiked ->
                        // There is no live listener on this screen, so the number is adjusted here
                        updatePost(postId) { p ->
                            if (p.liked == nowLiked) p
                            else p.copy(
                                liked = nowLiked,
                                likeCount = (p.likeCount + if (nowLiked) 1 else -1).coerceAtLeast(0)
                            )
                        }
                    },
                    onFailure = { sendOneTimeEvents(ViewPagerPostEvents.LikeFailed) }
                )
            } finally {
                likeInProgress.remove(postId)
            }
        }
    }

    // Changes one post inside the loaded list
    private fun updatePost(postId: String, change: (Post) -> Post) {
        _uiState.update { state ->
            val loaded = state.otherPostsResultState as? OtherPostsResultState.Success
                ?: return@update state
            state.copy(
                otherPostsResultState = OtherPostsResultState.Success(
                    loaded.otherUserPost.map { if (it.documentId == postId) change(it) else it }
                )
            )
        }
    }
}
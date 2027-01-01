package com.example.socialapp.feature_socialApp.feature_block.presentation


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_block.domain.model.BlockedUser
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.ObserveBlockedUsersUseCase
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.UnblockUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BlockedUsersState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val users: List<BlockedUser> = emptyList(),
    val unblockingIds: Set<String> = emptySet()     // rows showing a spinner
)

@HiltViewModel
class BlockedUsersViewModel @Inject constructor(
    observeBlockedUsersUseCase: ObserveBlockedUsersUseCase,
    private val unblockUserUseCase: UnblockUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BlockedUsersState())
    val uiState = _uiState.asStateFlow()

    private val _unblockFailed = Channel<Unit>(Channel.BUFFERED)
    val unblockFailed = _unblockFailed.receiveAsFlow()

    init {
        viewModelScope.launch {
            observeBlockedUsersUseCase()
                .catch { _uiState.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { users -> _uiState.update { it.copy(isLoading = false, users = users) } }
        }
    }

    fun unblock(userId: String) {
        if (userId in _uiState.value.unblockingIds) return
        _uiState.update { it.copy(unblockingIds = it.unblockingIds + userId) }

        viewModelScope.launch {
            val result = unblockUserUseCase(userId)
            _uiState.update { it.copy(unblockingIds = it.unblockingIds - userId) }
            if (result.isFailure) _unblockFailed.send(Unit)
            // On success the row disappears by itself: the list is live
        }
    }
}
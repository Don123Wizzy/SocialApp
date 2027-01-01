package com.example.socialapp.feature_socialApp.feature_report.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_block.domain.use_case.BlockUserUseCase
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportReason
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportType
import com.example.socialapp.feature_socialApp.feature_report.domain.model.UserReport
import com.example.socialapp.feature_socialApp.feature_report.domain.use_case.ReportUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportUserState(
    val reason: ReportReason? = null,
    val details: String = "",
    val alsoBlock: Boolean = false,
    val isSending: Boolean = false
)

enum class ReportUserResult { Sent, SentButNotBlocked, Failed }

@HiltViewModel
class ReportUserViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,      // Hilt fills it with the form's arguments
    private val reportUserUseCase: ReportUserUseCase,
    private val blockUserUseCase: BlockUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUserState())
    val uiState = _uiState.asStateFlow()

    private val _results = Channel<ReportUserResult>(Channel.BUFFERED)
    val results = _results.receiveAsFlow()

    fun selectReason(reason: ReportReason) = _uiState.update { it.copy(reason = reason) }
    fun changeDetails(text: String) = _uiState.update { it.copy(details = text) }
    fun setAlsoBlock(block: Boolean) = _uiState.update { it.copy(alsoBlock = block) }

    fun send() {
        val state = _uiState.value
        val reason = state.reason ?: return
        val userId = savedStateHandle.get<String>(ReportUserSheet.ARG_USER_ID) ?: return
        if (state.isSending) return
        _uiState.update { it.copy(isSending = true) }

        viewModelScope.launch {
            val report = UserReport(
                type = ReportType.valueOf(savedStateHandle[ReportUserSheet.ARG_TYPE] ?: ReportType.USER.name),
                reportedUserId = userId,
                reason = reason,
                details = state.details,
                postId = savedStateHandle[ReportUserSheet.ARG_POST_ID],
                commentId = savedStateHandle[ReportUserSheet.ARG_COMMENT_ID],
                parentId = savedStateHandle[ReportUserSheet.ARG_PARENT_ID]
            )

            val result = when {
                reportUserUseCase(report).isFailure -> ReportUserResult.Failed
                state.alsoBlock && blockUserUseCase(userId).isFailure -> ReportUserResult.SentButNotBlocked
                else -> ReportUserResult.Sent
            }
            _uiState.update { it.copy(isSending = false) }
            _results.send(result)
        }
    }
}
package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.AddCommentUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.CommentCountUseCase
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case.GetCommentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.internal.ChannelFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import okio.Buffer
import javax.inject.Inject

@HiltViewModel
class CommentBottomSheetViewModel @Inject constructor(
    val addCommentUseCase: AddCommentUseCase,
    val getCommentUseCase: GetCommentUseCase,
    val commentCountUseCase : CommentCountUseCase
) : ViewModel() {

    private val _oneTimeEvents = Channel<CommentBottomSheetEvents>(Channel.BUFFERED)
    val oneTimeEvents = _oneTimeEvents.receiveAsFlow()

    private val _uiState = MutableStateFlow<CommentBottomSheetState>(CommentBottomSheetState())
    val uiState = _uiState.asStateFlow()

    private fun sendOneTimeEvents(events :CommentBottomSheetEvents ){
        viewModelScope.launch {
            _oneTimeEvents.send(events)
        }
    }


    fun onEvent(commentBottomSheetEvents: CommentBottomSheetEvents){
        when (commentBottomSheetEvents) {

            is CommentBottomSheetEvents.SendComment -> {
                val commentText = _uiState.value.commentText
                val documentId = commentBottomSheetEvents.documentId
                viewModelScope.launch {
                    addCommentUseCase(documentId,commentText)
                    commentCountUseCase(documentId)
                }
                _uiState.value = _uiState.value.copy(
                    commentText = ""
                )


            }
            is CommentBottomSheetEvents.MakeComment -> {
                _uiState.value = _uiState.value.copy(
                    commentText = commentBottomSheetEvents.comment
                )
            }
            is CommentBottomSheetEvents.LoadComment -> {
                getComments(commentBottomSheetEvents.documentId)
            }

        }

    }

    private fun getComments(documentId : String){
        val commentFlow = getCommentUseCase(documentId)
        viewModelScope.launch {
            commentFlow.collect { commentFlow ->
                _uiState.value = _uiState.value.copy(
                    commentForFeed = commentFlow
                )

            }
        }
    }


}
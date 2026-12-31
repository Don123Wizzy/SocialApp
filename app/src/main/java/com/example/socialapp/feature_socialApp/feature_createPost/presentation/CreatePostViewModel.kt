package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.socialapp.feature_socialApp.feature_createPost.domain.use_case.CreatePostUseCase
import com.example.socialapp.feature_socialApp.feature_createPost.presentation.model.CreatePostRequest
import com.example.socialapp.feature_socialApp.feature_createPost.result_model.CreatePostResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreatePostViewModel @Inject constructor(val createPostUseCase: CreatePostUseCase) :
    ViewModel() {

    //1) private var _oneTimeEvents = Channel<CommentActivityEvents>(Channel.BUFFERED)
    //This creating the a mutable variable variable of type CommentActivityEvents this is the pipeline
    //The Channel.BUFFERED ensures that any action or event that is fired without the activity already created is queued and not lost
    //so when the activity is created the event is conveyed in the pipeline to the activity for implementation
    //2)val oneTimeEvents = _oneTimeEvents.receiveAsFlow()
    //this is the readable part of the logic. Also the pipeline is  modified into a flow that receptive by the activity
    //3)private fun sendOneTimeEvent(event : CommentActivityEvents){
    //    viewModelScope.launch {
    //        _oneTimeEvents.send(event)
    //    }
    //
    //}
    //this is a helper that put the event into the pipeline or flow ( this is my own understanding )
    //Putting the event in the pipe line requires a coroutine because that is how channel is built (inherent property)


    //For one time events
    private val _oneTimeEvents = Channel<CreatePostEvents>(Channel.BUFFERED)  //writeable part
    val oneTimeEvents = _oneTimeEvents.receiveAsFlow()  // readable part

    // For regular events (state, stuff that persist on the screen
    private val _state = MutableStateFlow(CreatePostState())
    val state = _state.asStateFlow()


    // to place content in the channel pipe, a coroutine is needed
    // This is coroutine i used viewModelScope.launch{}
    private fun sendOneTimeEvent(event: CreatePostEvents) {
        viewModelScope.launch {
            _oneTimeEvents.send(event)
        }

    }


    fun onEvents(commentActivityEvents: CreatePostEvents) {

        when (commentActivityEvents) {
            is CreatePostEvents.OneTime.CloseCommentCreate -> {
                sendOneTimeEvent(CreatePostEvents.OneTime.CloseCommentCreate)
            }

            is CreatePostEvents.OneTime.CloseImageViewButtonIcon -> {
                sendOneTimeEvent(CreatePostEvents.OneTime.CloseImageViewButtonIcon)
            }

            is CreatePostEvents.OnImageSelected -> {
                _state.value = _state.value.copy(
                    selectedUri = commentActivityEvents.uris
                )
                sendOneTimeEvent(
                    CreatePostEvents.OneTime.NavigatingToEditingScreen(
                        commentActivityEvents.uris
                    )
                )


            }

            is CreatePostEvents.OneTime.ReselectGalleryImagePicker -> {
                sendOneTimeEvent(CreatePostEvents.OneTime.ReselectGalleryImagePicker)
            }

            is CreatePostEvents.ShareIdea -> {
                _state.value = _state.value.copy(
                    ideaMessage = commentActivityEvents.message
                )
            }

            is CreatePostEvents.OnUploadedPostImages -> {
                _state.value = _state.value.copy(
                    uploadedPostImage = commentActivityEvents.postImages
                )
            }

            is CreatePostEvents.OneTime.CreatePostUserContent -> {
                if (_state.value.isPosting) return          // a save is already running: ignore this tap
                _state.value = _state.value.copy(isPosting = true)

                viewModelScope.launch {
                    val post = CreatePostRequest(_state.value.ideaMessage, _state.value.uploadedPostImage)
                    val result = try {
                        createPostUseCase(post)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        CreatePostResult.Error("Couldn't create your post. Please try again.")
                    }

                    when (result) {
                        // isPosting stays true: the screen is about to close
                        is CreatePostResult.Success -> sendOneTimeEvent(
                            CreatePostEvents.OneTime.CreatePostUserContentSuccess(result.message)
                        )

                        is CreatePostResult.Error -> {
                            _state.value = _state.value.copy(isPosting = false)   // let the user try again
                            sendOneTimeEvent(
                                CreatePostEvents.OneTime.CreatePostUserContentError(result.error)
                            )
                        }

                        else -> _state.value = _state.value.copy(isPosting = false)
                    }
                }
            }

            is CreatePostEvents.OneTime.GalleryImagePicker -> {
                sendOneTimeEvent(CreatePostEvents.OneTime.GalleryImagePicker)
            }

            else -> {

            }
        }

    }
}
package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import android.net.Uri
import com.example.socialapp.data.PostImage

sealed class CreatePostEvents {
    data class ShareIdea(val message : String): CreatePostEvents()
    data class OnImageSelected (val uris : List<Uri>) : CreatePostEvents()
    data class OnUploadedPostImages (val postImages : List<PostImage>) : CreatePostEvents()

    sealed class OneTime : CreatePostEvents() {
        object CloseCommentCreate : OneTime()
        object GalleryImagePicker : OneTime()
        object CloseImageViewButtonIcon : OneTime()
        object ReselectGalleryImagePicker : OneTime()
        object CreatePostUserContent : OneTime()
        data class CreatePostUserContentSuccess(val message: String) : OneTime()
        data class CreatePostUserContentError(val error: String) : OneTime()

        data class NavigatingToEditingScreen(val receivedUris : List<Uri>) : OneTime()
    }
}
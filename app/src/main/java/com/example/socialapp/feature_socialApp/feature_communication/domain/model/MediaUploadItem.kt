package com.example.socialapp.feature_socialApp.feature_communication.domain.model

data class MediaUploadItem(
    val localMedia: LocalMediaItem,
    val remoteUrl: String? = null,
    val uploadState: MediaUploadState = MediaUploadState.NONE
) {
    /** Single definition of "this attachment is safely on Cloudinary". */
    val isUploaded: Boolean
        get() = uploadState == MediaUploadState.COMPLETED && !remoteUrl.isNullOrBlank()
}
package com.example.socialapp.feature_socialApp.feature_communication.domain.model

import android.net.Uri
import com.cloudinary.android.uploadwidget.utils.MediaType

data class MediaDisplayItem(
    val index: Int,
    val type: MediaType,
    val localUri: Uri? = null,
    val remoteUrl: String? = null,
    val uploadState: MediaUploadState = MediaUploadState.NONE
)

fun buildMediaDisplayItems(
    remoteItems: List<MediaItem>,
    uploadItems: List<MediaUploadItem>
): List<MediaDisplayItem> =
    (0 until maxOf(remoteItems.size, uploadItems.size)).mapNotNull { index ->
        val remote = remoteItems.getOrNull(index)
        val upload = uploadItems.getOrNull(index)

        MediaDisplayItem(
            index = index,
            type = remote?.type ?: upload?.localMedia?.type ?: return@mapNotNull null,
            localUri = upload?.localMedia?.uri,
            remoteUrl = remote?.url ?: upload?.remoteUrl,
            uploadState = if (remote != null) MediaUploadState.NONE
            else upload?.uploadState ?: MediaUploadState.NONE
        )
    }
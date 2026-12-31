package com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation

import com.example.socialapp.data.PostImage
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation.model.EditableImage

data class ImageEditActivityState (
    val editableImages : List<EditableImage> = emptyList(),
    val currentEditImageId : Long = 0,
    val uploadedPostDataFormat : List<PostImage> = emptyList(),
    val isUploading: Boolean = false
)

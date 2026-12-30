package com.example.socialapp.feature_socialApp.feature_communication.domain.model

import android.net.Uri
import com.cloudinary.android.uploadwidget.utils.MediaType

data class LocalMediaItem(
    val uri: Uri,
    val type: MediaType
)

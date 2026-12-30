package com.example.socialapp.feature_socialApp.feature_communication.presentation

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem

data class MediaComposeState(
    val caption : String? = null,
    val selectedMedia: List<LocalMediaItem> = emptyList(),  //All selected images and videos, in picker order
    val currentMediaIndex: Int = 0                          //Position of the media currently displayed

)

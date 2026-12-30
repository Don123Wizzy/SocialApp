package com.example.socialapp.feature_socialApp.feature_communication.presentation

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem

sealed class MediaComposeEvents {
    data class CaptionText(val text : String) : MediaComposeEvents()

    data class SelectedMedia(val media: List<LocalMediaItem>) : MediaComposeEvents()

    data class CurrentMediaChanged(val index: Int) : MediaComposeEvents()

    data class AddMoreMedia(val media: List<LocalMediaItem>) : MediaComposeEvents()

    data class DeleteMedia(val position: Int) : MediaComposeEvents()
}
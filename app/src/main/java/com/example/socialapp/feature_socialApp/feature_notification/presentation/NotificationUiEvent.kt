package com.example.socialapp.feature_socialApp.feature_notification.presentation

sealed class NotificationUiEvent {
    data class ShowUndoDelete(val notificationId: String) : NotificationUiEvent()
    object ShowDeleteError : NotificationUiEvent()

    data class OpenProfile(val userId: String) : NotificationUiEvent()

    // One-time event: tell the screen to open a post.
   // commentId = which comment (for the later highlight); openComments = also open the comment sheet
    data class OpenPost(
        val postId: String,
        val commentId: String? = null,
        val openComments: Boolean = false
    ) : NotificationUiEvent()

}
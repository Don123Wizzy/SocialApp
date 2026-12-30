package com.example.socialapp.feature_socialApp.config

object FireStoreNotificationSettings {
    const val DOC_ID = "notifications"

    // Field names inside that document. A missing field means "on".
    const val NOTIFY_FOLLOWS = "notifyFollows"
    const val NOTIFY_LIKES = "notifyLikes"
    const val NOTIFY_COMMENTS = "notifyComments"
}
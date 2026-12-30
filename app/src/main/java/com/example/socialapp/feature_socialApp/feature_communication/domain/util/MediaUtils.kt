package com.example.socialapp.feature_socialApp.feature_communication.domain.util
import android.content.Context
import android.net.Uri
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem

object MediaUtils {

    /**
     * Converts a list of media content URIs into LocalMediaItem objects.
     *
     * Uses ContentResolver to determine whether each URI represents
     * an image or a video. Unsupported media types are ignored.
     */
    fun convertUrisToLocalMediaItems(
        context: Context,
        uris: List<Uri>
    ): List<LocalMediaItem> {

        return uris.mapNotNull { uri ->

            val mimeType = context.contentResolver.getType(uri)

            when {
                mimeType?.startsWith("image/") == true -> {
                    LocalMediaItem(
                        uri = uri,
                        type = MediaType.IMAGE
                    )
                }

                mimeType?.startsWith("video/") == true -> {
                    LocalMediaItem(
                        uri = uri,
                        type = MediaType.VIDEO
                    )
                }

                else -> null
            }
        }
    }
}
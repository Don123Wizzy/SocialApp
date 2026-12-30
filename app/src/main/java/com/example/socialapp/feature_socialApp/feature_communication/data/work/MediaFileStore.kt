package com.example.socialapp.feature_socialApp.feature_communication.data.work

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaFileStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val directory: File
        get() = File(context.filesDir, "pending_media").apply { mkdirs() }

    /** True when this item already points at our own copy. */
    fun isAppCopy(item: LocalMediaItem): Boolean = item.uri.scheme == "file"

    /**
     * Streams the file into app storage (never loads it fully into memory,
     * so large videos are fine) and returns the item pointing at the copy.
     */
    suspend fun copyToAppStorage(item: LocalMediaItem): LocalMediaItem {
        if (isAppCopy(item)) return item

        return withContext(Dispatchers.IO) {
            val target = File(directory, "${UUID.randomUUID()}.${extensionFor(item)}")

            try {
                val input = context.contentResolver.openInputStream(item.uri)
                    ?: throw IOException("Unable to open ${item.uri}")

                input.use { source ->
                    target.outputStream().use { sink -> source.copyTo(sink) }
                }
            } catch (e: Exception) {
                target.delete() // never leave a half-written file behind
                throw e
            }

            item.copy(uri = Uri.fromFile(target))
        }
    }

    /** Removes the copy. Safe to call for items that were never copied. */
    fun delete(item: LocalMediaItem) {
        if (!isAppCopy(item)) return
        item.uri.path?.let { File(it).delete() }
    }

    private fun extensionFor(item: LocalMediaItem): String {
        val mimeType = context.contentResolver.getType(item.uri)
        return mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?: if (item.type == MediaType.VIDEO) "mp4" else "jpg"
    }
}
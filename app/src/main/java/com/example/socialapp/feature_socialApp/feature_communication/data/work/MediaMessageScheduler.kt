package com.example.socialapp.feature_socialApp.feature_communication.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns "send this media message" into a chain of background jobs:
 *
 *   upload attachment A → upload attachment B → ... → send message to Firestore
 *
 * Attachments that are already on Cloudinary (from an earlier attempt) get NO
 * worker. Their URLs are handed straight to the send worker, so a retry never
 * uploads the same file twice.
 */
@Singleton
class MediaMessageScheduler @Inject constructor(
    @ApplicationContext context: Context
) {

    private val workManager = WorkManager.getInstance(context)

    // Offline? The work simply waits and runs by itself when the network returns.
    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enqueue(message: Message, uploads: List<MediaUploadItem>) {
        val messageId = message.messageId

        val uploadRequests = uploads.withIndex()
            .filter { !it.value.isUploaded }
            .map { (index, upload) ->
                OneTimeWorkRequestBuilder<UploadAttachmentWorker>()
                    .setInputData(
                        workDataOf(
                            MediaWorkKeys.INDEX to index,
                            MediaWorkKeys.URI to upload.localMedia.uri.toString(),
                            MediaWorkKeys.TYPE to upload.localMedia.type.name
                        )
                    )
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                    .addTag(MediaWorkKeys.attachmentTag(index))
                    .build()
            }

        val sendInput = Data.Builder()
            .putString(MediaWorkKeys.MESSAGE_ID, messageId)
            .putString(MediaWorkKeys.RECEIVER_ID, message.receiverId)
            .putString(MediaWorkKeys.TEXT, message.text)
            .putStringArray(
                MediaWorkKeys.TYPES,
                uploads.map { it.localMedia.type.name }.toTypedArray()
            )
            .putStringArray(
                MediaWorkKeys.URIS,
                uploads.map { it.localMedia.uri.toString() }.toTypedArray()
            )

        // URLs we already have. The rest arrive from the upload workers' output.
        uploads.forEachIndexed { index, upload ->
            if (upload.isUploaded) sendInput.putString(MediaWorkKeys.urlKey(index), upload.remoteUrl)
        }

        val sendRequest = OneTimeWorkRequestBuilder<SendMessageWorker>()
            .setInputData(sendInput.build())
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(MediaWorkKeys.TAG_SEND)
            .build()

        val requests = uploadRequests + sendRequest

        // REPLACE: a manual retry starts a fresh chain instead of piling onto a failed one.
        var chain = workManager.beginUniqueWork(
            MediaWorkKeys.uniqueWorkName(messageId),
            ExistingWorkPolicy.REPLACE,
            requests.first()
        )
        requests.drop(1).forEach { chain = chain.then(it) }
        chain.enqueue()
    }

    /** Live state of every worker in this message's chain. */
    fun observe(messageId: String): Flow<List<WorkInfo>> =
        workManager.getWorkInfosForUniqueWorkFlow(MediaWorkKeys.uniqueWorkName(messageId))
}
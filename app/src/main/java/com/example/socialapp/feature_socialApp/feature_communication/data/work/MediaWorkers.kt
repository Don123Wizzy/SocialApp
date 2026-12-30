package com.example.socialapp.feature_socialApp.feature_communication.data.work

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers:
import android.content.Context
import android.net.Uri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationError
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationException
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.SendMessageUseCase
import com.example.socialapp.feature_socialApp.feature_communication.domain.use_case.UploadMediaUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
// NOTE: inside a Worker, plain `Result` means androidx.work's Result (success/retry/failure).
// Kotlin's own Result type is therefore written as `kotlin.Result` below.

/**
 * Uploads ONE attachment to Cloudinary.
 *
 * Passes along every URL it received from the previous worker plus its own,
 * so the final SendMessageWorker gets all of them.
 */
@HiltWorker
class UploadAttachmentWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val uploadMediaUseCase: UploadMediaUseCase
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val index = inputData.getInt(MediaWorkKeys.INDEX, -1)
        val uri = inputData.getString(MediaWorkKeys.URI)
        val type = inputData.getString(MediaWorkKeys.TYPE)
            ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() }

        if (index < 0 || uri == null || type == null) return Result.failure()

        val outcome: kotlin.Result<String> = try {
            uploadMediaUseCase(LocalMediaItem(Uri.parse(uri), type))
        } catch (e: CancellationException) {
            throw e // WorkManager stopped us; it will reschedule if needed
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }

        return outcome.fold(
            onSuccess = { url ->
                // Carry earlier attachments' URLs forward, then add ours.
                val output = Data.Builder()
                inputData.keyValueMap.forEach { (key, value) ->
                    if (key.startsWith("url_") && value is String) output.putString(key, value)
                }
                output.putString(MediaWorkKeys.urlKey(index), url)
                Result.success(output.build())
            },
            onFailure = { error ->
                val reason = (error as? CommunicationException)?.communicationError
                val retryable =
                    reason == CommunicationError.NetworkIssue ||
                            reason == CommunicationError.RequestTimeout

                if (retryable && runAttemptCount < MediaWorkKeys.MAX_ATTEMPTS) {
                    Result.retry() // WorkManager waits (exponential backoff) and tries again
                } else {
                    Result.failure()
                }
            }
        )
    }
}

/**
 * Last step of the chain: writes the message (with all Cloudinary URLs) to
 * Firestore. The repository's transaction is idempotent, so a retry can never
 * create a duplicate message or double-count unread messages.
 */
@HiltWorker
class SendMessageWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val sendMessageUseCase: SendMessageUseCase,
    private val mediaFileStore: MediaFileStore
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val messageId = inputData.getString(MediaWorkKeys.MESSAGE_ID) ?: return Result.failure()
        val receiverId = inputData.getString(MediaWorkKeys.RECEIVER_ID) ?: return Result.failure()
        val types = inputData.getStringArray(MediaWorkKeys.TYPES)?.toList().orEmpty()

        val mediaItems = types.mapIndexed { index, typeName ->
            // Missing URL = an upload never finished: do not send half a message.
            val url = inputData.getString(MediaWorkKeys.urlKey(index)) ?: return Result.failure()
            MediaItem(url = url, type = MediaType.valueOf(typeName))
        }

        val message = Message(
            messageId = messageId,
            receiverId = receiverId,
            text = inputData.getString(MediaWorkKeys.TEXT).orEmpty(),
            mediaItems = mediaItems
        )

        return try {
            sendMessageUseCase(message)
            deleteLocalCopies(types)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: CommunicationException) {
            val retryable =
                e.communicationError != CommunicationError.Unauthenticated &&
                        e.communicationError != CommunicationError.PermissionDenied

            if (retryable && runAttemptCount < MediaWorkKeys.MAX_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            Result.failure()
        }
    }

    /** Only after Firestore accepted the message are the copies no longer needed. */
    private fun deleteLocalCopies(types: List<String>) {
        inputData.getStringArray(MediaWorkKeys.URIS).orEmpty().forEachIndexed { index, uri ->
            val type = types.getOrNull(index)
                ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() }
                ?: return@forEachIndexed

            mediaFileStore.delete(LocalMediaItem(Uri.parse(uri), type))
        }
    }
}
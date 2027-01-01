package com.example.socialapp.feature_socialApp.feature_communication.data.repository

import android.util.Log
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.config.CloudinaryConfig
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.CloudinaryApi
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.MultiPartConverter
import com.example.socialapp.feature_socialApp.data.repository.UserPresenceRepository
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationError
import com.example.socialapp.feature_socialApp.feature_communication.domain.error.CommunicationException
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.LocalMediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaItem
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.Message
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageReaction
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import com.example.socialapp.feature_socialApp.feature_communication.domain.util.ConversationIdGenerator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import retrofit2.HttpException
import java.io.IOException
import kotlin.time.Duration

class CommunicationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val conversationIdGenerator: ConversationIdGenerator,
    private val userPresenceRepository: UserPresenceRepository,
    private val multipartConverter: MultiPartConverter,
    private val cloudinaryApi: CloudinaryApi
) : CommunicationRepository {

    // Was `throw Exception()` (no message, no type). Now the ViewModel's
    // Unauthenticated branch can send the user to the login screen.
    private val senderId: String
        get() = auth.currentUser?.uid
            ?: throw CommunicationException(CommunicationError.Unauthenticated)

    // ═════════════════════════════════════════════════════════════════════
    // Firestore references (one place builds every path)
    // ═════════════════════════════════════════════════════════════════════

    private fun conversationRef(conversationId: String) =
        firestore.collection(FireStoreCollections.CONVERSATION).document(conversationId)

    private fun messagesRef(conversationId: String) =
        conversationRef(conversationId).collection(FireStoreSubCollections.MESSAGES)

    private fun reactionsRef(message: Message) =
        messagesRef(conversationIdGenerator(message.senderId, message.receiverId))
            .document(message.messageId)
            .collection(FireStoreSubCollections.REACTIONS)

    // ═════════════════════════════════════════════════════════════════════
    // Messages
    // ═════════════════════════════════════════════════════════════════════

    override fun getCurrentUserId(): String = senderId

    override fun getMessageId(receiverId: String): String =
        messagesRef(conversationIdGenerator(senderId, receiverId)).document().id

    override suspend fun sendMessage(message: Message) {
        try {
            deliver(message)
        } catch (e: CommunicationException) {
            // Refused by the rules: one of the two people blocked the other
            if (e.communicationError != CommunicationError.PermissionDenied) throw e
            saveUndelivered(message)
        }
    }

    // The sender sees a normal sent message. The other person never receives it:
// no message, no unread count, and no change in their conversation list.
    private suspend fun saveUndelivered(message: Message) {
        val me = senderId
        val conversationId = conversationIdGenerator(me, message.receiverId)

        firestoreCall(10.seconds) {
            messagesRef(conversationId).document(message.messageId)
                .set(message.toFirestoreMap(senderId = me) + ("undelivered" to true))
                .await()
        }
    }

    private suspend fun deliver(message: Message) {
        val me = senderId
        val receiverId = message.receiverId
        val conversationId = conversationIdGenerator(me, receiverId)


        firestoreCall(10.seconds) {

            // Guard: never write to, or recreate a conversation for, someone whose account is gone.
            // Without it a retry of an old failed message would bring the dead conversation back.
            val recipientExists = firestore.collection(FireStoreCollections.USERS)
                .document(receiverId).get().await().exists()
            if (!recipientExists) throw CommunicationException(CommunicationError.RecipientDeleted)

            val recipientActiveConversationId =
                userPresenceRepository.getOtherUserActiveConversation(receiverId)

            firestore.runTransaction { tx ->
                val conversationRef = conversationRef(conversationId)
                val messageRef = messagesRef(conversationId).document(message.messageId)

                // Firestore rule: ALL reads before ANY write.
                val conversationSnapshot = tx.get(conversationRef)
                val existingMessage = tx.get(messageRef)

                // IDEMPOTENCY: a retry after an uncertain network result (the
                // first attempt may have committed even though we timed out)
                // must not write again or add another unread count.
                if (existingMessage.exists()) return@runTransaction null

                val isRecipientViewingChat = conversationId == recipientActiveConversationId

                val unreadCounts = conversationSnapshot.readUnreadCounts().toMutableMap()
                if (!isRecipientViewingChat) {
                    unreadCounts[receiverId] = (unreadCounts[receiverId] ?: 0L) + 1L
                }

                val conversationData = mutableMapOf<String, Any?>(
                    "conversationId" to conversationId,
                    "participantIds" to listOf(me, receiverId).sorted(),
                    // "📷 Photo" for media-only messages; text messages unchanged.
                    "lastMessage" to message.previewText,
                    "lastMessageTimestamp" to FieldValue.serverTimestamp(),
                    "unreadCounts" to unreadCounts,
                    "lastMessageId" to message.messageId
                )
                if (!conversationSnapshot.exists()) {
                    conversationData["createdAt"] = FieldValue.serverTimestamp()
                }

                tx.set(messageRef, message.toFirestoreMap(senderId = me))
                tx.set(conversationRef, conversationData, SetOptions.merge())
                null
            }.await()
        }
    }

    override fun observeMessages(receiverId: String): Flow<List<Message>> {
        val me = senderId
        val conversationId = conversationIdGenerator(me, receiverId)

        return messagesRef(conversationId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    // An undelivered message is shown only to the person who wrote it
                    .filterNot { it.getBoolean("undelivered") == true && it.getString("senderId") != me }
                    .map { it.toMessage() }
            }
    }

    override suspend fun deleteMessage(messageId: String, receiverId: String) {
        val conversationId = conversationIdGenerator(senderId, receiverId)

        firestoreCall(10.seconds) {
            firestore.runTransaction { tx ->
                val conversationRef = conversationRef(conversationId)
                val conversationSnapshot = tx.get(conversationRef)

                tx.update(
                    messagesRef(conversationId).document(messageId),
                    mapOf("isDeleted" to true)
                )

                if (conversationSnapshot.getString("lastMessageId") == messageId) {
                    tx.update(conversationRef, mapOf("lastMessage" to "This message was deleted"))
                }
                null
            }.await()
        }
    }

    override suspend fun editMessage(
        editedMessageText: String,
        receiverId: String,
        messageId: String
    ) {
        val conversationId = conversationIdGenerator(senderId, receiverId)

        firestoreCall(10.seconds) {
            messagesRef(conversationId).document(messageId)
                .update(mapOf("text" to editedMessageText, "isEdited" to true))
                .await()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // Reactions
    // ═════════════════════════════════════════════════════════════════════

    override fun observeMessageReaction(message: Message): Flow<List<MessageReaction>> =
        reactionsRef(message).snapshots().map { snapshot ->
            snapshot.documents.map { doc ->
                MessageReaction(
                    userId = doc.getString("userId").orEmpty(),
                    emoji = doc.getString("emoji").orEmpty()
                )
            }
        }

    override suspend fun addOrUpdateMessageReaction(message: Message, emoji: String) {
        val me = senderId
        firestoreCall(5.seconds) {
            reactionsRef(message).document(me)
                .set(mapOf("userId" to me, "emoji" to emoji))
                .await()
        }
    }

    override suspend fun deleteMessageReaction(message: Message) {
        val me = senderId
        // Previously had no timeout, so it could hang forever offline.
        firestoreCall(5.seconds) {
            reactionsRef(message).document(me).delete().await()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // Cloudinary upload
    // ═════════════════════════════════════════════════════════════════════

    /**
     * Returns Result.failure(CommunicationException) for expected problems, so
     * the "Result<String>" the use case promises is actually honoured.
     * CancellationException is always rethrown (never swallowed).
     */
    override suspend fun uploadMedia(mediaItem: LocalMediaItem): Result<String> =
        try {
            Result.success(performUpload(mediaItem))
        } catch (e: TimeoutCancellationException) { // must be caught BEFORE CancellationException
            Result.failure(CommunicationException(CommunicationError.RequestTimeout))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(
                CommunicationException(
                    when (e.code()) {
                        401 -> CommunicationError.Unauthenticated
                        403 -> CommunicationError.PermissionDenied
                        else -> CommunicationError.Unknown
                    }
                )
            )
        } catch (e: IOException) {
            Result.failure(CommunicationException(CommunicationError.NetworkIssue))
        } catch (e: SecurityException) { // the content URI is no longer readable
            Result.failure(CommunicationException(CommunicationError.PermissionDenied))
        } catch (e: Exception) {
            Result.failure(CommunicationException(CommunicationError.Unknown))
        }


    // ═════════════════════════════════════════════════════════════════════
    // observeOtherUserAccountExists
    // ═════════════════════════════════════════════════════════════════════

    override fun observeOtherUserAccountExists(userId: String): Flow<Boolean> =
        firestore.collection(FireStoreCollections.USERS).document(userId)
            // INCLUDE asks to be told when the answer becomes "confirmed by the server",
            // not only when the data changes. We need that, see the filter below.
            .snapshots(MetadataChanges.INCLUDE)
            // "Missing" from the phone's cache proves nothing: the document might just not be
            // cached yet. Only believe "missing" when the server itself said so.
            .filter { snapshot -> snapshot.exists() || !snapshot.metadata.isFromCache }
            .map { snapshot -> snapshot.exists() }
            // If we can't tell (no connection, an error), don't lock the chat
            .catch { emit(true) }

    private suspend fun performUpload(mediaItem: LocalMediaItem): String {
        val mimeType = when (mediaItem.type) {
            MediaType.IMAGE -> "image/jpeg"
            MediaType.VIDEO -> "video/mp4"
        }

        // BUG FIX: the converter reads the WHOLE file into memory. The
        // ViewModel runs on Main, so that used to happen on the main thread
        // (jank/ANR for videos). It now runs on the IO dispatcher.
        // (Still loads the full file in RAM: see the summary for the streaming fix.)
        val filePart = withContext(Dispatchers.IO) {
            multipartConverter.convert(mediaItem.uri, mimeType)
        }

        val uploadPreset = CloudinaryConfig.UPLOAD_PRESET.toRequestBody("text/plain".toMediaType())
        val cloudName = CloudinaryConfig.CLOUD_NAME

        val response = withTimeout(60.seconds) {
            when (mediaItem.type) {
                MediaType.IMAGE -> cloudinaryApi.uploadImage(cloudName, filePart, uploadPreset)
                MediaType.VIDEO -> cloudinaryApi.uploadVideo(cloudName, filePart, uploadPreset)
            }
        }

        return response.secureUrl
    }

    // ═════════════════════════════════════════════════════════════════════
    // Shared helpers
    // ═════════════════════════════════════════════════════════════════════

    /**
     * Runs a Firestore call with a timeout and translates every failure into
     * a CommunicationException. This replaces ~60 lines of identical
     * try/catch blocks that were copy-pasted into each function.
     */
    private suspend fun <T> firestoreCall(timeout: Duration, block: suspend () -> T): T =
        try {
            withTimeout(timeout) { block() }
        } catch (e: TimeoutCancellationException) { // must come before CancellationException
            throw CommunicationException(CommunicationError.NetworkIssue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            throw CommunicationException(
                when (e.code) {
                    FirebaseFirestoreException.Code.UNAUTHENTICATED -> CommunicationError.Unauthenticated
                    FirebaseFirestoreException.Code.UNAVAILABLE -> CommunicationError.NetworkIssue
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> CommunicationError.PermissionDenied
                    else -> CommunicationError.Unknown
                }
            )
        }
}

// ═════════════════════════════════════════════════════════════════════════
// Mapping: Message <-> Firestore document (private to this file)
// ═════════════════════════════════════════════════════════════════════════

private fun Message.toFirestoreMap(senderId: String): Map<String, Any?> = mapOf(
    "senderId" to senderId,
    "receiverId" to receiverId,
    "text" to text,
    "timestamp" to FieldValue.serverTimestamp(),
    // Only remote URLs are stored, never local content URIs.
    "mediaItems" to mediaItems.map { mapOf("url" to it.url, "type" to it.type.name) },
    "replyToMessageId" to replyToMessageId,
    "replyToMessageText" to replyToMessageText,
    "isForwarded" to isForwarded,
    "replyToSenderId" to replyToSenderId
)

private fun DocumentSnapshot.toMessage(): Message = Message(
    messageId = id,
    senderId = getString("senderId").orEmpty(),
    receiverId = getString("receiverId").orEmpty(),
    text = getString("text").orEmpty(),
    // ESTIMATE: a document with a pending serverTimestamp has no time yet and
    // used to come back as 0L, which sorted it to the TOP of the chat.
    timestamp = getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?.toDate()?.time ?: 0L,
    // Every message loaded from Firestore counts as SENT.
    status = MessageStatus.SENT,
    isDeleted = getBoolean("isDeleted") ?: false,
    isEdited = getBoolean("isEdited") ?: false,
    mediaItems = parseMediaItems(get("mediaItems")),
    replyToMessageId = getString("replyToMessageId"),
    replyToMessageText = getString("replyToMessageText"),
    isForwarded = getBoolean("isForwarded") ?: false,
    replyToSenderId = getString("replyToSenderId")

)

/** Skips any malformed entry instead of crashing the whole chat. */
private fun parseMediaItems(raw: Any?): List<MediaItem> =
    (raw as? List<*>).orEmpty().mapNotNull { entry ->
        val map = entry as? Map<*, *> ?: return@mapNotNull null
        val url = map["url"] as? String ?: return@mapNotNull null
        val type = (map["type"] as? String)
            ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() }
            ?: return@mapNotNull null

        MediaItem(url = url, type = type)
    }

/** Safe replacement for the unchecked `as? Map<String, Long>` cast. */
private fun DocumentSnapshot.readUnreadCounts(): Map<String, Long> =
    (get("unreadCounts") as? Map<*, *>).orEmpty().mapNotNull { (key, value) ->
        (key as? String)?.let { it to ((value as? Number)?.toLong() ?: 0L) }
    }.toMap()
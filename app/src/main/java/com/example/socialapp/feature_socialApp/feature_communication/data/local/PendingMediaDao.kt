package com.example.socialapp.feature_socialApp.feature_communication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadState
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus
import kotlinx.coroutines.flow.Flow


// DAO

@Dao
abstract class PendingMediaDao {

    @Insert
    abstract suspend fun insertMessage(message: PendingMessageEntity)

    @Insert
    abstract suspend fun insertAttachments(attachments: List<PendingAttachmentEntity>)

    /** Message and attachments are saved together or not at all. */
    @Transaction
    open suspend fun insertPending(
        message: PendingMessageEntity,
        attachments: List<PendingAttachmentEntity>
    ) {
        insertMessage(message)
        insertAttachments(attachments)
    }

    /** Live list for one conversation. Emits again whenever any row changes. */
    @Transaction
    @Query("SELECT * FROM pending_messages WHERE senderId = :senderId AND receiverId = :receiverId")
    abstract fun observePending(senderId: String, receiverId: String): Flow<List<PendingMessageWithAttachments>>

    @Transaction
    @Query("SELECT * FROM pending_messages WHERE messageId = :messageId")
    abstract suspend fun getPending(messageId: String): PendingMessageWithAttachments?

    @Query("UPDATE pending_messages SET status = :status WHERE messageId = :messageId")
    abstract suspend fun updateMessageStatus(messageId: String, status: MessageStatus)

    @Query("UPDATE pending_attachments SET uri = :uri WHERE messageId = :messageId AND position = :position")
    abstract suspend fun updateAttachmentUri(messageId: String, position: Int, uri: String)

    /** A null [remoteUrl] keeps the URL that is already stored. */
    @Query(
        "UPDATE pending_attachments SET uploadState = :state, " +
                "remoteUrl = COALESCE(:remoteUrl, remoteUrl) " +
                "WHERE messageId = :messageId AND position = :position"
    )
    abstract suspend fun updateAttachmentState(
        messageId: String,
        position: Int,
        state: MediaUploadState,
        remoteUrl: String?
    )

    @Query("UPDATE pending_attachments SET uploadState = 'NONE' WHERE messageId = :messageId AND uploadState = 'FAILED'")
    abstract suspend fun resetFailedAttachments(messageId: String)

    /** Rows whose message Firestore has already accepted are no longer needed. */
    @Query("DELETE FROM pending_messages WHERE senderId = :senderId AND receiverId = :receiverId AND status = 'SENT'")
    abstract suspend fun deleteSent(senderId: String, receiverId: String)
}
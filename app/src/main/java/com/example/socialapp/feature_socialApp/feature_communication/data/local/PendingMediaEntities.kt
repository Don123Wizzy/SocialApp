package com.example.socialapp.feature_socialApp.feature_communication.data.local

import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MediaUploadState

// Keep your own `package ...` line at the top, plus the imports Alt+Enter offers:

import androidx.room.*
import com.cloudinary.android.uploadwidget.utils.MediaType
import com.example.socialapp.feature_socialApp.feature_communication.domain.model.MessageStatus

// ═════════════════════════════════════════════════════════════════════════
// TABLES
// ═════════════════════════════════════════════════════════════════════════

/** A media message the user sent that Firestore may not have confirmed yet. */
@Entity(tableName = "pending_messages")
data class PendingMessageEntity(
    @PrimaryKey val messageId: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val timestamp: Long,
    val status: MessageStatus          // SENDING, SENT or FAILED
)

/** One attachment of a pending message. Deleted automatically with its message. */
@Entity(
    tableName = "pending_attachments",
    primaryKeys = ["messageId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PendingMessageEntity::class,
            parentColumns = ["messageId"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("messageId")]
)
data class PendingAttachmentEntity(
    val messageId: String,
    val position: Int,                 // (not named "index": that is an SQL keyword)
    val uri: String,
    val type: MediaType,
    val remoteUrl: String? = null,
    val uploadState: MediaUploadState = MediaUploadState.NONE
)

/** A message together with its attachments, loaded in one query. */
data class PendingMessageWithAttachments(
    @Embedded val message: PendingMessageEntity,
    @Relation(parentColumn = "messageId", entityColumn = "messageId")
    val attachments: List<PendingAttachmentEntity>
)
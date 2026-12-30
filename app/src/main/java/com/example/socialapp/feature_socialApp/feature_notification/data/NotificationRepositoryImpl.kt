package com.example.socialapp.feature_socialApp.feature_notification.data

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreNotificationSettings
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationException
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationFailure
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.repository.NotificationRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.firestore.toObject

import javax.inject.Inject

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.tasks.await


import kotlin.time.Duration.Companion.seconds

class NotificationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : NotificationRepository {

    private fun notificationsRef(userId: String) =
        firestore.collection(FireStoreCollections.USERS).document(userId)
            .collection(FireStoreSubCollections.NOTIFICATIONS)

    override fun observeNotifications(): Flow<List<NotificationItem>> {
        val uid = auth.currentUser?.uid
            ?: return flow { throw NotificationException(NotificationFailure.UnidentifiedUser) }

        return notificationsRef(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(MAX_NOTIFICATIONS)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        NotificationDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain(doc.id, isRead = doc.getBoolean("isRead") ?: false) // this calls the toDomain function which convert the NotificationDto to NotificationItem
                }
            }
            .catch {throwable ->
                throw throwable.toNotificationException()

            }
    }



    override suspend fun createNotification(
        type: NotificationType,
        targetUserId: String?,
        postId: String?,
        commentId: String?,
        replyId: String?
    ): Result<Unit> {
        return try {
            val actorId = auth.currentUser?.uid
                ?: return Result.failure(NotificationException(NotificationFailure.UnidentifiedUser))

            withTimeout(10.seconds) {
                // 1. Who receives it? Likes and comments go to the post's owner. Follows and replies go to the
                //    person the caller named (the security rules check that this is right).
                var previewImage: String? = null
                val recipientId: String = when (type) {
                    NotificationType.FOLLOW ->
                        targetUserId ?: return@withTimeout Result.failure<Unit>(IllegalArgumentException("targetUserId required"))

                    NotificationType.LIKE, NotificationType.COMMENT, NotificationType.REPLY -> {
                        val id = postId ?: return@withTimeout Result.failure<Unit>(IllegalArgumentException("postId required"))
                        val postDoc = firestore.collection(FireStoreCollections.POSTS).document(id).get().await()
                        previewImage = firstImageUrl(postDoc)
                        if (type == NotificationType.REPLY) {
                            targetUserId ?: return@withTimeout Result.failure<Unit>(IllegalArgumentException("targetUserId required"))
                        } else {
                            postDoc.getString("userId")
                                ?: return@withTimeout Result.failure<Unit>(IllegalStateException("Post has no owner"))
                        }
                    }
                }

                // 2. Never notify yourself
                if (recipientId == actorId) return@withTimeout Result.success(Unit)

                // 3. Has the recipient switched this kind off? (Replies use the Comments switch.)
                val switchField = when (type) {
                    NotificationType.FOLLOW -> FireStoreNotificationSettings.NOTIFY_FOLLOWS
                    NotificationType.LIKE -> FireStoreNotificationSettings.NOTIFY_LIKES
                    NotificationType.COMMENT, NotificationType.REPLY -> FireStoreNotificationSettings.NOTIFY_COMMENTS
                }
                val recipientSettings = firestore.collection(FireStoreCollections.USERS).document(recipientId)
                    .collection(FireStoreSubCollections.SETTINGS).document(FireStoreNotificationSettings.DOC_ID)
                    .get().await()
                if (recipientSettings.getBoolean(switchField) == false) return@withTimeout Result.success(Unit)

                // 4. A deterministic id: a retry overwrites the same document instead of making a second one
                val notificationId = when (type) {
                    NotificationType.FOLLOW -> "follow_$actorId"
                    NotificationType.LIKE -> "like_${actorId}_$postId"
                    NotificationType.COMMENT ->
                        "comment_" + (commentId ?: return@withTimeout Result.failure<Unit>(IllegalArgumentException("commentId required")))
                    NotificationType.REPLY ->
                        "reply_" + (replyId ?: return@withTimeout Result.failure<Unit>(IllegalArgumentException("replyId required")))
                }
                val ref = notificationsRef(recipientId).document(notificationId)

                // like -> unlike -> like must not bring an old notification back to the top
                if (type == NotificationType.LIKE && ref.get().await().exists()) {
                    return@withTimeout Result.success(Unit)
                }

                // 5. The actor's name and photo are copied in, the same way comments do it
                val actorDoc = firestore.collection(FireStoreCollections.USERS).document(actorId).get().await()
                ref.set(
                    mapOf(
                        "type" to type.name,
                        "actorId" to actorId,
                        "actorName" to (actorDoc.getString("name") ?: "Unknown User"),
                        "actorProfileImage" to actorDoc.getString("userProfileImage"),
                        "postId" to postId,
                        "postPreviewImage" to previewImage,
                        "commentId" to commentId,     // for a reply: the comment it sits under, so a tap opens that thread
                        "replyId" to replyId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "isRead" to false
                    )
                ).await()
                Result.success(Unit)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(NotificationException(NotificationFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e.toNotificationException())
        }
    }

    override suspend fun deleteNotification(notificationId: String): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(NotificationException(NotificationFailure.UnidentifiedUser))

            withTimeout(10.seconds) {
                notificationsRef(uid).document(notificationId).delete().await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(NotificationException(NotificationFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e.toNotificationException())
        }
    }

    // For marking a notification objet AsRead
    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(NotificationException(NotificationFailure.UnidentifiedUser))
            withTimeout(10.seconds) {
                //updated the notification document
                notificationsRef(uid).document(notificationId).update("isRead", true).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(NotificationException(NotificationFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e.toNotificationException())
        }
    }

    // NotificationRepositoryImpl: add (and `private const val MAX_BADGE_COUNT = 100L` in the companion)
    override fun observeUnreadCount(): Flow<Int> {
        val uid = auth.currentUser?.uid ?: return flowOf(0)

        return notificationsRef(uid)
            .whereEqualTo("isRead", false)
            .limit(MAX_BADGE_COUNT)
            .snapshots()
            .map { it.size() }
            .catch { emit(0) }   // a failed badge should never break the Home screen
    }

    // The first image URL of a post, or null for text-only posts
    private fun firstImageUrl(postDoc: DocumentSnapshot): String? {
        val images = postDoc.get("imagePostList") as? List<*>
        val first = images?.firstOrNull() as? Map<*, *>
        return (first?.get("url") as? String)?.takeIf { it.isNotBlank() }
    }


    //The purpose of toNotificationException() is to take different exception types (mostly Firebase or other technical exceptions),
    // and convert them into a consistent application-specific exception: NotificationException
    private fun Throwable.toNotificationException(): NotificationException = when {
        this is NotificationException -> this
        this is FirebaseFirestoreException && (
                code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                        code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                ) -> NotificationException(NotificationFailure.NetworkIssue, this)
        else -> NotificationException(NotificationFailure.Unknown, this)
    }

    private companion object {
        const val MAX_NOTIFICATIONS = 50L
        const val MAX_BADGE_COUNT = 100L
    }
}
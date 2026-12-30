package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.repository

import android.util.Log
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.helper.CommentCleanup
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentException
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds


// What the delete transaction found
private sealed interface DeleteOutcome {
    object AlreadyGone : DeleteOutcome
    object NotAllowed : DeleteOutcome
    data class Deleted(val notifyUserId: String?, val notificationId: String) : DeleteOutcome
}

class CommentRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val commentCleanup: CommentCleanup
) : CommentRepository {

    private lateinit var name: String
    private var imageProfilePic: String? = null
    private var jobDescription: String? = null

    override suspend fun addComment(documentId: String, comment: String): String? {
        val uid = auth.currentUser?.uid ?: return null

        val userSnapshot = firestore.collection(FireStoreCollections.USERS)
            .document(uid)
            .get()
            .await()

        name = userSnapshot.getString("name") ?: "Unknown User"
        imageProfilePic = userSnapshot.getString("userProfileImage")
        jobDescription = userSnapshot.getString("jobTitle")


        val commentDocumentId =
            firestore.collection(FireStoreCollections.POSTS).document(documentId).collection(
                FireStoreCollections.COMMENTS
            ).document()

        val userComment = hashMapOf(
            "commentText" to comment,
            "name" to name,
            "userId" to uid,
            "postId" to documentId,
            "timestamp" to FieldValue.serverTimestamp(),
            "likeCount" to 0,
            "isLiked" to false,
            "jobDescription" to jobDescription,
            "imageProfilePic" to imageProfilePic
        )
        commentDocumentId.set(userComment).await()

        return commentDocumentId.id
    }

    override fun getComment(documentId: String): Flow<List<CommentModel>> {
        return firestore.collection(FireStoreCollections.POSTS).document(documentId).collection(
            FireStoreCollections.COMMENTS
        ).orderBy(FireStorePostFields.TIME_STAMP, Query.Direction.DESCENDING)
            .snapshots() //Keep watching this collection, and whenever something changes, notify me with the latest snapshot
            .map {
                it.documents.mapNotNull { documentSnapshot ->
                    val commentDocument = documentSnapshot
                        .toObject(
                            CommentModel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )!!
                        .apply { commentId = documentSnapshot.id }
                    commentDocument
                }
            }
    }

    override suspend fun commentCount(documentId: String) {
        // below are the logic on how i got the number of comment documents in a query
        val commentQuery = firestore.collection(FireStoreCollections.POSTS)
            .document(documentId).collection(FireStoreCollections.COMMENTS)

        val commentQueryToBeCounted = commentQuery.count()
        val snapshot = commentQueryToBeCounted.get(AggregateSource.SERVER).await()
        val numberOfComments = snapshot.count.toInt()

        firestore.collection(FireStoreCollections.POSTS).document(documentId).update(
            FireStorePostFields.COMMENT_COUNT, numberOfComments
        ).await()

    }

    override fun getCurrentUserId(): String? = auth.currentUser?.uid

    override fun observeLikedCommentIds(postId: String): Flow<Set<String>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptySet())

        // A "collection group" query searches every "likes" collection at once. The postId filter keeps it to
        // this post's COMMENT likes (post likes carry no postId field, so they never match).
        return firestore.collectionGroup(FireStoreSubCollections.LIKES)
            .whereEqualTo("userId", uid)
            .whereEqualTo("postId", postId)
            .snapshots()
            // A like lives at posts/{post}/comment/{commentId}/likes/{uid}, so the comment is two levels up
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.reference.parent.parent?.id }.toSet()
            }
            // A missing index is reported here, WITH a link that creates it. The hearts show as unliked meanwhile.
            .catch { error ->
                Log.e("CommentRepo", "Liked comments listener failed", error)
                emit(emptySet())
            }
    }

    override suspend fun toggleCommentLike(
        postId: String,
        commentId: String,
        parentId: String?
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(CommentException(CommentFailure.NotSignedIn))
        val ref = entryRef(postId, commentId, parentId)
        val likeRef = ref.collection(FireStoreSubCollections.LIKES).document(uid)

        return commentCall {
            val nowLiked: Boolean? = firestore.runTransaction { tx ->
                val entry =
                    tx.get(ref)            // reads first, writes after: a transaction requires it
                val like = tx.get(likeRef)
                // A deleted comment, or a placeholder, can't be liked
                if (!entry.exists() || entry.getTimestamp("deletedAt") != null) return@runTransaction null

                val count = entry.getLong("likeCount") ?: 0L
                if (like.exists()) {
                    // The SERVER decides like or unlike from whether my like document exists
                    tx.delete(likeRef)
                    tx.update(ref, "likeCount", (count - 1).coerceAtLeast(0L))
                    false
                } else {
                    tx.set(
                        likeRef,
                        mapOf(
                            "userId" to uid,
                            "postId" to postId,
                            "likedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(ref, "likeCount", count + 1)
                    true
                }
            }.await()
            nowLiked ?: throw CommentException(CommentFailure.CommentUnavailable)
        }
    }

    // A comment lives at posts/{post}/comment/{id}. A reply lives at posts/{post}/comment/{parent}/replies/{id}.
    private fun entryRef(postId: String, commentId: String, parentId: String?): DocumentReference {
        val comments = firestore.collection(FireStoreCollections.POSTS).document(postId)
            .collection(FireStoreCollections.COMMENTS)
        return if (parentId == null) comments.document(commentId)
        else comments.document(parentId).collection(FireStoreSubCollections.REPLIES)
            .document(commentId)
    }

    override suspend fun editComment(
        postId: String,
        commentId: String,
        newText: String,
        parentId: String?
    ): Result<Unit> {
        if (auth.currentUser == null) return Result.failure(CommentException(CommentFailure.NotSignedIn))

        // A plain write: with no connection Firestore keeps it on the phone and uploads it later,
        // so a timeout here means "queued", not "lost"
        return commentCall(onTimeout = CommentFailure.EditQueued) {
            entryRef(postId, commentId, parentId)
                .update(mapOf("commentText" to newText, "editedAt" to FieldValue.serverTimestamp()))
                .await()
            Unit
        }
    }

    override suspend fun deleteComment(
        postId: String,
        commentId: String,
        parentId: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(CommentException(CommentFailure.NotSignedIn))
        val postRef = firestore.collection(FireStoreCollections.POSTS).document(postId)
        val parentRef =
            parentId?.let { postRef.collection(FireStoreCollections.COMMENTS).document(it) }
        val ref = entryRef(postId, commentId, parentId)

        // A thread can hold many replies, so this call gets a longer time limit than the others
        return commentCall(timeout = DELETE_TIMEOUT) {
            // 0. Look first. Source.SERVER: an offline phone must fail here, not read an empty cache.
            val entry = ref.get(Source.SERVER).await()
            if (!entry.exists()) return@commentCall                          // already gone: the goal is reached
            if (entry.getString("userId") != uid) throw CommentException(CommentFailure.NotAllowed)

            // 1. The likes under it go FIRST: once it is gone, nobody could find them
            commentCleanup.deleteLikes(ref)

            // 2. A top-level comment takes its replies with it, a few at a time
            if (parentId == null) commentCleanup.deleteReplies(postRef, ref)

            // 3. ONE transaction: delete it AND fix the counts, or neither
            val outcome = firestore.runTransaction<DeleteOutcome> { tx ->
                val current =
                    tx.get(ref)               // reads first, writes after: a transaction requires it
                val post = tx.get(postRef)
                val parent = parentRef?.let { tx.get(it) }

                when {
                    !current.exists() -> DeleteOutcome.AlreadyGone
                    current.getString("userId") != uid -> DeleteOutcome.NotAllowed
                    else -> {
                        tx.delete(ref)

                        // The post's comment count includes replies. This one comment or reply is one less.
                        if (post.exists()) {
                            val count = post.getLong(FireStorePostFields.COMMENT_COUNT) ?: 0L
                            tx.update(
                                postRef,
                                FireStorePostFields.COMMENT_COUNT,
                                (count - 1).coerceAtLeast(0L)
                            )
                        }
                        // A single reply also lowers its comment's reply count
                        if (parentRef != null && parent != null && parent.exists()) {
                            val replies = parent.getLong("replyCount") ?: 0L
                            tx.update(parentRef, "replyCount", (replies - 1).coerceAtLeast(0L))
                        }

                        // Whose inbox might hold a notification about this? (removed below, best effort)
                        if (parentId == null) {
                            DeleteOutcome.Deleted(post.getString("userId"), "comment_$commentId")
                        } else {
                            DeleteOutcome.Deleted(
                                current.getString("replyToUserId") ?: parent?.getString("userId"),
                                "reply_$commentId"
                            )
                        }
                    }
                }
            }.await()

            when (outcome) {
                DeleteOutcome.NotAllowed -> throw CommentException(CommentFailure.NotAllowed)
                is DeleteOutcome.Deleted -> removeNotification(
                    outcome.notifyUserId,
                    uid,
                    outcome.notificationId
                )

                DeleteOutcome.AlreadyGone -> Unit
            }
            Unit
        }
    }

    override suspend fun addReply(
        postId: String, parentId: String, text: String,
        replyToName: String?, replyToUserId: String?
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(CommentException(CommentFailure.NotSignedIn))

        val postRef = firestore.collection(FireStoreCollections.POSTS).document(postId)
        val parentRef = postRef.collection(FireStoreCollections.COMMENTS).document(parentId)
        val replyRef = parentRef.collection(FireStoreSubCollections.REPLIES)
            .document()   // the id exists BEFORE the write

        // No time limit on purpose (the same as posting a comment): with no connection, Firestore keeps the
        // batch on the phone and uploads it later, and the reply shows at once. A time limit would report
        // an error for a reply that is still going to arrive.
        return commentCall(timeout = Duration.INFINITE) {
            val me = firestore.collection(FireStoreCollections.USERS).document(uid).get().await()

            // Look first, so a deleted comment gives a clear message, not a confusing "permission denied"
            if (!parentRef.get().await()
                    .exists()
            ) throw CommentException(CommentFailure.CommentUnavailable)

            val reply = buildMap<String, Any?> {
                put("commentText", text)
                put("name", me.getString("name") ?: "Unknown User")
                put("userId", uid)
                put("postId", postId)
                put("parentId", parentId)
                put("timestamp", FieldValue.serverTimestamp())
                put("likeCount", 0)
                put("jobDescription", "")
                put("imageProfilePic", me.getString("userProfileImage"))
                // Only when answering another REPLY
                if (replyToName != null) put("replyToName", replyToName)
                if (replyToUserId != null) put("replyToUserId", replyToUserId)
            }

            // ONE atomic batch: the reply, the comment's reply count and the post's comment count.
            // increment() is applied by the server, so simultaneous replies can't overwrite each other.
            firestore.runBatch { batch ->
                batch.set(replyRef, reply)
                batch.update(parentRef, "replyCount", FieldValue.increment(1))
                batch.update(postRef, FireStorePostFields.COMMENT_COUNT, FieldValue.increment(1))
            }.await()

            replyRef.id
        }
    }

    override fun observeReplies(
        postId: String,
        parentId: String,
        limit: Int
    ): Flow<List<CommentModel>> =
        firestore.collection(FireStoreCollections.POSTS).document(postId)
            .collection(FireStoreCollections.COMMENTS).document(parentId)
            .collection(FireStoreSubCollections.REPLIES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    // ESTIMATE: a reply that is still being saved has no server time yet. Without this its
                    // time would be missing, and it would show as "20000d".
                    doc.toObject(
                        CommentModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        ?.apply { commentId = doc.id }
                }
            }


    // Best effort: the comment is already gone, so a failure here must never turn it into an error.
    private suspend fun removeNotification(
        recipientId: String?,
        actorId: String,
        notificationId: String
    ) {
        if (recipientId == null || recipientId == actorId) return    // answering yourself sends none
        try {
            firestore.collection(FireStoreCollections.USERS).document(recipientId)
                .collection(FireStoreSubCollections.NOTIFICATIONS).document(notificationId)
                .delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("CommentRepo", "No notification to remove", e)
        }
    }


    // Runs one operation with a time limit and turns every failure into our own type
    private suspend fun <T> commentCall(
        timeout: Duration = 10.seconds,
        onTimeout: CommentFailure = CommentFailure.NetworkIssue,
        block: suspend () -> T
    ): Result<T> =
        try {
            Result.success(withTimeout(timeout) { block() })
        } catch (e: TimeoutCancellationException) {      // must come before CancellationException
            Result.failure(CommentException(onTimeout, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: CommentException) {
            Result.failure(e)                            // one of ours, thrown inside the block
        } catch (e: FirebaseFirestoreException) {
            val failure = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> CommentFailure.NetworkIssue

                FirebaseFirestoreException.Code.NOT_FOUND -> CommentFailure.CommentUnavailable
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> CommentFailure.NotAllowed
                else -> CommentFailure.Unknown
            }
            Result.failure(CommentException(failure, e))
        } catch (e: Exception) {
            Result.failure(CommentException(CommentFailure.Unknown, e))
        }


    private companion object {
        // A thread with many replies is cleared in rounds, so it gets longer than a normal call
        val DELETE_TIMEOUT = 90.seconds
    }


}
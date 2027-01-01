package com.example.socialapp.feature_socialApp.feature_settings.data

import android.util.Log
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.data.repository.UserPresenceRepository
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.helper.CommentCleanup
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountException
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountDeletionRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class AccountDeletionRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val userPresenceRepository: UserPresenceRepository,
    private val commentCleanup: CommentCleanup
) : AccountDeletionRepository {

    // ═════════════════════════════════════════════════════════════════════
    // Shortcuts used by many steps
    // ═════════════════════════════════════════════════════════════════════

    private val uid: String
        get() = auth.currentUser?.uid ?: throw AccountException(AccountFailure.NotSignedIn)

    private fun userDoc(id: String) = firestore.collection(FireStoreCollections.USERS).document(id)

    // ═════════════════════════════════════════════════════════════════════
    // PART 1: Other people's view of this user
    // ═════════════════════════════════════════════════════════════════════

    // ── Step 1 ────────────────────────────────────────────────────────
    // Finds every notification, in ANY user's inbox, whose actorId is this user, and deletes it.
    // (A "collection group" query searches every subcollection named "notifications" at once.)
    override suspend fun deleteNotificationsCausedByUser() = step("notifications caused by user") {
        deleteAll(
            firestore.collectionGroup(FireStoreSubCollections.NOTIFICATIONS)
                .whereEqualTo("actorId", uid)
        )
    }

    // ── Step 2 ────────────────────────────────────────────────────────
    // Reads the people this user follows, a page at a time. Each person is cleaned up in their
    // own small transaction, and that transaction also deletes this user's "following" entry,
    // so the list shrinks. We repeat until it is empty.
    override suspend fun removeFollowing() = step("following") {
        val myId = uid
        val myFollowing = userDoc(myId).collection(FireStoreSubCollections.FOLLOWING)

        while (true) {
            val targetIds = myFollowing.limit(FOLLOW_PAGE).get(Source.SERVER)
                .awaitServer().documents.map { it.id }
            if (targetIds.isEmpty()) break

            // 10 people at a time: faster than one by one, gentle on the connection
            for (group in targetIds.chunked(PARALLEL)) {
                coroutineScope {
                    group.map { targetId -> async { unfollowOne(myId, targetId) } }.awaitAll()
                }
            }
        }
    }

    // Removes this user from ONE person's followers, lowers that person's count, and
    // deletes this user's own "following" entry. All three happen together or not at all.
    private suspend fun unfollowOne(myId: String, targetId: String) {
        val myEntry = userDoc(myId).collection(FireStoreSubCollections.FOLLOWING).document(targetId)
        val theirEntry =
            userDoc(targetId).collection(FireStoreSubCollections.FOLLOWERS).document(myId)
        val targetRef = userDoc(targetId)

        withServerTimeout {
            firestore.runTransaction { tx ->
                // A transaction must do ALL its reads before ANY write
                val theirEntrySnap = tx.get(theirEntry)
                val targetSnap = tx.get(targetRef)

                // Lower the count only if the follower entry really exists. This is what makes a
                // retry safe: a second run finds no entry, so it can't lower the count twice.
                if (theirEntrySnap.exists()) {
                    tx.delete(theirEntry)
                    val count = targetSnap.getLong("followersSize") ?: 0L
                    // The person may have deleted their account (no document): skip the count
                    if (targetSnap.exists() && count > 0) {
                        tx.update(targetRef, "followersSize", FieldValue.increment(-1))
                    }
                }
                tx.delete(myEntry)
                null
            }.await()
        }
    }

    // ── Step 3 ────────────────────────────────────────────────────────
    // For each follower, in one batch, delete their "following" entry that points at this user
    // and this user's own follower entry. No counter is touched: this user's document is going away.
    override suspend fun removeFollowers() = step("followers") {
        val myId = uid
        val myFollowers = userDoc(myId).collection(FireStoreSubCollections.FOLLOWERS)

        while (true) {
            val entries =
                myFollowers.limit(PAIRS_PER_BATCH).get(Source.SERVER).awaitServer().documents
            if (entries.isEmpty()) break

            val batch = firestore.batch()
            entries.forEach { entry ->
                batch.delete(entry.reference)   // my follower entry
                batch.delete(
                    userDoc(entry.id).collection(FireStoreSubCollections.FOLLOWING).document(myId)
                )
            }
            batch.commit().awaitServer()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // PART 2: The user's content (posts, comments, likes)
    // ═════════════════════════════════════════════════════════════════════

    // ── Step 4 ────────────────────────────────────────────────────────
    // For each of the user's posts: delete what hangs under it, THEN the post itself.
    // Firestore does not delete a document's subcollections when the document goes. If we deleted
    // the post first and then failed, the leftovers could never be found again.
    // This way a failed run leaves the post in place, and the retry finds it and finishes.
    override suspend fun deleteOwnPosts(): Unit = step("own posts") {
        val posts = firestore.collection(FireStoreCollections.POSTS)
        while (true) {
            val myPosts = posts.whereEqualTo("userId", uid).limit(POST_PAGE)
                .get(Source.SERVER).awaitServer().documents
            if (myPosts.isEmpty()) break

            for (post in myPosts) {
                // Children first, then the post: a failed run leaves the post in place, and the retry finds it again.
                // purgeComments removes every comment, its replies, and every like under all of them.
                withServerTimeout(LONG_LIMIT) { commentCleanup.purgeComments(post.reference) }
                deleteAll(
                    post.reference.collection(FireStoreSubCollections.LIKES),
                    SMALL_BATCH
                )   // likes on the post
                post.reference.delete().awaitServer()
            }
        }
    }

    // ── Step 5 ────────────────────────────────────────────────────────
    // "Comments and replies": my replies first, then my comments, each with its thread.
// Every step lowers the counts together with the delete, so a failure halfway leaves them right.
    override suspend fun deleteOwnComments(): Unit = step("own comments and replies") {
        val me = uid

        // A. My REPLIES, wherever they are (a collection-group query searches every "replies" collection at once)
        val myReplies =
            firestore.collectionGroup(FireStoreSubCollections.REPLIES).whereEqualTo("userId", me)
        while (true) {
            val page = myReplies.limit(ENTRY_PAGE).get(Source.SERVER).awaitServer().documents
            if (page.isEmpty()) break
            for (reply in page) {
                withServerTimeout(LONG_LIMIT) {
                    commentCleanup.deleteLikes(reply.reference)      // the likes under it first
                    commentCleanup.removeEntry(reply.reference)      // then it, with the counts, in one transaction
                }
            }
        }

        // B. My COMMENTS. Each one takes its replies, and every like under all of them, with it.
        val myComments =
            firestore.collectionGroup(FireStoreCollections.COMMENTS).whereEqualTo("userId", me)
        while (true) {
            val page = myComments.limit(ENTRY_PAGE).get(Source.SERVER).awaitServer().documents
            if (page.isEmpty()) break
            for (comment in page) {
                withServerTimeout(LONG_LIMIT) {
                    val postRef = comment.reference.parent.parent     // posts/{postId}
                    commentCleanup.deleteLikes(comment.reference)
                    if (postRef != null) commentCleanup.deleteReplies(postRef, comment.reference)
                    commentCleanup.removeEntry(comment.reference)
                }
            }
        }
    }


    // ── Step 6 ────────────────────────────────────────────────────────
    // Finds the user's likes on any post. Only likes made after we added the "userId" field can be
    // found. Older ones stay, as agreed.
    override suspend fun deleteOwnLikes() = step("own likes") {
        val query = firestore.collectionGroup(FireStoreSubCollections.LIKES)
            .whereEqualTo("userId", uid)

        while (true) {
            val likes = query.limit(LIKE_PAGE).get(Source.SERVER).awaitServer().documents
            if (likes.isEmpty()) break

            // Each like belongs to a different post, so these transactions never touch the same post
            for (group in likes.chunked(PARALLEL)) {
                coroutineScope {
                    group.map { like -> async { removeLike(like.reference) } }.awaitAll()
                }
            }
        }
    }

    // Deletes one like and lowers the post's likeCount, together. The count only drops if the
    // like still exists when the transaction runs, so a retry can't lower it twice.
    private suspend fun removeLike(likeRef: DocumentReference) {
        val postRef = likeRef.parent.parent    // posts/{postId}
        withServerTimeout {
            firestore.runTransaction { tx ->
                val like = tx.get(likeRef)
                val post = postRef?.let { tx.get(it) }
                if (like.exists()) {
                    tx.delete(likeRef)
                    if (postRef != null && post != null && post.exists()) {
                        val current = post.getLong(FireStorePostFields.LIKE_COUNT) ?: 0L
                        tx.update(
                            postRef,
                            FireStorePostFields.LIKE_COUNT,
                            (current - 1).coerceAtLeast(0L)
                        )
                    }
                }
                null
            }.await()
        }
    }

    // ═════════════════════════════════════════════════════════════════════
    // PART 3: Conversations
    // ═════════════════════════════════════════════════════════════════════

    // ── Step 7 ────────────────────────────────────────────────────────
    // For every conversation this user is in, look at the OTHER person:
    //  - still has an account: keep the conversation (their history stays), and just remove this
    //    user's unread counter. The chat list shows this user as "Deleted user".
    //  - account already gone: nobody is left to read it, so delete the whole conversation.
    override suspend fun deleteConversations() = step("conversations") {
        val myId = uid
        val mine = firestore.collection(FireStoreCollections.CONVERSATION)
            .whereArrayContains("participantIds", myId)
            .get(Source.SERVER).awaitServer().documents

        for (conversation in mine) {
            val participants = (conversation.get("participantIds") as? List<*>)
                .orEmpty().filterIsInstance<String>()
            val otherId = participants.firstOrNull { it != myId }
            val otherStillExists = otherId != null &&
                    userDoc(otherId).get(Source.SERVER).awaitServer().exists()

            if (otherStillExists) {
                conversation.reference
                    .update(FieldPath.of("unreadCounts", myId), FieldValue.delete())
                    .awaitServer()
            } else {
                deleteConversation(conversation.reference)
            }
        }
    }

    // Three levels deep, children first: each message's reactions, then the messages, then the conversation.
    // A failure midway leaves the conversation in place, so a retry finds it and carries on.
    private suspend fun deleteConversation(conversation: DocumentReference) {
        val messages = conversation.collection(FireStoreSubCollections.MESSAGES)
        while (true) {
            val page = messages.limit(MESSAGE_PAGE).get(Source.SERVER).awaitServer().documents
            if (page.isEmpty()) break

            for (group in page.chunked(PARALLEL)) {
                coroutineScope {
                    group.map { message ->
                        async {
                            deleteAll(
                                message.reference.collection(FireStoreSubCollections.REACTIONS),
                                SMALL_BATCH
                            )
                        }
                    }.awaitAll()
                }
            }
            val batch = firestore.batch()
            page.forEach { batch.delete(it.reference) }
            batch.commit().awaitServer()
        }
        conversation.delete().awaitServer()
    }

    // ═════════════════════════════════════════════════════════════════════
    // PART 4: The user's own data (last, because it holds the pieces the others rely on)
    // ═════════════════════════════════════════════════════════════════════

    // ── Step 8 ────────────────────────────────────────────────────────
    // The user's own notification inbox and settings. Follows were already cleaned in steps 2 and 3.
    override suspend fun deleteOwnData() = step("own data") {
        val me = userDoc(uid)
        deleteAll(me.collection(FireStoreSubCollections.NOTIFICATIONS))
        deleteAll(me.collection(FireStoreSubCollections.SETTINGS))
        deleteAll(me.collection(FireStoreSubCollections.BLOCKED))
    }

    // ── Step 9 ────────────────────────────────────────────────────────
    // Every report stores the sender's userId, so one query finds them all.
    // It filters on a single field, so Firestore needs no extra index.
    override suspend fun deleteReports() = step("reports") {
        deleteAll(
            firestore.collection(FireStoreCollections.REPORTS)
                .whereEqualTo("userId", uid)
        )
        deleteAll(
            firestore.collection(FireStoreCollections.USER_REPORTS)
                .whereEqualTo("reporterId", uid)
        )
    }

    // ── Step 10 ───────────────────────────────────────────────────────
    // Realtime Database presence node. Offline this would wait forever, so it gets the usual time limit.
    override suspend fun deletePresence() = step("presence") {
        withServerTimeout { userPresenceRepository.deletePresence() }
    }

    // ── Step 11 ───────────────────────────────────────────────────────
    // The profile document. Its subcollections are all empty by now.
    // (The Firebase login itself is step 12, in AccountRepositoryImpl.deleteAuthAccount.)
    override suspend fun deleteProfile(): Unit = step("profile") {
        userDoc(uid).delete().awaitServer()
    }

    // ═════════════════════════════════════════════════════════════════════
    // GENERIC TOOLS: used by several steps above
    // ═════════════════════════════════════════════════════════════════════

    // Deletes everything a query matches, in batches under Firestore's 500-write limit.
    // Source.SERVER matters: an offline phone must FAIL here, not read an empty cache and
    // wrongly decide there is nothing left to delete.
    private suspend fun deleteAll(query: Query, batchSize: Long = BATCH_SIZE) {
        while (true) {
            val docs = query.limit(batchSize).get(Source.SERVER).awaitServer().documents
            if (docs.isEmpty()) return
            val batch = firestore.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().awaitServer()
        }
    }

    // Runs a Firestore call with a time limit. A timeout becomes a NetworkIssue.
    // (Caught here, so it can't be mistaken for a cancelled coroutine.)
    private suspend fun <T> withServerTimeout(
        limit: Duration = 20.seconds,
        block: suspend () -> T
    ): T =
        try {
            withTimeout(limit) { block() }
        } catch (e: TimeoutCancellationException) {
            throw AccountException(AccountFailure.NetworkIssue, e)
        }

    private suspend fun <T> Task<T>.awaitServer(): T = withServerTimeout { await() }

    // Wraps one whole step: logs the failure with its name and turns any error into an AccountException.
    // The log is how you find a missing index: its message contains a link that creates it.
    private suspend fun <T> step(name: String, block: suspend () -> T): T =
        try {
            block()
        } catch (e: AccountException) {
            Log.e(TAG, "Deletion step '$name' failed: ${e.failure}", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.e(TAG, "Deletion step '$name' failed: ${e.code} ${e.message}", e)
            val failure = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> AccountFailure.NetworkIssue

                else -> AccountFailure.Unknown
            }
            throw AccountException(failure, e)
        } catch (e: Exception) {
            Log.e(TAG, "Deletion step '$name' failed", e)
            throw AccountException(AccountFailure.Unknown, e)
        }

    // ═════════════════════════════════════════════════════════════════════
    // CONSTANTS
    // ═════════════════════════════════════════════════════════════════════

    private companion object {
        const val TAG = "AccountDeletion"

        // How many documents one batch deletes. Firestore allows 500 writes per batch.
        const val BATCH_SIZE = 400L        // one delete each, under the 500-write limit
        const val PAIRS_PER_BATCH = 200L   // two deletes each = 400 writes

        // How many items to read per round
        const val FOLLOW_PAGE = 50L
        const val POST_PAGE = 20L
        const val LIKE_PAGE = 50L
        const val MESSAGE_PAGE = 100L

        // How many items to process at the same time
        const val PARALLEL = 10


        const val SMALL_BATCH = 15L

        const val ENTRY_PAGE = 20L          // comments or replies read per round
        val LONG_LIMIT = 120.seconds        // for a call that clears a whole thread in rounds
    }
}
package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.helper

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

// CommentCleanup.kt
// Knows how to tidy up comments, replies and the likes under them. Used by BOTH the in-app "delete comment"
// and "Delete account", so the rules for it exist once.
//
// It sets no time limit of its own. A timeout must become the caller's own error type, not a bare
// cancellation, so each caller wraps these calls in its own limit.
@Singleton
class CommentCleanup @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    // Deletes every like under ONE comment or reply, a few at a time.
    // Firestore doesn't delete a document's subcollections by itself, and once the document is gone
    // nobody could find its likes again, so they always go FIRST.
    suspend fun deleteLikes(ref: DocumentReference) {
        val likes = ref.collection(FireStoreSubCollections.LIKES)
        while (true) {
            // Source.SERVER: an offline phone must fail here, not read an empty cache
            val page = likes.limit(LIKE_BATCH).get(Source.SERVER).await().documents
            if (page.isEmpty()) return
            val batch = firestore.batch()
            page.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    // Removes every reply under a comment, with its likes, a few at a time. COUNTED: each round also
    // lowers the comment's reply count and the post's comment count, in the same transaction.
    // A failure halfway leaves the counts right, and the next attempt carries on from what is left.
    suspend fun deleteReplies(postRef: DocumentReference, commentRef: DocumentReference) {
        val replies = commentRef.collection(FireStoreSubCollections.REPLIES)
        while (true) {
            val page = replies.limit(REPLY_BATCH).get(Source.SERVER).await().documents
            if (page.isEmpty()) return

            page.forEach { deleteLikes(it.reference) }

            firestore.runTransaction { tx ->
                val post = tx.get(postRef)                 // all reads before any write
                val comment = tx.get(commentRef)
                // Only the replies that STILL exist are counted, so a retry can't lower a count twice
                val present = page.map { it.reference }.filter { tx.get(it).exists() }
                if (present.isEmpty()) return@runTransaction null

                present.forEach { tx.delete(it) }
                val removed = present.size.toLong()
                if (post.exists()) {
                    val count = post.getLong(FireStorePostFields.COMMENT_COUNT) ?: 0L
                    tx.update(postRef, FireStorePostFields.COMMENT_COUNT, (count - removed).coerceAtLeast(0L))
                }
                if (comment.exists()) {
                    val count = comment.getLong("replyCount") ?: 0L
                    tx.update(commentRef, "replyCount", (count - removed).coerceAtLeast(0L))
                }
                null
            }.await()
        }
    }

    // Deletes ONE comment or reply and fixes the counts, in one transaction. Its likes must already be gone.
    suspend fun removeEntry(ref: DocumentReference) {
        // A reply lives at posts/p/comment/c/replies/r, a comment at posts/p/comment/c
        val isReply = ref.parent.id == FireStoreSubCollections.REPLIES
        val commentRef = if (isReply) ref.parent.parent else null     // the comment a reply sits under
        val postRef = (commentRef ?: ref).parent.parent               // posts/p

        firestore.runTransaction { tx ->
            val entry = tx.get(ref)                                    // all reads before any write
            val comment = commentRef?.let { tx.get(it) }
            val post = postRef?.let { tx.get(it) }
            if (!entry.exists()) return@runTransaction null            // already gone: never lower a count twice

            tx.delete(ref)
            // The post's comment count includes replies: either kind is one less
            if (postRef != null && post != null && post.exists()) {
                val count = post.getLong(FireStorePostFields.COMMENT_COUNT) ?: 0L
                tx.update(postRef, FireStorePostFields.COMMENT_COUNT, (count - 1).coerceAtLeast(0L))
            }
            // A reply also lowers its comment's reply count
            if (commentRef != null && comment != null && comment.exists()) {
                val replies = comment.getLong("replyCount") ?: 0L
                tx.update(commentRef, "replyCount", (replies - 1).coerceAtLeast(0L))
            }
            null
        }.await()
    }

    // For DELETING A WHOLE POST: removes every comment under it, with their replies and every like.
    // No counters are touched, because the post itself is about to go.
    // (The post-management step calls this from the Delete button.)
    suspend fun purgeComments(postRef: DocumentReference) {
        val comments = postRef.collection(FireStoreCollections.COMMENTS)
        while (true) {
            val page = comments.limit(COMMENT_PAGE).get(Source.SERVER).await().documents
            if (page.isEmpty()) return

            for (comment in page) {
                purgeReplies(comment.reference)
                deleteLikes(comment.reference)
                comment.reference.delete().await()
            }
        }
    }

    private suspend fun purgeReplies(commentRef: DocumentReference) {
        val replies = commentRef.collection(FireStoreSubCollections.REPLIES)
        while (true) {
            val page = replies.limit(REPLY_BATCH).get(Source.SERVER).await().documents
            if (page.isEmpty()) return

            page.forEach { deleteLikes(it.reference) }
            val batch = firestore.batch()
            page.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private companion object {
        // Small, because the security rules do a lookup for each document in a batch, and one request
        // may do about 20. A like under a reply can need up to 3 lookups, a reply up to 2.
        const val LIKE_BATCH = 6L
        const val REPLY_BATCH = 8L
        const val COMMENT_PAGE = 10L
    }
}
package com.example.socialapp.feature_socialApp.feature_homeFragment.data.repository

import android.util.Log
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.helper.CommentCleanup
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.PostFailure
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.CurrentUserProfile
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostLiveUpdate
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model.PostUpdate
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds


private const val PAGE_SIZE = 10
private val DELETE_POST_TIMEOUT = 120.seconds

class HomeFeedRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val commentCleanup: CommentCleanup
) : HomeFeedRepository {
    private var lastDocument: DocumentSnapshot? = null
    private var hasMorePosts = true


    // This fetches the real time value of the user upload image
    override fun getCurrentUserProfile(): Flow<CurrentUserProfile> {
        val uid = auth.currentUser?.uid ?: return flowOf(CurrentUserProfile(null, null))
        return firestore.collection(FireStoreCollections.USERS).document(uid)
            .snapshots()
            .map { CurrentUserProfile(it.getString("name"), it.getString("userProfileImage"), uid) }
            .catch { emit(CurrentUserProfile(null, null, uid)) }
    }

    override suspend fun getPostFromLink(postId: String) {
        try {
            val snapShot =
                firestore.collection(FireStoreCollections.POSTS).document(postId).get().await()

            if (!snapShot.exists()) {
                throw GetPostFromLinkException(GetPostFromLinkError.PostNotAvailable)
            }
        } catch (e: FirebaseFirestoreException) {
            val error = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    GetPostFromLinkError.NetworkIssue

                else -> GetPostFromLinkError.Unknown
            }
            throw GetPostFromLinkException(error)
        }
    }

    //read using pagination
    override suspend fun getPost(): List<Post> {

        if (!hasMorePosts) {
            return emptyList()
        }

        // Initiate a query
        var query = firestore.collection(FireStoreCollections.POSTS)
            .orderBy(
                FireStorePostFields.TIME_STAMP,
                Query.Direction.DESCENDING
            )

        val cursor = lastDocument

        // Is there a last document
        // The last document decide whether to start from page 1 or page 2+
        if (cursor != null) {
            query = query.startAfter(cursor)
        }

        // whichever the case fetch document and convert to post object
        val querySnapshot = query.limit(PAGE_SIZE.toLong()).get().await()
        val documents = querySnapshot.documents

        if (documents.size < PAGE_SIZE) {
            hasMorePosts = false
        }

        val listPost = documents.map { documentSnapshot ->
            documentSnapshot.toObject(Post::class.java)!!.apply {
                documentId = documentSnapshot.id
            }
        }

        if (documents.isNotEmpty()) {
            lastDocument = documents.last()
        }

        // "liked" is now per user: check this user's like documents for this page
        val likedIds = getLikedPostIds(listPost.map { it.documentId })
        return listPost.map { it.copy(liked = it.documentId in likedIds) }
    }

    // This function resets the pagination state.
    // The last document is cleared and pagination can start
    // again from the beginning of the feed.

    override fun resetPagination() {
        lastDocument = null
        hasMorePosts = true

    }

    //This is query fireStore for document list when a change(editing, deleting) in the list occurs
    // we get the current document list when the change happened
    // we converts each documents in the list to Post objet and also obtained their document.Id


    // Listen to changes in the posts collection.
    // Whenever a document is added, modified, or removed,
    // Firestore emits the current snapshot of the collection.
    // Each DocumentSnapshot is converted into a Post object,
    // and the Firestore document ID is assigned to the Post object
    // because it is needed for operations like update and delete.


    // write
    override suspend fun likePost(postId: String): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))

        val postRef = firestore.collection(FireStoreCollections.POSTS).document(postId)
        val likeRef = postRef.collection(FireStoreSubCollections.LIKES).document(uid)

        return try {
            val nowLiked = withTimeout(10.seconds) {
                firestore.runTransaction { tx ->
                    if (tx.get(likeRef).exists()) {
                        tx.delete(likeRef)
                        tx.update(postRef, FireStorePostFields.LIKE_COUNT, FieldValue.increment(-1))
                        false
                    } else {
                        tx.set(
                            likeRef,
                            mapOf("userId" to uid, "likedAt" to FieldValue.serverTimestamp())
                        )
                        tx.update(postRef, FireStorePostFields.LIKE_COUNT, FieldValue.increment(1))
                        true
                    }
                }.await()
            }
            Result.success(nowLiked)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        val uid =
            auth.currentUser?.uid ?: return Result.failure(PostException(PostFailure.NotSignedIn))
        val postRef = firestore.collection(FireStoreCollections.POSTS).document(postId)

        return postCall(timeout = DELETE_POST_TIMEOUT) {
            // 0. Look first. Source.SERVER: an offline phone must fail here, not read an empty cache.
            val post = postRef.get(Source.SERVER).await()
            if (!post.exists()) return@postCall                              // already gone: the goal is reached
            if (post.getString("userId") != uid) throw PostException(PostFailure.NotAllowed)

            // Children first, the post last: a failed run leaves the post in place, and the retry finds it again.
            // (Deleting the post first would strand the rest: the rules look the post up to allow those deletes.)
            commentCleanup.purgeComments(postRef)                            // comments, replies, and every like under them
            commentCleanup.deleteLikes(postRef)                              // the likes on the post itself
            removeInboxNotifications(
                uid,
                postId
            )                            // my own notifications about it (best effort)
            commentCleanup.purgeComments(postRef)                            // once more: catches a comment that arrived meanwhile
            postRef.delete().await()
            Unit
        }
    }


    override suspend fun editPost(postId: String, newText: String): Result<Unit> {
        if (auth.currentUser == null) return Result.failure(PostException(PostFailure.NotSignedIn))

        // A plain write: with no connection Firestore keeps it on the phone and uploads it later,
        // so a timeout here means "queued", not "lost"
        return postCall(onTimeout = PostFailure.EditQueued) {
            firestore.collection(FireStoreCollections.POSTS).document(postId)
                .update(
                    mapOf(
                        FireStorePostFields.CONTENT to newText,
                        FireStorePostFields.EDITED_AT to FieldValue.serverTimestamp()
                    )
                ).await()
            Unit
        }
    }

    // The notifications in MY inbox about this post ("X liked your post", "X commented..."). Best effort:
// the post is the goal, so a failure here must never turn into an error.
// (Reply notifications sent to OTHER people stay: only their creator can delete those.)
    private suspend fun removeInboxNotifications(uid: String, postId: String) {
        try {
            val inbox = firestore.collection(FireStoreCollections.USERS).document(uid)
                .collection(FireStoreSubCollections.NOTIFICATIONS)
                .whereEqualTo("postId", postId)
            while (true) {
                val page = inbox.limit(200).get(Source.SERVER).await().documents
                if (page.isEmpty()) return
                val batch = firestore.batch()
                page.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("HomeFeedRepo", "Notifications about the post not removed", e)
        }
    }


    override suspend fun followPost(targetUserId: String): Boolean {
        val currentUserId = auth.currentUser?.uid ?: return false

        val currentUserRef =
            firestore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(targetUserId)

        val targetUserRef = firestore.collection(FireStoreCollections.USERS).document(targetUserId)
            .collection(FireStoreSubCollections.FOLLOWERS).document(currentUserId)

        val targetUserDoc = firestore.collection(FireStoreCollections.USERS).document(targetUserId)

        return firestore.runTransaction { tx ->
            if (tx.get(currentUserRef).exists()) {
                return@runTransaction false          // already following, nothing written
            }
            tx.set(currentUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
            tx.set(targetUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
            tx.update(targetUserDoc, mapOf("followersSize" to FieldValue.increment(1)))
            true                                      // a real new follow
        }.await()
    }


    override fun getFollowingUserIds(): Flow<Set<String>> {
        val uid = auth.currentUser?.uid ?: return emptyFlow()    // not signed in: nothing to watch

        return firestore.collection(FireStoreCollections.USERS).document(uid)
            .collection(FireStoreSubCollections.FOLLOWING)
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            // A failed listener must never crash the app. The buttons keep their last known state.
            .catch { error -> Log.w("HomeFeedRepo", "Follow list listener stopped", error) }
    }

    override suspend fun unFollowPost(targetUserId: String) {
        val currentUserId = auth.currentUser?.uid
        currentUserId?.let { it ->
            val currentFollowingRef =
                firestore.collection(FireStoreCollections.USERS).document(it).collection(
                    FireStoreSubCollections.FOLLOWING
                ).document(targetUserId)

            val targetFollowerRef =
                firestore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                    FireStoreSubCollections.FOLLOWERS
                ).document(it)

            val targetUserDoc =
                firestore.collection(FireStoreCollections.USERS).document(targetUserId)




            firestore.runBatch { writeBatch ->
                writeBatch.delete(currentFollowingRef)
                writeBatch.delete(targetFollowerRef)
                writeBatch.update(
                    targetUserDoc, mapOf("followersSize" to FieldValue.increment(-1))
                )
            }.await()


        }

    }

    // HomeFeedRepositoryImpl: add
    override fun observePostUpdates(postIds: List<String>): Flow<PostLiveUpdate> {

        if (postIds.isEmpty()) return emptyFlow()

        return firestore.collection(FireStoreCollections.POSTS)
            // "the posts whose IDs are in this list": one listener for the whole page
            .whereIn(FieldPath.documentId(), postIds) // Give me documents whose id are in postIds
            .snapshots() // attaching a listener
            .map { snapshot ->
                // documentChanges lists only what is new since the last snapshot. The FIRST snapshot
                // reports every post as ADDED, which also refreshes numbers that went stale between
                // loading the page and attaching the listener.
                val changes = snapshot.documentChanges
                PostLiveUpdate(
                    changed = changes.filter { it.type != DocumentChange.Type.REMOVED }
                        .map { it.document.toPostUpdate() },
                    removedIds = changes.filter { it.type == DocumentChange.Type.REMOVED }
                        .map { it.document.id }
                )
                //What happened above was that documents that were not removed was converted to a PostUpdate object
            }
            // A dead listener must never break the feed: log it and stop
            .catch { error -> Log.w("HomeFeedRepo", "Live post updates stopped", error) }
    }


    // You're converting data from one representation (DocumentSnapshot) into another representation (PostUpdate).
    private fun DocumentSnapshot.toPostUpdate() = PostUpdate(
        postId = id,
        // coerceAtLeast: even a corrupt negative number in the database is shown as 0
        likeCount = (getLong(FireStorePostFields.LIKE_COUNT) ?: 0L).toInt().coerceAtLeast(0),
        commentCount = (getLong(FireStorePostFields.COMMENT_COUNT) ?: 0L).toInt().coerceAtLeast(0),
        content = getString(FireStorePostFields.CONTENT).orEmpty(),
        editedAt = getTimestamp(FireStorePostFields.EDITED_AT)
    )


    private suspend fun getLikedPostIds(postIds: List<String>): Set<String> {
        val uid = auth.currentUser?.uid ?: return emptySet()
        if (postIds.isEmpty()) return emptySet()

        return try {
            coroutineScope {
                postIds.map { id ->
                    async {
                        val exists = firestore.collection(FireStoreCollections.POSTS).document(id)
                            .collection(FireStoreSubCollections.LIKES).document(uid)
                            .get().await().exists()
                        id.takeIf { exists }
                    }
                }.awaitAll().filterNotNull().toSet()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptySet()   // posts already loaded fine; don't fail the whole page over hearts
        }
    }

    // Runs one post operation with a time limit and turns every failure into our own type
    private suspend fun <T> postCall(
        timeout: Duration = 10.seconds,
        onTimeout: PostFailure = PostFailure.NetworkIssue,
        block: suspend () -> T
    ): Result<T> =
        try {
            Result.success(withTimeout(timeout) { block() })
        } catch (e: TimeoutCancellationException) {      // must come before CancellationException
            Result.failure(PostException(onTimeout, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: PostException) {
            Result.failure(e)                            // one of ours, thrown inside the block
        } catch (e: FirebaseFirestoreException) {
            val failure = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> PostFailure.NetworkIssue

                FirebaseFirestoreException.Code.NOT_FOUND -> PostFailure.PostUnavailable
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> PostFailure.NotAllowed
                else -> PostFailure.Unknown
            }
            Result.failure(PostException(failure, e))
        } catch (e: Exception) {
            Result.failure(PostException(PostFailure.Unknown, e))
        }
}
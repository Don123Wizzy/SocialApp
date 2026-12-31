package com.example.socialapp.feature_socialApp.feature_other_user_profile.data.respository

import com.example.socialapp.data.Post
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentModel
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.error.OtherUserProfileError
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.error.OtherUserProfileException
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class OtherUserProfileRepositoryImpl @Inject constructor(
    val fireStore: FirebaseFirestore,
    val auth: FirebaseAuth
) : OtherUserProfileRepository {

    private val currentUserId: String
        get() = auth.currentUser?.uid
            ?: throw Exception()

    override suspend fun getPost(otherUserId: String): List<Post> {
        val posts = fireStore.collection(FireStoreCollections.POSTS)
            .whereEqualTo("userId", otherUserId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get().await()
            .mapNotNull { doc ->
                // The id is the document's name, not a field inside it.
                // Without it a post can't be liked, opened or shared.
                doc.toObject(Post::class.java)?.apply { documentId = doc.id }
            }

        val likedIds = getLikedPostIds(posts.map { it.documentId })
        return posts.map { it.copy(liked = it.documentId in likedIds) }
    }

    // Which of these posts has the signed-in user liked? The same check Home uses.
    private suspend fun getLikedPostIds(postIds: List<String>): Set<String> {
        val uid = auth.currentUser?.uid ?: return emptySet()
        if (postIds.isEmpty()) return emptySet()

        return try {
            coroutineScope {
                postIds.map { id ->
                    async {
                        val exists = fireStore.collection(FireStoreCollections.POSTS).document(id)
                            .collection(FireStoreSubCollections.LIKES).document(uid)
                            .get().await().exists()
                        id.takeIf { exists }
                    }
                }.awaitAll().filterNotNull().toSet()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptySet()      // the posts loaded fine; don't fail the page over hearts
        }
    }

    override fun getMetaData(otherId: String): Flow<Users> {
        return try {
            fireStore.collection(FireStoreCollections.USERS).document(otherId)
                .snapshots().map { documentSnapshot ->
                    documentSnapshot.toObject(Users::class.java)!!
                }
        } catch (e: Exception) {
            throw e
        }
    }

    override suspend fun getComment(otherUserId: String): List<CommentModel> {
        return try {

            val snapShot = fireStore.collectionGroup(FireStoreCollections.COMMENTS)
                .whereEqualTo("userId", otherUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .await()


            val comments = snapShot.mapNotNull { doc ->
                // A comment that was deleted but still has replies is a blank placeholder. It isn't theirs to show.
                if (doc.getTimestamp("deletedAt") != null) null
                else doc.toObject(CommentModel::class.java).apply { commentId = doc.id }
            }
            comments
        } catch (e: Exception) {
            throw e
        }

    }

    override fun getFollowingIds(): Flow<Set<String>> {
        return fireStore.collection(FireStoreCollections.USERS).document(currentUserId).collection(
            FireStoreSubCollections.FOLLOWING
        ).snapshots().map { queryDocumentSnapshots ->
            queryDocumentSnapshots.documents.map { documentSnapshot ->
                documentSnapshot.id
            }.toSet()
        }
    }

    override suspend fun follow(otherUserId: String):Boolean {
        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(otherUserId)

        val otherUserRef = fireStore.collection(FireStoreCollections.USERS).document(otherUserId)
            .collection(FireStoreSubCollections.FOLLOWERS).document(currentUserId)

        val otherUserDoc = fireStore.collection(FireStoreCollections.USERS).document(otherUserId)

        try {
            return withTimeout(10.seconds) {
                fireStore.runTransaction { tx ->
                    if (tx.get(currentUserRef).exists()) {
                        return@runTransaction false      // already following, nothing written
                    }
                    tx.set(currentUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
                    tx.set(otherUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
                    tx.update(otherUserDoc, mapOf("followersSize" to FieldValue.increment(1)))
                    true                                  // a real new follow
                }.await()
            }
        } catch (e: TimeoutCancellationException) {
            throw OtherUserProfileException(OtherUserProfileError.NetworkIssue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.UNKNOWN -> {
                    throw OtherUserProfileException(OtherUserProfileError.NetworkIssue)
                }

                else -> {
                    throw OtherUserProfileException(OtherUserProfileError.SomethingWentWrong)
                }

            }
        } catch (e: Exception) {
            throw OtherUserProfileException(OtherUserProfileError.Unknown)
        }


    }

    override suspend fun unFollow(otherUserId: String) {
        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(otherUserId)

        val otherUserRef = fireStore.collection(FireStoreCollections.USERS).document(otherUserId)
            .collection(FireStoreSubCollections.FOLLOWERS).document(currentUserId)

        val otherUserDoc = fireStore.collection(FireStoreCollections.USERS).document(otherUserId)


        try {
            withTimeout(10.seconds) {
                fireStore.runTransaction { tx ->

                    if (!tx.get(currentUserRef).exists()) {
                        return@runTransaction null
                    }
                    tx.delete(
                        currentUserRef
                    )

                    tx.delete(
                        otherUserRef
                    )

                    tx.update(
                        otherUserDoc,
                        mapOf("followersSize" to FieldValue.increment(-1))
                    )
                    null


                }.await()

            }

        } catch (e: TimeoutCancellationException) {
            throw OtherUserProfileException(OtherUserProfileError.NetworkIssue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.UNKNOWN -> {
                    throw OtherUserProfileException(OtherUserProfileError.NetworkIssue)
                }

                else -> {
                    throw OtherUserProfileException(OtherUserProfileError.SomethingWentWrong)
                }

            }
        } catch (e: Exception) {
            throw OtherUserProfileException(OtherUserProfileError.Unknown)
        }


    }
}
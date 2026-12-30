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

        return try {
            fireStore.collection(FireStoreCollections.POSTS)
                .whereEqualTo("userId", otherUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get().await().mapNotNull { documents ->
                    documents.toObject(Post::class.java)
                }

        } catch (e: Exception) {
            throw e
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
                if (doc.getTimestamp("deletedAt") != null) null else doc.toObject(CommentModel::class.java)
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
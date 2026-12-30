package com.example.socialapp.feature_socialApp.feature_discover_users.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryError
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.error.DiscoveryUserException
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.model.DiscoverUser
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository.DiscoverUserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class DiscoverUserRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val fireStore: FirebaseFirestore
) : DiscoverUserRepository {
    private val currentUserId: String
        get() = auth.currentUser?.uid
            ?: throw DiscoveryUserException(DiscoveryError.UnidentifiedUser)

    private suspend fun getFollowingIds(): Set<String> {
        return fireStore.collection(FireStoreCollections.USERS).document(currentUserId)
            .collection(FireStoreSubCollections.FOLLOWING).get().await().documents.map {
                it.id
            }.toSet()
    }

    override suspend fun followUser(targetUserId: String) : Boolean {
        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(targetUserId)

        val targetUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                FireStoreSubCollections.FOLLOWERS
            ).document(currentUserId)

        val targetUserDoc = fireStore.collection(FireStoreCollections.USERS).document(targetUserId)

        try {
            return withTimeout(10.seconds) {
                fireStore.runTransaction { tx ->
                    if (tx.get(currentUserRef).exists()) {
                        return@runTransaction false      // already following, nothing written
                    }
                    tx.set(currentUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
                    tx.set(targetUserRef, mapOf("followedAt" to FieldValue.serverTimestamp()))
                    tx.update(targetUserDoc, mapOf("followersSize" to FieldValue.increment(1)))
                    true                                  // a real new follow
                }.await()
            }
        } catch (e: TimeoutCancellationException) {
            throw DiscoveryUserException(DiscoveryError.NetworkIssue)

        } catch (e: CancellationException) {
            throw e

        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    throw DiscoveryUserException(DiscoveryError.NetworkIssue)
                }

                else -> {
                    throw DiscoveryUserException(DiscoveryError.Unknown)
                }
            }
        } catch (e: Exception) {
            throw DiscoveryUserException(DiscoveryError.Unknown)
        }


    }

    override suspend fun unFollowUser(targetUserId: String) {
        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(targetUserId)

        val targetUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                FireStoreSubCollections.FOLLOWERS
            ).document(currentUserId)

        val targetUserDoc = fireStore.collection(FireStoreCollections.USERS).document(targetUserId)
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
                        targetUserRef
                    )

                    tx.update(
                        targetUserDoc,
                        mapOf("followersSize" to FieldValue.increment(-1))
                    )
                    null

                }.await()

            }
        } catch (e: TimeoutCancellationException) {
            throw DiscoveryUserException(DiscoveryError.NetworkIssue)

        } catch (e: CancellationException) {
            throw e

        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    throw DiscoveryUserException(DiscoveryError.NetworkIssue)
                }

                else -> {
                    throw DiscoveryUserException(DiscoveryError.Unknown)
                }
            }
        } catch (e: Exception) {
            throw DiscoveryUserException(DiscoveryError.Unknown)
        }


    }

    override suspend fun fetchDiscoverUser(): List<DiscoverUser> {
        // Safe read of the current user's interests (no crash if the field is missing)
        val currentUserDocument = fireStore.collection(FireStoreCollections.USERS)
            .document(currentUserId)
            .get()
            .await()

        val currentInterestStrings: List<String> =
            (currentUserDocument.get("userInterests") as? List<*>)
                ?.map { it.toString() }
                ?: emptyList()

        val currentInterestSet = currentInterestStrings.toSet()

        try {
            val usersCollection = fireStore.collection(FireStoreCollections.USERS)
            var isFromCache = false

            // 1. Users who share at least one interest (skip query if we have none)
            var documents = if (currentInterestStrings.isEmpty()) {
                emptyList()
            } else {
                val snapshot = usersCollection
                    .whereArrayContainsAny(
                        "userInterests",
                        currentInterestStrings.take(30)
                    ) // Firestore max is 30
                    .get()
                    .await()
                isFromCache = snapshot.metadata.isFromCache
                snapshot.documents.filter { it.id != currentUserId }
            }

            // 2. Fallback: nobody matched, so fetch everyone except me
            if (documents.isEmpty()) {
                val allSnapshot = usersCollection.get().await()
                isFromCache = allSnapshot.metadata.isFromCache
                documents = allSnapshot.documents.filter { it.id != currentUserId }
                if (allSnapshot.documents.isEmpty()){
                    return emptyList()
                }
            }




            val followingIds = getFollowingIds()
            // 3. Map to DiscoverUser
            val users = documents.map { doc ->
                val otherInterests: List<String> =
                    (doc.get("userInterests") as? List<*>)
                        ?.map { it.toString() }
                        ?: emptyList()

                //The string-to-enum converter
                //E.g  So ["MUSIC", "FOOTBALL", "BAD_NAME"] becomes [Interest.MUSIC, Interest.FOOTBALL]
                fun List<String>.toInterests(): List<Interest> =
                    mapNotNull { name -> runCatching { Interest.valueOf(name) }.getOrNull() }

                val shared = otherInterests.filter { it in currentInterestSet }.toInterests()

                // Show shared interests; if none, show the other person's interests
                val interestsToDisplay = shared.ifEmpty { otherInterests.toInterests() }


                DiscoverUser(
                    name = doc.getString("name").orEmpty(),
                    jobTitle = doc.getString("jobTitle").orEmpty(),
                    profileImage = doc.getString("userProfileImage").orEmpty(),
                    sharedInterests = interestsToDisplay,
                    userId = doc.getString("userId").orEmpty().ifEmpty { doc.id },
                    isFollowing = doc.id in followingIds
                )
            }

            if (users.isEmpty() && isFromCache) {
                throw DiscoveryUserException(DiscoveryError.NetworkIssue)
            }
            return users
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    throw DiscoveryUserException(DiscoveryError.NetworkIssue)

                else -> {
                    throw DiscoveryUserException(DiscoveryError.SomethingWentWrong)
                }

            }
        }


    }
}
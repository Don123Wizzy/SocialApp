package com.example.socialapp.feature_socialApp.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.domain.error.FollowError
import com.example.socialapp.feature_socialApp.domain.error.FollowException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

@Singleton
class FollowRepository @Inject constructor(
    private val fireStore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val currentUserId: String
        get() = auth.currentUser?.uid ?: throw FollowException(FollowError.UnidentifiedUser)

    private val _followingIds = MutableStateFlow<Set<String>>(emptySet())
    val followingIds: StateFlow<Set<String>> = _followingIds.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded = _isLoaded.asStateFlow()

    // Call once after login / app start
    suspend fun refreshFollowing() {
        try {
            val uid = currentUserId   // inside the try
            val ids = fireStore.collection(FireStoreCollections.USERS)
                .document(uid)
                .collection(FireStoreSubCollections.FOLLOWING)
                .get().await().documents.map { it.id }

            _followingIds.value = ids.toSet()
            _isLoaded.value = true    // only after success
        } catch (e: CancellationException) {
            throw e
        } catch (e: FollowException) {
            throw e                   // e.g. UnidentifiedUser, pass through
        } catch (e: FirebaseFirestoreException) {
            when (e.code){
                FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    throw FollowException(FollowError.NetworkIssue)
                }
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> {
                    throw FollowException(FollowError.UnidentifiedUser)
                }
                else -> {
                    throw FollowException(FollowError.Unknown)
                }
            }
        } catch (e: Exception) {
            throw FollowException(FollowError.Unknown, cause = e)
        }
    }

    suspend fun follow(targetUserId: String) {
        val currentUserId = this.currentUserId   // 1. read it first; throws here if no user
        if (targetUserId in _followingIds.value) return

        _followingIds.update {
            it + targetUserId
        }


        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId).collection(
                FireStoreSubCollections.FOLLOWING
            ).document(targetUserId)

        val targetUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                FireStoreSubCollections.FOLLOWERS
            ).document(currentUserId)

        val targetUserDoc = fireStore.collection(FireStoreCollections.USERS).document(targetUserId)

        try {
            withTimeout(10.seconds){
                fireStore.runTransaction { tx ->

                    if (tx.get(currentUserRef).exists())  return@runTransaction null
                    tx.set(
                        currentUserRef, mapOf(
                            "followedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    tx.set(
                        targetUserRef, mapOf(
                            "followedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        targetUserDoc, mapOf(
                            "followersSize" to FieldValue.increment(1)
                        )
                    )

                }.await()
            }
        } catch (e: TimeoutCancellationException) {
            _followingIds.update { it - targetUserId }
            throw FollowException(FollowError.NetworkIssue)
        } catch (e: CancellationException) {
            _followingIds.update { it - targetUserId }
            throw e
        } catch (e : FirebaseFirestoreException){
            _followingIds.update { it - targetUserId }
            when (e.code){
                FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    throw FollowException(FollowError.NetworkIssue)
                }
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> {
                    throw FollowException(FollowError.UnidentifiedUser)
                }
                else -> {
                    throw FollowException(FollowError.Unknown)
                }
            }
        } catch (e: Exception){
            _followingIds.update { it - targetUserId }
            throw FollowException (FollowError.Unknown)
        }
    }

    suspend fun unfollow(targetUserId: String) {
        val currentUserId = this.currentUserId   // 1. read it first; throws here if no user
        if (targetUserId !in _followingIds.value) return

        _followingIds.update { it - targetUserId }

        val currentUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(currentUserId).collection(
                FireStoreSubCollections.FOLLOWING
            ).document(targetUserId)

        val targetUserRef =
            fireStore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                FireStoreSubCollections.FOLLOWERS
            ).document(currentUserId)

        val targetUserDoc = fireStore.collection(FireStoreCollections.USERS).document(targetUserId)

        try {
            fireStore.runTransaction { tx ->
                if (!tx.get(currentUserRef).exists())  return@runTransaction null
                tx.delete(currentUserRef)
                tx.delete(targetUserRef)
                tx.update(
                    targetUserDoc, mapOf("followersSize" to FieldValue.increment(-1))
                )
            }.await()

        } catch (e: TimeoutCancellationException) {
            _followingIds.update { it + targetUserId }
            throw FollowException(FollowError.NetworkIssue)
        } catch (e: CancellationException) {
            _followingIds.update { it + targetUserId }
            throw e
        }catch (e : FirebaseFirestoreException){
            _followingIds.update { it + targetUserId }
            when (e.code){
                FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    throw FollowException(FollowError.NetworkIssue)
                }
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> {
                    throw FollowException(FollowError.UnidentifiedUser)
                }
                else -> {
                    throw FollowException(FollowError.Unknown)
                }
            }
        } catch (e: Exception){
            _followingIds.update { it + targetUserId }
            throw FollowException (FollowError.Unknown)
        }


    }
}
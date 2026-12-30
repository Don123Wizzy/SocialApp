package com.example.socialapp.feature_socialApp.feature_Interests.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.Error
import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.InterestException
import com.example.socialapp.feature_socialApp.feature_Interests.domain.repository.InterestRepository
import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class InterestRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth : FirebaseAuth
) : InterestRepository {
    override suspend fun saveUserInterests(interests: Set<Interest>) {
        val userId = auth.currentUser?.uid ?: throw InterestException(Error.UserNotAuthenticated)
        try {
            withTimeout(10.seconds) {
                firestore.collection(FireStoreCollections.USERS).document(userId).update(
                    mapOf(
                        "userInterests" to interests.map { it.name } // check below
                    )
                ).await()
            }

        } catch (e: TimeoutCancellationException) {
            throw InterestException(Error.Network)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    throw InterestException(Error.PermissionDenied)

                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    throw InterestException(Error.Network)

                else -> throw InterestException(Error.Unknown)
            }
        } catch (e: Exception) {
            throw InterestException(Error.Unknown)
        }
    }
    //Firestore can naturally store the values as strings in an array
    //userInterests: [
    //    "TECHNOLOGY",
    //    "FOOTBALL",
    //    "MUSIC"
    //]
    // so map { it.name }  does this
    //setOf(                                listOf(
    //    Interest.TECHNOLOGY,                   "TECHNOLOGY",
    //    Interest.FOOTBALL,          to           "FOOTBALL",
    //    Interest.MUSIC                            "MUSIC"
    //)                                       )
}
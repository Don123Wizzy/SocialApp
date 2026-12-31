package com.example.socialapp.feature_socialApp.feature_search_fragment.data.repository

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchError
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.error.SearchErrorException
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val MAX_RESULTS = 20L

class SearchRepositoryImpl @Inject constructor(
    private val fireStore: FirebaseFirestore
) : SearchRepository {

    // Finds users whose name STARTS with the typed letters
    override suspend fun searchUsers(query: String): List<Users> {
        val typed = query.trim().lowercase()

        val snapshot = try {
            fireStore.collection(FireStoreCollections.USERS)
                .whereGreaterThanOrEqualTo("lowerCaseName", typed)
                .whereLessThan("lowerCaseName", typed + "\uf8ff")
                .limit(MAX_RESULTS)
                .get().await()
        } catch (e: FirebaseFirestoreException) {
            throw SearchErrorException(
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) SearchError.PermissionIssue
                else SearchError.NetworkIssue
            )
        }

        // Offline, Firestore answers from the phone's saved copy. An empty answer from there
        // means "I don't know", not "nobody has this name".
        if (snapshot.isEmpty && snapshot.metadata.isFromCache) {
            throw SearchErrorException(SearchError.NetworkIssue)
        }

        // The document's name is the user's id, so tapping a result always works
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Users::class.java)?.copy(userId = doc.id)
        }
    }
}
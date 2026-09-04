package com.example.socialapp.feature_socialApp.feature_search_fragment.data.repository

import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class SearchRepositoryImpl @Inject constructor(
    private val fireStore: FirebaseFirestore
) : SearchRepository {
    override suspend fun searchUsers(query: String): List<Users> {
        val normalizedQuery = query.lowercase()

        try {
            return fireStore.collection(FireStoreCollections.USERS)
                .whereGreaterThanOrEqualTo("lowerCaseName", normalizedQuery)
                .whereLessThan( "lowerCaseName",
                    normalizedQuery + "\uf8ff").get().await()
                .toObjects(Users::class.java)
        }catch (e : Exception){
            throw e
        }


    }
}
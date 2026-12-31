package com.example.socialapp.feature_socialApp.feature_editProfile.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.error.EditProfileError
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.error.EditProfileException
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.repository.SaveRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject

class SaveRepositoryImpl @Inject constructor(
    val fireStore: FirebaseFirestore,
    val auth: FirebaseAuth
) : SaveRepository {
    override suspend fun saveEdit(
        fullName: String, jobTitle: String, shortBio: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(Exception("Unauthorized User"))
        return try {
            fireStore.collection(FireStoreCollections.USERS)
                .document(uid).update(
                    mapOf(
                        "name" to fullName,
                        "lowerCaseName" to fullName.trim().lowercase(),
                        "jobTitle" to jobTitle,
                        "bio" to shortBio
                    )
                )
            Result.success(Unit)

        } catch (e : Exception) {
            Result.failure(EditProfileException(EditProfileError.FireStoreSavedProfileFailed))
        }
    }

}



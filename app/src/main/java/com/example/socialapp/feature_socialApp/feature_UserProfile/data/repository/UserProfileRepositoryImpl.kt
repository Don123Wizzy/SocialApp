package com.example.socialapp.feature_socialApp.feature_UserProfile.data.repository

import android.net.Uri
import android.util.Log
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.CloudinaryConfig
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.CloudinaryApi
import com.example.socialapp.feature_socialApp.data.remote.cloudinary.MultiPartConverter
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.error.UserProfileError
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.error.UserProfileException
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository.UserProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class UserProfileRepositoryImpl @Inject constructor(
    private val fireStore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val multiPartConverter: MultiPartConverter,
    private val cloudinaryApi: CloudinaryApi
) : UserProfileRepository {


    override fun getUserProfile(): Flow<Users> {

        val uid =
            auth.currentUser?.uid ?: throw UserProfileException(UserProfileError.UserNotLoggedIn)
        return fireStore.collection(FireStoreCollections.USERS).document(uid)
            .snapshots()
            .map { documentSnapshot ->
                val userProfileDocument = documentSnapshot.toObject(Users::class.java)!!
                userProfileDocument
            }.catch { exception ->
                if (exception is UserProfileException) {
                    throw exception
                }
                throw UserProfileException(UserProfileError.FetchProfileFailed)
            }


    }

    override suspend fun editUserImage(uri: Uri) {

        val cloudName = CloudinaryConfig.CLOUD_NAME
        val uploadPreset = CloudinaryConfig.UPLOAD_PRESET.toRequestBody(
            "text/plain".toMediaType()
        )
        val file = multiPartConverter.convert(uri)

        val cloudinaryUpload = cloudinaryApi.uploadImage(cloudName, file, uploadPreset)
        val uploadImageUrl = cloudinaryUpload.secureUrl

        val uid = auth.currentUser?.uid
        uid?.let {

            fireStore.collection(FireStoreCollections.USERS).document(it).update(
                mapOf(
                    "userProfileImage" to uploadImageUrl
                )
            ).await()
        }


    }
}
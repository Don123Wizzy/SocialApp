package com.example.socialapp.feature_socialApp.feature_other_user_profile.data.respository

import com.example.socialapp.data.Post
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class OtherUserProfileRepositoryImpl @Inject constructor(
    val fireStore: FirebaseFirestore,
    val auth: FirebaseAuth
) : OtherUserProfileRepository {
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

    override suspend fun getMetaData(otherId: String): Users {
        return try {
            val otherUserDocument = fireStore.collection(FireStoreCollections.USERS).document(otherId)
                .get().await().toObject(Users ::class.java)

            otherUserDocument!!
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


            val comments = snapShot.mapNotNull { otherUserComments ->
                val result = otherUserComments.toObject(CommentModel::class.java)
                result
            }

            comments


        } catch (e: Exception) {

            throw e

        }
    }
}
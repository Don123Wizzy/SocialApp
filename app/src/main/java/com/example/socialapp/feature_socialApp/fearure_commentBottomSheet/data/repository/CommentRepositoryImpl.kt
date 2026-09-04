package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.CommentModel
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class CommentRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : CommentRepository {

    private lateinit var name: String
    private var imageProfilePic: String? = null
    override suspend fun addComment(documentId: String, comment: String) {

        val uid = auth.currentUser?.uid
        if (uid != null) {

            val userSnapshot = firestore.collection(FireStoreCollections.USERS)
                .document(uid)
                .get()
                .await()

            name = userSnapshot.getString("name") ?: "Unknown User"
            imageProfilePic = userSnapshot.getString("userProfileImage")



            val commentDocumentId =
                firestore.collection(FireStoreCollections.POSTS).document(documentId).collection(
                    FireStoreCollections.COMMENTS
                ).document()


            val userComment = hashMapOf(
                "commentText" to comment,
                "name" to name,
                "userId" to uid,
                "postId" to documentId,
                "timestamp" to FieldValue.serverTimestamp(),
                "likeCount" to 0,
                "isLiked" to false,
                "jobDescription" to "",
                "imageProfilePic" to imageProfilePic
            )
            commentDocumentId.set(userComment).await()
        }
    }

    override fun getComment(documentId: String): Flow<List<CommentModel>> {
        return firestore.collection(FireStoreCollections.POSTS).document(documentId).collection(
            FireStoreCollections.COMMENTS
        ).orderBy(FireStorePostFields.TIME_STAMP, Query.Direction.DESCENDING)
            .snapshots() //Keep watching this collection, and whenever something changes, notify me with the latest snapshot
            .map {
                it.documents.mapNotNull { documentSnapshot ->
                    val commentDocument =
                        documentSnapshot.toObject(CommentModel::class.java)!!.apply {
                            commentId = documentSnapshot.id
                        }
                    commentDocument
                }
            }
    }

    override suspend fun commentCount(documentId : String) {
        // below are the logic on how i got the number of comment documents in a query
        val commentQuery = firestore.collection(FireStoreCollections.POSTS)
            .document(documentId).collection(FireStoreCollections.COMMENTS)

        val commentQueryToBeCounted = commentQuery.count()
        val snapshot = commentQueryToBeCounted.get(AggregateSource.SERVER).await()
        val numberOfComments = snapshot.count.toInt()

        firestore.collection(FireStoreCollections.POSTS).document(documentId).update(
            FireStorePostFields.COMMENT_COUNT, numberOfComments
        ).await()

    }
}
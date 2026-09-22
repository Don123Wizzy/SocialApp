package com.example.socialapp.feature_socialApp.feature_homeFragment.data.repository

import android.util.Log
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStorePostFields
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkError
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.error.GetPostFromLinkException
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject


private const val PAGE_SIZE = 10

class HomeFeedRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : HomeFeedRepository {
    private var lastDocument: DocumentSnapshot? = null
    private var hasMorePosts = true

    override suspend fun getPostFromLink(postId: String) {
        try {
            val snapShot = firestore.collection(FireStoreCollections.POSTS).document(postId).get().await()

            if (!snapShot.exists()){
                throw GetPostFromLinkException(GetPostFromLinkError.PostNotAvailable)
            }
        } catch (e : FirebaseFirestoreException){
            val error = when (e.code){
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    GetPostFromLinkError.NetworkIssue
                else ->  GetPostFromLinkError.Unknown
            }
            throw GetPostFromLinkException(error)
        }
    }

    //read using pagination
    override suspend fun getPost(): List<Post> {

        if (!hasMorePosts) {
            return emptyList()
        }

        // Initiate a query
        var query = firestore.collection(FireStoreCollections.POSTS)
            .orderBy(
                FireStorePostFields.TIME_STAMP,
                Query.Direction.DESCENDING
            )


        val cursor = lastDocument


        // Is there a last document
        // The last document decide whether to start from page 1 or page 2+
        if (cursor != null) {
            query = query.startAfter(cursor)
        }

        // whichever the case fetch document and onvert to post object
        val querySnapshot = query.limit(PAGE_SIZE.toLong()).get().await()
        val documents = querySnapshot.documents


        if (documents.size < PAGE_SIZE) {
            hasMorePosts = false
        }

        val listPost = documents.map { documentSnapshot ->
            documentSnapshot.toObject(Post::class.java)!!.apply {
                documentId = documentSnapshot.id
            }

        }

        if (documents.isNotEmpty()) {
            lastDocument = documents.last()
        }

        return listPost
    }

    // This function resets the pagination state.
    // The last document is cleared and pagination can start
    // again from the beginning of the feed.

    override fun resetPagination() {
        lastDocument = null
        hasMorePosts = true

    }

    //This is query fireStore for document list when a change(editing, deleting) in the list occurs
    // we get the current document list when the change happened
    // we converts each documents in the list to Post objet and also obtained their document.Id


    // Listen to changes in the posts collection.
    // Whenever a document is added, modified, or removed,
    // Firestore emits the current snapshot of the collection.
    // Each DocumentSnapshot is converted into a Post object,
    // and the Firestore document ID is assigned to the Post object
    // because it is needed for operations like update and delete.


    // write
    override suspend fun likePost(post: Post): Result<Unit> {
        return try {
            if (post.liked) {
                firestore.collection(FireStoreCollections.POSTS)
                    .document(post.documentId)
                    .update(
                        mapOf(
                            FireStorePostFields.LIKE_COUNT to FieldValue.increment(-1),
                            FireStorePostFields.IS_LIKED to false
                        )
                    ).await()

            } else {
                firestore.collection(FireStoreCollections.POSTS)
                    .document(post.documentId)
                    .update(
                        mapOf(
                            FireStorePostFields.LIKE_COUNT to FieldValue.increment(1),
                            FireStorePostFields.IS_LIKED to true
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {

            return Result.failure(e)

        }
    }

    override suspend fun deletePost(post: Post) {
        firestore.collection(FireStoreCollections.POSTS)
            .document(post.documentId)
            .delete()
            .await()
    }

    override suspend fun editPost(post: Post) {
        firestore.collection(FireStoreCollections.POSTS)
            .document(post.documentId).update(
                FireStorePostFields.CONTENT, post.content
            ).await()

    }

    override suspend fun followPost(targetUserId: String) {
        val currentUserId = auth.currentUser?.uid ?: return
        // The current user follows the target user
        val currentUserRef =
            firestore.collection(FireStoreCollections.USERS).document(currentUserId)
                .collection(FireStoreSubCollections.FOLLOWING).document(targetUserId)

        // The target user has the current user following him
        val targetUserRef =
            firestore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                FireStoreSubCollections.FOLLOWERS
            ).document(currentUserId)

        // Now, understand in the write batch you want either all process succeed or fails
        // now the above handles the following and followers stuff
        // The targetUserDoc is to access the targetUserDo and bath write with the two above to increment or decrement the followersSize field
        //data class Users(
        //    val name : String? = null,
        //    val email : String? = null,
        //    var userProfileImage : String? = null,
        //    val jobTitle : String = "",
        //    val bio : String = "",
        //    val lowerCaseName : String? = "",
        //    val userId : String? = null,
        //    val followersSize : Int = 0
        //)
        val targetUserDoc = firestore.collection(FireStoreCollections.USERS).document(targetUserId)

        try {


            firestore.runBatch { writeBatch ->
                writeBatch.set(
                    currentUserRef, mapOf(
                        "followedAt" to FieldValue.serverTimestamp()
                    )
                )

                writeBatch.set(
                    targetUserRef, mapOf(
                        "followedAt" to FieldValue.serverTimestamp()
                    )
                )

                writeBatch.update(
                    targetUserDoc,
                    mapOf("followersSize" to FieldValue.increment(1))
                )


            }.await()


        } catch (e: Exception) {
            throw e
        }


    }


    override fun getFollowingUserIds(): Flow<Set<String>> {
        val currentUserId = auth.currentUser?.uid
        return firestore.collection(FireStoreCollections.USERS).document(currentUserId!!)
            .collection(
                FireStoreSubCollections.FOLLOWING
            ).snapshots().map { querySnapshot ->
                querySnapshot.documents.map { oneDocument ->
                    oneDocument.id

                }.toSet()
            }
    }

    override suspend fun unFollowPost(targetUserId: String) {
        val currentUserId = auth.currentUser?.uid
        currentUserId?.let { it ->
            val currentFollowingRef =
                firestore.collection(FireStoreCollections.USERS).document(it).collection(
                    FireStoreSubCollections.FOLLOWING
                ).document(targetUserId)

            val targetFollowerRef =
                firestore.collection(FireStoreCollections.USERS).document(targetUserId).collection(
                    FireStoreSubCollections.FOLLOWERS
                ).document(it)

            val targetUserDoc =
                firestore.collection(FireStoreCollections.USERS).document(targetUserId)




            firestore.runBatch { writeBatch ->
                writeBatch.delete(currentFollowingRef)
                writeBatch.delete(targetFollowerRef)
                writeBatch.update(
                    targetUserDoc, mapOf("followersSize" to FieldValue.increment(-1))
                )
            }.await()


        }

    }
}
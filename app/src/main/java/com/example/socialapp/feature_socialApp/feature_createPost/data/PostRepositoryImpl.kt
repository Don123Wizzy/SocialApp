package com.example.socialapp.feature_socialApp.feature_createPost.data

import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_createPost.domain.repository.PostRepository
import com.example.socialapp.feature_socialApp.feature_createPost.presentation.model.CreatePostRequest
import com.example.socialapp.feature_socialApp.feature_createPost.result_model.CreatePostResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PostRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : PostRepository {
    private lateinit var name: String
    private var profileImagePicture: String? = null


    override suspend fun createPost(post: CreatePostRequest): CreatePostResult {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            name = firestore.collection(FireStoreCollections.USERS).document(uid).get()
                .await().getString("name").toString()

            profileImagePicture =
                firestore.collection(FireStoreCollections.USERS).document(uid).get()
                    .await().get("userProfileImage")?.toString()
        }

        val documentId = firestore.collection(FireStoreCollections.POSTS).document()
        val content = post.content
        val uploadedPostImages = post.uploadedPostImages
        val timeStamp = System.currentTimeMillis()

        val userPost = Post(
            content = content,
            userId = uid,
            imagePostList = uploadedPostImages,
            name = name,
            timestamp = timeStamp,
            documentId = documentId.id,
            profileImagePic = profileImagePicture
        )

        return try {
            documentId.set(userPost)
                .await()
            CreatePostResult.Success(message = "Post Successful")

        } catch (e: Exception) {
            CreatePostResult.Error(error = e.message.toString())
        }
    }


}
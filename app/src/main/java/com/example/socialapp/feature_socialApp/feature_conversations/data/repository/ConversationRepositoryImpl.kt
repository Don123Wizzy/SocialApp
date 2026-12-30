package com.example.socialapp.feature_socialApp.feature_conversations.data.repository

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationError
import com.example.socialapp.feature_socialApp.feature_conversations.domain.error.ConversationException
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.Conversation
import com.example.socialapp.feature_socialApp.feature_conversations.domain.model.OtherUserMetaData
import com.example.socialapp.feature_socialApp.feature_conversations.domain.repository.ConversationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class ConversationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ConversationRepository {

    private val currentUserId: String
        get() = auth.currentUser?.uid
            ?: throw ConversationException(ConversationError.UnidentifiedUser)
    val conversationCollection = firestore.collection(FireStoreCollections.CONVERSATION)

    override fun observeConversation(): Flow<List<Conversation>> {
        return try {
            conversationCollection
                .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .mapLatest { querySnapshot ->

                    withTimeout(10.seconds) {
                        val metadataResult = observeOtherUsersMetadata().first()

                        val metadataList = metadataResult.getOrThrow()


                        querySnapshot.documents.mapNotNull { documentSnapshot ->


                            val participantIds =
                                documentSnapshot.get("participantIds") as? List<String>
                                    ?: emptyList()


                            val otherUserId = participantIds.firstOrNull {
                                it != currentUserId
                            } ?: return@mapNotNull null


                            val metadata = metadataList.firstOrNull {
                                it.userId == otherUserId
                            } ?: return@mapNotNull null

                            val unreadCounts =
                                documentSnapshot.get("unreadCounts") as? Map<String, Long>
                                    ?: emptyMap()

                            // set the value of the
                            val unreadCount = unreadCounts[currentUserId] ?: 0L


                            Conversation(
                                conversationId = documentSnapshot.id,
                                imagePicUrl = metadata.profileImage ?: "",
                                userName = metadata.name,
                                lastMessage = documentSnapshot.getString("lastMessage") ?: "",
                                textTime = documentSnapshot
                                    .getTimestamp("lastMessageTimestamp")
                                    ?.toDate()
                                    ?.time ?: 0L,
                                unReadMessagesCount = unreadCount.toInt(),
                                otherUserId = otherUserId
                            )

                        }
                    }
                }

        } catch (e: TimeoutCancellationException) {
            throw ConversationException(ConversationError.NetworkIssue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    throw ConversationException(ConversationError.NetworkIssue)

                else -> throw ConversationException(ConversationError.Unknown)
            }
        }
    }

    fun observeOtherUsersMetadata(): Flow<Result<List<OtherUserMetaData>>> {

        val participantIds =
            conversationCollection.whereArrayContains("participantIds", currentUserId).snapshots()
                .map { queryDocumentSnapshots ->
                    queryDocumentSnapshots.documents
                        .map { documentSnapshot ->
                            documentSnapshot.get("participantIds") as? List<String>
                                ?: emptyList()
                        }
                }

        return participantIds.mapLatest { ids ->
            try {
                val otherUserMetaDataList = ids.mapNotNull { participantIds ->
                    val otherUserId = participantIds.firstOrNull {
                        it != currentUserId
                    } ?: return@mapNotNull null


                    val userRef =
                        firestore.collection(FireStoreCollections.USERS).document(otherUserId).get()
                            .await()


                    // A missing user document means that person deleted their account
                    val deleted = !userRef.exists()
                    val otherUserName = if (deleted) "Deleted user" else userRef.getString("name") ?: "Unknown"
                    val otherUserProfilePic = if (deleted) null else userRef.getString("userProfileImage")

                    OtherUserMetaData(
                        name = otherUserName,
                        profileImage = otherUserProfilePic,
                        userId = otherUserId
                    )
                }
                Result.success(otherUserMetaDataList)

            } catch (e: Exception) {
                Result.failure(e)
            }


        }


    }

    override suspend fun resetUnreadCount(conversationId: String) {

        val conversationRef =
            firestore.collection(FireStoreCollections.CONVERSATION).document(conversationId)

        firestore.runTransaction { tx ->
            val conversationDocument = tx.get(conversationRef)

            val unreadCount = conversationDocument.get("unreadCounts") as? Map<String, Long>
                ?: emptyMap()
            val recipientUnreadCount = unreadCount[currentUserId]?.toInt() ?: return@runTransaction

            val updatedUnreadCount = unreadCount.toMutableMap()
            updatedUnreadCount[currentUserId] = 0

            if (recipientUnreadCount < 0)
                return@runTransaction

            tx.update(
                conversationRef, mapOf(
                    "unreadCounts" to updatedUnreadCount
                )
            )

        }.await()

    }
}
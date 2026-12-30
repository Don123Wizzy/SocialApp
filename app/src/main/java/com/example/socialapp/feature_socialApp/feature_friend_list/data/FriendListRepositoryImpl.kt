package com.example.socialapp.feature_socialApp.feature_friend_list.data

import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListException
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListFailure
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendListType
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendPage
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.model.FriendUser
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.repository.FriendListRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

class FriendListRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : FriendListRepository {

    private val currentUserId: String
        get() = auth.currentUser?.uid
            ?: throw FriendListException(FriendListFailure.UnidentifiedUser)

    override suspend fun getPage(type: FriendListType, cursor: String?): FriendPage {
        try {
            return withTimeout(10.seconds) { load(type, cursor) }
        } catch (e: TimeoutCancellationException) {   // must come before CancellationException
            throw FriendListException(FriendListFailure.NetworkIssue, e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FriendListException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            val failure = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> FriendListFailure.NetworkIssue
                else -> FriendListFailure.Unknown
            }
            throw FriendListException(failure, e)
        } catch (e: Exception) {
            throw FriendListException(FriendListFailure.Unknown, e)
        }
    }

    private suspend fun load(type: FriendListType, cursor: String?): FriendPage {
        val uid = currentUserId
        val users = firestore.collection(FireStoreCollections.USERS)

        // 1. Which collection holds this list?
        val source: Query = when (type) {
            FriendListType.FOLLOWING ->
                users.document(uid).collection(FireStoreSubCollections.FOLLOWING)
            FriendListType.FOLLOWERS ->
                users.document(uid).collection(FireStoreSubCollections.FOLLOWERS)
            FriendListType.DISCOVER -> users
        }

        // 2. One page, ordered by document ID. The cursor is the last ID we returned.
        var query = source.orderBy(FieldPath.documentId()).limit(PAGE_SIZE.toLong())
        if (cursor != null) query = query.startAfter(cursor)
        val pageDocs = query.get().await().documents

        val hasMore = pageDocs.size == PAGE_SIZE      // a full page means there may be more
        val nextCursor = pageDocs.lastOrNull()?.id    // taken before filtering

        // 3. Never show the current user to themselves
        val ids = pageDocs.map { it.id }.filter { it != uid }
        if (ids.isEmpty()) return FriendPage(emptyList(), nextCursor, hasMore)

        // 4. Profile documents: Discover already has them, the other two need a second query
        val profileDocs = if (type == FriendListType.DISCOVER) {
            pageDocs.filter { it.id != uid } //return the list of documentSnapshot for only DISCOVER
        } else {
            fetchProfiles(ids) // return the list of document for FOLLOWING AND FOLLOWERS
        }

        // 5. Does the current user follow each of them?
        val followingIds = if (type == FriendListType.FOLLOWING) ids.toSet()
        else followingAmong(uid, ids)

        val friends = profileDocs.map { doc ->
            FriendUser(
                userId = doc.id,
                name = doc.getString("name").orEmpty(),
                jobTitle = doc.getString("jobTitle").orEmpty(),
                profileImage = doc.getString("userProfileImage"),
                isFollowing = doc.id in followingIds
            )
        }

        // Discover is for finding NEW people, so hide those already followed
        val visible = if (type == FriendListType.DISCOVER) friends.filter { !it.isFollowing }
        else friends

        return FriendPage(visible, nextCursor, hasMore)
    }

    // User documents for these IDs, in the same order as the IDs
    private suspend fun fetchProfiles(ids: List<String>): List<DocumentSnapshot> {
        val byId = firestore.collection(FireStoreCollections.USERS)
            .whereIn(FieldPath.documentId(), ids)
            .get().await().documents.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
        // deleted users are skipped
        //associateBy and the rest of the logic were used to reorder them to math the original list
    }

    // Of these IDs, which ones does the current user follow?
    private suspend fun followingAmong(uid: String, ids: List<String>): Set<String> =
        firestore.collection(FireStoreCollections.USERS).document(uid)
            .collection(FireStoreSubCollections.FOLLOWING)
            .whereIn(FieldPath.documentId(), ids)
            .get().await().documents.map { it.id }.toSet()

    private companion object {
        const val PAGE_SIZE = 10
    }
}
package com.example.socialapp.feature_socialApp.feature_block.data.repository


import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_block.domain.model.BlockedUser
import com.example.socialapp.feature_socialApp.feature_block.domain.repository.BlockRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class BlockRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : BlockRepository {

    private fun userDoc(id: String) =
        firestore.collection(FireStoreCollections.USERS).document(id)

    override fun observeBlockedUserIds(): Flow<Set<String>> {
        val myId = auth.currentUser?.uid ?: return flowOf(emptySet())
        return userDoc(myId).collection(FireStoreSubCollections.BLOCKED)
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { emit(emptySet()) }
    }

    override suspend fun blockUser(targetId: String): Result<Unit> = serverCall { myId ->
        val me = userDoc(myId)
        val them = userDoc(targetId)
        val blockEntry = me.collection(FireStoreSubCollections.BLOCKED).document(targetId)
        val meInTheirFollowers = them.collection(FireStoreSubCollections.FOLLOWERS).document(myId)
        val themInMyFollowers = me.collection(FireStoreSubCollections.FOLLOWERS).document(targetId)

        firestore.runTransaction { tx ->
            // All reads first: a transaction requires it
            val alreadyBlocked = tx.get(blockEntry).exists()
            val iFollowThem = tx.get(meInTheirFollowers).exists()
            val theyFollowMe = tx.get(themInMyFollowers).exists()
            val theirCount = tx.get(them).getLong("followersSize") ?: 0L
            val myCount = tx.get(me).getLong("followersSize") ?: 0L

            if (!alreadyBlocked) {
                tx.set(blockEntry, mapOf("blockedAt" to FieldValue.serverTimestamp()))
            }
            if (iFollowThem) {
                tx.delete(meInTheirFollowers)
                tx.delete(me.collection(FireStoreSubCollections.FOLLOWING).document(targetId))
                if (theirCount > 0) tx.update(them, "followersSize", FieldValue.increment(-1))
            }
            if (theyFollowMe) {
                tx.delete(themInMyFollowers)
                tx.delete(them.collection(FireStoreSubCollections.FOLLOWING).document(myId))
                if (myCount > 0) tx.update(me, "followersSize", FieldValue.increment(-1))
            }
            null
        }.await()
    }

    override suspend fun unblockUser(targetId: String): Result<Unit> = serverCall { myId ->
        val blockEntry = userDoc(myId).collection(FireStoreSubCollections.BLOCKED).document(targetId)
        firestore.runTransaction { tx ->
            tx.delete(blockEntry)
            null
        }.await()
    }

    override fun observeBlockedUsers(): Flow<List<BlockedUser>> {
        val myId = auth.currentUser?.uid ?: return flowOf(emptyList())
        return userDoc(myId).collection(FireStoreSubCollections.BLOCKED)
            .snapshots()
            .map { snapshot -> loadProfiles(snapshot.documents.map { it.id }) }
    }

    // 10 people per query, and alphabetical at the end
    private suspend fun loadProfiles(ids: List<String>): List<BlockedUser> {
        val profiles = ids.chunked(10).flatMap { group ->
            firestore.collection(FireStoreCollections.USERS)
                .whereIn(FieldPath.documentId(), group).get().await().documents
        }.associateBy { it.id }

        return ids.map { id ->
            BlockedUser(
                userId = id,
                name = profiles[id]?.getString("name"),
                profileImage = profiles[id]?.getString("userProfileImage")
            )
        }.sortedBy { it.name.orEmpty().lowercase() }
    }

    // Time limit + turning every failure into a Result
    private suspend fun serverCall(block: suspend (myId: String) -> Unit): Result<Unit> {
        val myId = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            withTimeout(15.seconds) { block(myId) }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {     // must come before CancellationException
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
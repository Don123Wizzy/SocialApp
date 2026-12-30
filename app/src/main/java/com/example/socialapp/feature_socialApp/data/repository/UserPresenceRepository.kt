package com.example.socialapp.feature_socialApp.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPresenceRepository @Inject constructor(
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth
) {
    private val userId: String?
        get() = auth.currentUser?.uid

    private val presenceRef = database.getReference("status")

    private var connectionListener: ValueEventListener? = null
    private var listener: ValueEventListener? = null

    //What does the function do
    // Firebase reports isConnected == true.
    // onDisconnect() registers the future instruction to mark the user offline.

    fun observeConnection() {
        if (connectionListener != null) return // prevent duplicate listeners
        val connectedRef =
            database.getReference("/.info/connected") // I am obtaining a reference to Firebase's special connection-status location.
        connectionListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val isConnected = snapshot.getValue(Boolean::class.java) ?: false
                // firebase gives us a snapshot, which contains value to the location we are observing which is /.info/connected
                //The value is a boolean and then we convert it to a kotlin boolean

                if (isConnected) {
                    val userStatusRef = presenceRef.child(userId ?: return)

                    //onDisconnect() registers a future action.
                    userStatusRef.onDisconnect().setValue(
                        mapOf(
                            "state" to "offline",
                            "lastChanged" to ServerValue.TIMESTAMP
                        )
                    ).addOnSuccessListener {
                        userStatusRef.setValue(
                            mapOf(
                                "state" to "online",
                                "lastChanged" to ServerValue.TIMESTAMP
                            )
                        )
                    }.addOnFailureListener { error ->
                        Log.e("UserPresence", "Failed to set online status", error)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("UserPresence", "Connection listener cancelled: ${error.message}")
            }
        }
        connectedRef.addValueEventListener(connectionListener!!)
        //connectedRef is the event source, and connectionListener is the listener receiving its events.
    }

    fun setActiveConversation(conversationId: String) {
        // The motive of this function was to track whether the user was actively checking the chat activity
        // This helps me mark whether a message is unread or read
        val currentUserId = userId ?: return
        val userPresenceRef = presenceRef.child(currentUserId)
        userPresenceRef.child("activeConversationId").setValue(conversationId)
    }

    fun clearActiveConversation() {
        val currentUserId = userId ?: return

        val userStatusRef = presenceRef.child(currentUserId)

        userStatusRef.child("activeConversationId").removeValue()
    }

    suspend fun getOtherUserActiveConversation(otherUserId: String): String? {
        val userPresenceRef = presenceRef.child(otherUserId)
        val activeConversation = userPresenceRef.child("activeConversationId").get().await()
        return activeConversation.getValue(String::class.java)
    }


    // Observing otherUserStatus to display and show whether a user is online or offline

    fun observeOtherUserStatus(otherUserId: String): Flow<String> = callbackFlow {
        val ref = database.getReference("status").child(otherUserId).child("state")

        // The listener is local to THIS collection, not a shared field
        val statusListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // No node (a deleted user, or someone who never connected) counts as offline
                trySend(snapshot.getValue(String::class.java) ?: "offline")
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(statusListener)
        awaitClose { ref.removeEventListener(statusListener) }
    }

    suspend fun stopObservingConnection() {
        val connectedRef = database.getReference("/.info/connected")
        val userStatusRef = presenceRef.child(userId ?: return)

        userStatusRef.setValue(
            mapOf(
                "state" to "offline",
                "lastChanged" to ServerValue.TIMESTAMP
            )
        ).await()

        connectionListener?.let { listener ->
            connectedRef.removeEventListener(listener)
            connectionListener = null
        }
    }

    // Removes this user's presence node for good (used by Delete account)
    suspend fun deletePresence() {
        val uid = userId ?: return
        // 1. Stop the listener that would mark the user "online" again
        connectionListener?.let {
            database.getReference("/.info/connected").removeEventListener(it)
            connectionListener = null
        }
        val ref = presenceRef.child(uid)
        ref.onDisconnect().cancel().await()   // 2. Cancel the pending "offline" write
        ref.removeValue().await()             // 3. Delete the node
    }
}
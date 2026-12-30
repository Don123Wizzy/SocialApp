package com.example.socialapp.feature_socialApp.feature_settings.data

import android.content.Context
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountException
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.SignInMethod
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

//The main of this file is to send firebase proof of user identity before allowing sensitive action such as deletion of account


// AccountRepositoryImpl.kt
class AccountRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    @ApplicationContext context: Context
) : AccountRepository {

    // A small private file on the phone. It holds the marker, so it survives the app being killed.
    private val prefs = context.getSharedPreferences("account_deletion", Context.MODE_PRIVATE)

    override fun getSignInMethod(): SignInMethod {
        // Firebase lists every way this account can sign in: "password", "google.com", ...
        //checks whether the current user signed in with email/password or Google.
        val providers = auth.currentUser?.providerData?.map { it.providerId }.orEmpty()
        return when {
            "password" in providers -> SignInMethod.EMAIL
            "google.com" in providers -> SignInMethod.GOOGLE
            else -> SignInMethod.UNKNOWN
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(AccountException(AccountFailure.NotSignedIn))
        val email = user.email
            ?: return Result.failure(AccountException(AccountFailure.Unknown))
        // The credential is the user's own email plus the password they just typed
        // This function verifies the password
        return reauthenticate(user, EmailAuthProvider.getCredential(email, password))
    }

    override suspend fun reauthenticateWithGoogle(idToken: String): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(AccountException(AccountFailure.NotSignedIn))
        // The credential is a fresh Google token, from the same sign-in your LoginScreen uses
        return reauthenticate(user, GoogleAuthProvider.getCredential(idToken, null))
    }

    // AccountRepositoryImpl: add
    override suspend fun deleteAuthAccount(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(AccountException(AccountFailure.NotSignedIn))
        return try {
            withTimeout(15.seconds) { user.delete().await() }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {   // must come before CancellationException
            Result.failure(AccountException(AccountFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            // Only on a long retry: the sign-in we just did has gone stale
            Result.failure(AccountException(AccountFailure.RecentLoginRequired, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(AccountException(AccountFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(AccountException(AccountFailure.Unknown, e))
        }
    }

    // One place that runs the check and turns Firebase's errors into our AccountFailure values
    private suspend fun reauthenticate(user: FirebaseUser, credential: AuthCredential): Result<Unit> =
        try {
            withTimeout(15.seconds) { user.reauthenticate(credential).await() }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {   // must come before CancellationException
            Result.failure(AccountException(AccountFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(AccountException(AccountFailure.WrongCredentials, e))
        } catch (e: FirebaseAuthException) {
            // A Google token for a different account than the signed-in one
            val failure = if (e.errorCode == "ERROR_USER_MISMATCH") AccountFailure.WrongAccount
            else AccountFailure.Unknown
            Result.failure(AccountException(failure, e))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(AccountException(AccountFailure.TooManyAttempts, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(AccountException(AccountFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(AccountException(AccountFailure.Unknown, e))
        }



    // Remembers WHICH user is being deleted. commit() writes at once, because a phone that dies a
    // moment later must still know a deletion started (apply() saves in the background).
    override fun markDeletionPending() {
        val uid = auth.currentUser?.uid ?: return
        prefs.edit().putString(KEY_PENDING_UID, uid).commit()
    }

    override fun clearDeletionPending() {
        prefs.edit().remove(KEY_PENDING_UID).commit()
    }

    // True only if the marker belongs to the user signed in right now
    override fun isDeletionPending(): Boolean {
        val pendingUid = prefs.getString(KEY_PENDING_UID, null) ?: return false
        return pendingUid == auth.currentUser?.uid
    }

    private companion object {
        const val KEY_PENDING_UID = "pending_deletion_uid"
    }
}
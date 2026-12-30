package com.example.socialapp.feature_socialApp.feature_login.data.repository

import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.EmailVerificationRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

// EmailVerificationRepositoryImpl.kt
class EmailVerificationRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth
) : EmailVerificationRepository {

    override fun currentEmail(): String? = auth.currentUser?.email

    override suspend fun refreshVerificationStatus(): Result<Boolean> = verificationCall {
        val user = auth.currentUser ?: throw VerificationException(VerificationFailure.NotSignedIn)
        // The phone keeps its own copy of the account. reload() fetches the server's version,
        // which is the only way to learn the link was clicked.
        user.reload().await()
        val verified = auth.currentUser?.isEmailVerified == true
        // The security rules read "email_verified" from the login TOKEN, and the token is
        // refreshed only when asked. Without this, the rules would still see "not verified".
        if (verified) user.getIdToken(true).await()
        verified
    }

    override suspend fun sendVerificationEmail(): Result<Unit> = verificationCall {
        val user = auth.currentUser ?: throw VerificationException(VerificationFailure.NotSignedIn)
        user.sendEmailVerification().await()
        Unit
    }

    override suspend fun discardUnverifiedAccount(): Result<Unit> = verificationCall {
        val user = auth.currentUser ?: throw VerificationException(VerificationFailure.NotSignedIn)

        // Safety: this must never delete an account that is verified. The user may have clicked
        // the link on another device a second ago, so check the server first.
        user.reload().await()
        if (auth.currentUser?.isEmailVerified == true) {
            throw VerificationException(VerificationFailure.AlreadyVerified)
        }
        try {
            user.delete().await()
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            // Firebase won't delete a login that is too old. Signing out gets the user to the
            // same place: they can sign up again with the right address.
            auth.signOut()
        }
        Unit
    }

    override fun signOut() = auth.signOut()

    // One place that runs a call with a time limit and turns every failure into our own type.
    // (The same idea as your firestoreCall helper.)
    private suspend fun <T> verificationCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(withTimeout(15.seconds) { block() })
        } catch (e: TimeoutCancellationException) {   // must come before CancellationException
            Result.failure(VerificationException(VerificationFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: VerificationException) {
            Result.failure(e)                          // one of ours, thrown inside the block
        } catch (e: FirebaseAuthInvalidUserException) {
            // The account was deleted or disabled somewhere else
            Result.failure(VerificationException(VerificationFailure.NotSignedIn, e))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(VerificationException(VerificationFailure.TooManyRequests, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(VerificationException(VerificationFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(VerificationException(VerificationFailure.Unknown, e))
        }
}
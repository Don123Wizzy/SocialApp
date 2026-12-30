package com.example.socialapp.feature_socialApp.feature_create_acct.data.repository

import android.util.Log
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.CreateAcctModel
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpException
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository.CreateAcctRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthEmailException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

// CreateAcctRepositoryImpl.kt (replace the whole class)
class CreateAcctRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth
) : CreateAcctRepository {

    override suspend fun createAcct(
        fullName: String, email: String, password: String
    ): Result<CreateAcctModel> {
        return try {
            // Step 1: create the login
            val user = withAuthTimeout {
                auth.createUserWithEmailAndPassword(email, password).await().user
            } ?: return Result.failure(SignUpException(SignUpFailure.Unknown))

            // Step 2: store the name ON the login (the profile document is made after verification)
            try {
                withAuthTimeout {
                    user.updateProfile(userProfileChangeRequest { displayName = fullName }).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Without the name the profile can't be made later. Undo the account so the user
                // can simply try again (best effort: if this also fails, the account stays).
                runCatching { withAuthTimeout { user.delete().await() } }
                throw e
            }

            // Step 3: send the verification email. A failure here isn't fatal: the next screen has Resend.
            try {
                withAuthTimeout { user.sendEmailVerification().await() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CreateAcct", "Verification email not sent", e)
            }

            Result.success(CreateAcctModel(fullName = fullName))

        } catch (e: CancellationException) {
            throw e
        } catch (e: SignUpException) {
            Result.failure(e)                       // one of ours, such as Timeout
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(SignUpException(SignUpFailure.EmailAlreadyInUse, e))
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(SignUpException(SignUpFailure.WeakPassword, e))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(SignUpException(SignUpFailure.InvalidEmail, e))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(SignUpException(SignUpFailure.TooManyRequests, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(SignUpException(SignUpFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(SignUpException(SignUpFailure.Unknown, e))
        }
    }

    // Runs one Firebase call with a time limit. A timeout is turned into OUR error straight away.
    // That matters: a plain TimeoutCancellationException is a kind of CancellationException, and every
    // "catch (e: CancellationException) { throw e }" above would let it escape instead of reporting it.
    private suspend fun <T> withAuthTimeout(block: suspend () -> T): T =
        try {
            withTimeout(AUTH_TIMEOUT) { block() }
        } catch (e: TimeoutCancellationException) {
            throw SignUpException(SignUpFailure.Timeout, e)
        }

    private companion object {
        val AUTH_TIMEOUT = 20.seconds
    }
}
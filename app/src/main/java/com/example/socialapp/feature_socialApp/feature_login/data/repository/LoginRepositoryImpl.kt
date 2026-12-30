package com.example.socialapp.feature_socialApp.feature_login.data.repository

import android.net.Uri
import com.example.socialapp.data.Users
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_login.domain.model.AuthState
import com.example.socialapp.feature_socialApp.feature_login.domain.model.GoogleUserNameAndProfile
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.model.SignInWithEmailAndPasswordResult
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationException
import com.example.socialapp.feature_socialApp.feature_login.domain.model.VerificationFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds


//@Inject constructor() allows hilt construct this class
open class LoginRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : LoginRepository {

    private var googleUserName: String? = null
    private var googlePhotoUrl: Uri? = null

    override suspend fun login(email: String, password: String): Result<SignInWithEmailAndPasswordResult> {
        return try {
            val user = withLoginTimeout { auth.signInWithEmailAndPassword(email, password).await().user }
                ?: return Result.failure(LoginException(LoginFailure.Unknown))

            val verified = user.isEmailVerified
            // Verified people have a profile document, so its name is the best one. Unverified people
            // have none yet (it is created after verification), so use the name stored on the login.
            val storedName = if (verified) readProfileName(user.uid) else null
            val name = (storedName ?: user.displayName)?.takeIf { it.isNotBlank() } ?: "User"

            Result.success(
                SignInWithEmailAndPasswordResult(userName = name, userId = user.uid, isEmailVerified = verified)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: LoginException) {
            Result.failure(e)                                  // one of ours (the timeout)
        } catch (e: FirebaseAuthInvalidUserException) {
            val failure = if (e.errorCode == "ERROR_USER_DISABLED") LoginFailure.AccountDisabled
            else LoginFailure.InvalidCredentials
            Result.failure(LoginException(failure, e))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(LoginException(LoginFailure.InvalidCredentials, e))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(LoginException(LoginFailure.TooManyRequests, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(LoginException(LoginFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(LoginException(LoginFailure.Unknown, e))
        }
    }


    override suspend fun googleIdTokenReceiver(idToken: String): Result<GoogleUserNameAndProfile> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val user = auth.signInWithCredential(credential).await().user
                ?: return Result.failure(Exception("Authentication failed"))

            // New people get a profile document; returning people keep theirs.
            // The same step email users go through after verifying, so there is one code path.
            val isNewProfile = ensureUserProfile().getOrThrow()

            Result.success(
                GoogleUserNameAndProfile(
                    googleUserName = user.displayName ?: "User",
                    googleProfileUrl = user.photoUrl,
                    isNewProfile = isNewProfile
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(e)
        } catch (e: FirebaseAuthException) {
            Result.failure(e)
        } catch (e: FirebaseException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun isUserAuthenticated(): Boolean {
        return auth.currentUser != null
    }

    override suspend fun ensureUserProfile(): Result<Boolean> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(VerificationException(VerificationFailure.NotSignedIn))
            val ref = firestore.collection(FireStoreCollections.USERS).document(user.uid)

            val created = withTimeout(15.seconds) {
                // Source.SERVER: an offline cache that merely LACKS the document must not look like
                // "no profile", or we would overwrite a real profile.
                if (ref.get(Source.SERVER).await().exists()) {
                    false
                } else {
                    // The name was stored on the login at sign-up (displayName)
                    val name = user.displayName?.takeIf { it.isNotBlank() } ?: "User"
                    ref.set(
                        Users(
                            name = name,
                            userProfileImage = user.photoUrl?.toString(),
                            lowerCaseName = name.lowercase()
                        )
                    ).await()
                    true
                }
            }
            Result.success(created)
        } catch (e: TimeoutCancellationException) {
            Result.failure(VerificationException(VerificationFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(VerificationException(VerificationFailure.Unknown, e))
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            withTimeout(15.seconds) { auth.sendPasswordResetEmail(email).await() }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {   // must come before CancellationException
            Result.failure(PasswordResetException(PasswordResetFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            // "No account with this email". We report SUCCESS on purpose: answering "no such
            // account" would let anyone test which emails are registered with your app.
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(PasswordResetException(PasswordResetFailure.InvalidEmail, e))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(PasswordResetException(PasswordResetFailure.TooManyRequests, e))
        } catch (e: FirebaseNetworkException) {
            Result.failure(PasswordResetException(PasswordResetFailure.NetworkIssue, e))
        } catch (e: Exception) {
            Result.failure(PasswordResetException(PasswordResetFailure.Unknown, e))
        }
    }

    override fun getAuthState(): AuthState {
        val user = auth.currentUser ?: return AuthState.SignedOut
        // isEmailVerified is the phone's last-known value. If it is stale, the verification screen
        // re-checks with the server and moves on by itself.
        return if (user.isEmailVerified) AuthState.Ready else AuthState.NeedsVerification
    }

    // The name is only for the "Welcome" message: never fail a login over it.
    // withTimeoutOrNull returns null on timeout instead of throwing.
    private suspend fun readProfileName(uid: String): String? =
        try {
            withTimeoutOrNull(10.seconds) {
                firestore.collection(FireStoreCollections.USERS).document(uid).get().await().getString("name")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    // A timeout becomes OUR error straight away, so no "catch CancellationException" lets it escape
    private suspend fun <T> withLoginTimeout(block: suspend () -> T): T =
        try {
            withTimeout(20.seconds) { block() }
        } catch (e: TimeoutCancellationException) {
            throw LoginException(LoginFailure.NetworkIssue, e)
        }
}
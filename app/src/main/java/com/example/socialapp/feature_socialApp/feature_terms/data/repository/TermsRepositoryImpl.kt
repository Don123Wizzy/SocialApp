package com.example.socialapp.feature_socialApp.feature_terms.data.repository


import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.TermsConfig
import com.example.socialapp.feature_socialApp.feature_terms.domain.repository.TermsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private const val TERMS_VERSION = "termsVersion"
private const val TERMS_ACCEPTED_AT = "termsAcceptedAt"

class TermsRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : TermsRepository {

    override suspend fun needsToAccept(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            val user = withTimeout(10.seconds) {
                firestore.collection(FireStoreCollections.USERS).document(uid).get().await()
            }
            // Only ask when the SERVER says so. Offline, nobody is locked out of the app.
            user.exists() && !user.metadata.isFromCache &&
                    (user.getLong(TERMS_VERSION) ?: 0L) < TermsConfig.CURRENT_VERSION
        } catch (e: TimeoutCancellationException) {      // must come before CancellationException
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false                                        // asked again the next time the app opens
        }
    }

    override suspend fun accept(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = firestore.collection(FireStoreCollections.USERS).document(uid)

        return try {
            withTimeout(15.seconds) {
                firestore.runTransaction { tx ->
                    tx.update(
                        userRef,
                        mapOf(
                            TERMS_VERSION to TermsConfig.CURRENT_VERSION,
                            TERMS_ACCEPTED_AT to FieldValue.serverTimestamp()
                        )
                    )
                    null
                }.await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
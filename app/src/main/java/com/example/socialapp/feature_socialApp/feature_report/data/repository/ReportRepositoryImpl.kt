package com.example.socialapp.feature_socialApp.feature_report.data.repository

import android.content.Context
import android.os.Build
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportException
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure
import com.example.socialapp.feature_socialApp.feature_report.domain.repository.ReportRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

class ReportRepositoryImpl @Inject constructor(
    private val auth : FirebaseAuth,
    private val firestore : FirebaseFirestore,
    @ApplicationContext private val context: Context   // only to read the app's version number
) : ReportRepository {

    override suspend fun submitReport(message: String): Result<Unit> {
        return try {
            // Who is sending? Always taken from the login, never passed in by a screen.
            val uid = auth.currentUser?.uid
                ?: return Result.failure(ReportException(ReportFailure.NotSignedIn))

            // The document that will be stored. The extra details help you reproduce a bug
            // ("it only happens on Android 12 on that phone") without asking the user.
            val report = mapOf(
                "userId" to uid,
                "message" to message,
                "createdAt" to FieldValue.serverTimestamp(),   // the server's clock, not the phone's
                "appVersion" to appVersion(),
                "androidVersion" to Build.VERSION.SDK_INT,
                "device" to "${Build.MANUFACTURER} ${Build.MODEL}"
            )

            // add() lets Firestore pick a new unique ID. Offline, this call would wait forever,
            // so we give it 10 seconds and then report a network problem.
            withTimeout(10.seconds) {
                firestore.collection(FireStoreCollections.REPORTS).add(report).await()
            }
            Result.success(Unit)

        } catch (e: TimeoutCancellationException) {
            // Must come BEFORE CancellationException, because it is a kind of CancellationException
            Result.failure(ReportException(ReportFailure.NetworkIssue, e))
        } catch (e: CancellationException) {
            // Cancellation means "the screen left", not "something failed". Swallowing it
            // would stop the coroutine from cancelling properly, so it is always rethrown.
            throw e
        } catch (e: FirebaseFirestoreException) {
            val failure = when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> ReportFailure.NetworkIssue
                else -> ReportFailure.Unknown
            }
            Result.failure(ReportException(failure, e))
        } catch (e: Exception) {
            Result.failure(ReportException(ReportFailure.Unknown, e))
        }
    }



    // The app's version, e.g. "1.0". If it can't be read, "unknown" is better than a crash.
    private fun appVersion(): String =
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
}
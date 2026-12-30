package com.example.socialapp.feature_socialApp.feature_settings.data

import android.content.Context
import com.example.socialapp.feature_socialApp.config.FireStoreCollections
import com.example.socialapp.feature_socialApp.config.FireStoreNotificationSettings
import com.example.socialapp.feature_socialApp.config.FireStoreSubCollections
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.NotificationSettings
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.ThemeMode
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.SettingsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

class SettingsRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    @ApplicationContext private val context : Context
) : SettingsRepository {

    // The current user's own document, where the switches live
    private fun settingsDoc(uid: String) =
        firestore.collection(FireStoreCollections.USERS).document(uid)
            .collection(FireStoreSubCollections.SETTINGS)
            .document(FireStoreNotificationSettings.DOC_ID)


    // A small private file on the phone where the theme choice is remembered
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    override fun getThemeMode(): ThemeMode =
        // valueOf throws if nothing is saved yet (or the text is unknown); runCatching turns that into SYSTEM
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, "") ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)



    private companion object { const val KEY_THEME = "theme_mode" }

    override fun observeNotificationSettings(): Flow<NotificationSettings> {
        val uid = auth.currentUser?.uid ?: return flowOf(NotificationSettings())

        // Every time the user document changes, read the three switches again.
        // "?: true" is the rule: a missing field means "on".
        return settingsDoc(uid).snapshots().map { doc ->
            NotificationSettings(
                follows = doc.getBoolean(FireStoreNotificationSettings.NOTIFY_FOLLOWS) ?: true,
                likes = doc.getBoolean(FireStoreNotificationSettings.NOTIFY_LIKES) ?: true,
                comments = doc.getBoolean(FireStoreNotificationSettings.NOTIFY_COMMENTS) ?: true
            )
        }.distinctUntilChanged()   // ignore a snapshot that didn't change any switch
    }

    override suspend fun setNotificationEnabled(
        type: NotificationType,
        enabled: Boolean
    ): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Not signed in"))

            // Which field belongs to this type of notification?
            val field = when (type) {
                NotificationType.FOLLOW -> FireStoreNotificationSettings.NOTIFY_FOLLOWS
                NotificationType.LIKE -> FireStoreNotificationSettings.NOTIFY_LIKES
                NotificationType.COMMENT, NotificationType.REPLY -> FireStoreNotificationSettings.NOTIFY_COMMENTS
            }

            // merge = change only this field, leave the rest of the user document alone
            withTimeout(10.seconds) {
                settingsDoc(uid).set(mapOf(field to enabled), SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e   // note: TimeoutCancellationException is a CancellationException too
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
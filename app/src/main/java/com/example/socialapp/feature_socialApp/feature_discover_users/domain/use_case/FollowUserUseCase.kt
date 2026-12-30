package com.example.socialapp.feature_socialApp.feature_discover_users.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository.DiscoverUserRepository
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

class FollowUserUseCase @Inject constructor(
    private val discoverUserRepository: DiscoverUserRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(targetUserId: String) {
        val newlyFollowed = discoverUserRepository.followUser(targetUserId)

        // Only after the follow succeeded, and only if it was a real new follow
        if (newlyFollowed) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.FOLLOW,
                    targetUserId = targetUserId
                ).onFailure { Log.w("FollowUserUseCase", "Notification not created", it) }
            }
        }
    }
}
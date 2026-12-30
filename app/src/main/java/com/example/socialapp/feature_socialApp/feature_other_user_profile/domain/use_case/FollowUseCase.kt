package com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

class FollowUseCase @Inject constructor(
    private val otherUserProfileRepository: OtherUserProfileRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(otherUserId: String) {
        val newlyFollowed = otherUserProfileRepository.follow(otherUserId)

        if (newlyFollowed) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.FOLLOW,
                    targetUserId = otherUserId
                ).onFailure { Log.w("FollowUseCase", "Notification not created", it) }
            }
        }
    }
}
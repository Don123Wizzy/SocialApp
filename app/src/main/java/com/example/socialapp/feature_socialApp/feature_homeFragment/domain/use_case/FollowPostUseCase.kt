package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject


//This means follow the user not post I meant FollowUserUseCase
class FollowPostUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(targetUserId: String) {
        val newlyFollowed = homeFeedRepository.followPost(targetUserId)

        if (newlyFollowed) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.FOLLOW,
                    targetUserId = targetUserId
                ).onFailure { Log.w("FollowPostUseCase", "Notification not created", it) }
            }
        }
    }
}
package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.use_case

import android.util.Log
import com.example.socialapp.data.Post
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

class LikePostUseCase @Inject constructor(
    private val homeFeedRepository: HomeFeedRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(postId: String): Result<Boolean> {
        val result = homeFeedRepository.likePost(postId)


        // Only a real like (not an unlike, not a failure) creates a notification
        if (result.getOrNull() == true) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.LIKE,
                    postId = postId
                ).onFailure { Log.w("LikePostUseCase", "Notification not created", it) }
            }
        }
        return result
    }
}
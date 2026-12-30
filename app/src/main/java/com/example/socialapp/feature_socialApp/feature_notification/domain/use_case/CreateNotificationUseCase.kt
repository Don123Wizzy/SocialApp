package com.example.socialapp.feature_socialApp.feature_notification.domain.use_case

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.repository.NotificationRepository
import javax.inject.Inject

class CreateNotificationUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    suspend operator fun invoke(
        type: NotificationType,
        targetUserId: String? = null,
        postId: String? = null,
        commentId: String? = null,
        replyId: String? = null
    ): Result<Unit> = notificationRepository.createNotification(
        type, targetUserId, postId, commentId
    )
}
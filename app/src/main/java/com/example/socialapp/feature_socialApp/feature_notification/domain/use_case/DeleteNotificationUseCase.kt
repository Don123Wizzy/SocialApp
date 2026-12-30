package com.example.socialapp.feature_socialApp.feature_notification.domain.use_case

import com.example.socialapp.feature_socialApp.feature_notification.domain.repository.NotificationRepository
import javax.inject.Inject

class DeleteNotificationUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    suspend operator fun invoke(notificationId: String): Result<Unit> {
        return notificationRepository.deleteNotification(notificationId)
    }

}
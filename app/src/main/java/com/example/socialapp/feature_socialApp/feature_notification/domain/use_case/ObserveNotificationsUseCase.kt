package com.example.socialapp.feature_socialApp.feature_notification.domain.use_case

import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationItem
import com.example.socialapp.feature_socialApp.feature_notification.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveNotificationsUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    operator fun invoke(): Flow<List<NotificationItem>> {
        return notificationRepository.observeNotifications()
    }

}
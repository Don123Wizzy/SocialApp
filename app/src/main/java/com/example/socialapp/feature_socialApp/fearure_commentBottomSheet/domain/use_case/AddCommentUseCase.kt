package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentRules
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

class AddCommentUseCase @Inject constructor(
    private val commentRepository: CommentRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(documentId: String, comment: String) {
        val text = CommentRules.normalize(comment)
        if (text.isEmpty() || text.length > CommentRules.MAX_LENGTH) return
        val commentId = commentRepository.addComment(documentId, comment)

        // Only after the comment was saved
        if (commentId != null) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.COMMENT,
                    postId = documentId,
                    commentId = commentId
                ).onFailure { Log.w("AddCommentUseCase", "Notification not created", it) }
            }
        }
    }
}
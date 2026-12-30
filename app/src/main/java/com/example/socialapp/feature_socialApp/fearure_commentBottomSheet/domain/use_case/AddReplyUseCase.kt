package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.use_case

import android.util.Log
import com.example.socialapp.feature_socialApp.di.ApplicationScope
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentException
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentFailure
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model.CommentRules
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.example.socialapp.feature_socialApp.feature_notification.domain.model.NotificationType
import com.example.socialapp.feature_socialApp.feature_notification.domain.use_case.CreateNotificationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

// AddReplyUseCase.kt (replace)
class AddReplyUseCase @Inject constructor(
    private val commentRepository: CommentRepository,
    private val createNotificationUseCase: CreateNotificationUseCase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend operator fun invoke(
        postId: String, parentId: String, rawText: String,
        replyToName: String?, replyToUserId: String?,   // for the "@name" in the text
        answeredUserId: String?                         // who to notify: the author of what was answered
    ): Result<String> {
        val text = CommentRules.normalize(rawText)
        if (text.isEmpty()) return Result.failure(CommentException(CommentFailure.EmptyText))
        if (text.length > CommentRules.MAX_LENGTH) return Result.failure(CommentException(CommentFailure.TooLong))

        val result = commentRepository.addReply(postId, parentId, text, replyToName, replyToUserId)

        // Only after the reply was saved. A notification failure must never undo or fail the reply.
        val replyId = result.getOrNull()
        if (replyId != null && answeredUserId != null) {
            appScope.launch {
                createNotificationUseCase(
                    type = NotificationType.REPLY, targetUserId = answeredUserId,
                    postId = postId, commentId = parentId, replyId = replyId
                ).onFailure { Log.w("AddReplyUseCase", "Notification not created", it) }
            }
        }
        return result
    }
}
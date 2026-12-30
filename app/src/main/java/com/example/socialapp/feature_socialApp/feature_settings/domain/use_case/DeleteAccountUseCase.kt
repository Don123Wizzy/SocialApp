package com.example.socialapp.feature_socialApp.feature_settings.domain.use_case

import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountException
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.DeletionProgress
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.DeletionStep
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountDeletionRepository
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

// DeleteAccountUseCase.kt
class DeleteAccountUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val deletionRepository: AccountDeletionRepository
) {
    operator fun invoke(): Flow<DeletionProgress> = flow {
        // Step 0: write the marker FIRST. If the app dies from here on, the next launch knows.
        accountRepository.markDeletionPending()

        // The order matters: other people's views first, the profile next to last, the login last
        val steps = listOf<Pair<DeletionStep, suspend () -> Unit>>(
            DeletionStep.NOTIFICATIONS_SENT to { deletionRepository.deleteNotificationsCausedByUser() },
            DeletionStep.FOLLOWING to { deletionRepository.removeFollowing() },
            DeletionStep.FOLLOWERS to { deletionRepository.removeFollowers() },
            DeletionStep.POSTS to { deletionRepository.deleteOwnPosts() },
            DeletionStep.COMMENTS to { deletionRepository.deleteOwnComments() },
            DeletionStep.LIKES to { deletionRepository.deleteOwnLikes() },
            DeletionStep.CONVERSATIONS to { deletionRepository.deleteConversations() },
            DeletionStep.OWN_DATA to { deletionRepository.deleteOwnData() },
            DeletionStep.REPORTS to { deletionRepository.deleteReports() },
            DeletionStep.PRESENCE to { deletionRepository.deletePresence() },
            DeletionStep.PROFILE to { deletionRepository.deleteProfile() },
            DeletionStep.ACCOUNT to { accountRepository.deleteAuthAccount().getOrThrow() },


        )
        // A guard for whoever edits this list next: nothing may come after the login is deleted
        check(steps.last().first == DeletionStep.ACCOUNT) { "ACCOUNT must be the last step" }

        for ((index, entry) in steps.withIndex()) {
            val (step, action) = entry
            emit(DeletionProgress.Running(step, number = index + 1, total = steps.size))
            try {
                action()
            } catch (e: CancellationException) {
                throw e   // the screen went away: stop quietly. The marker is still there.
            } catch (e: Exception) {
                // Stop at the first failure. The marker stays, so Retry can finish the job.
                emit(DeletionProgress.Failed(step, (e as? AccountException)?.failure ?: AccountFailure.Unknown))
                return@flow
            }
        }

        // Step 12 (in the screen: Google sign-out and going to Login). Here we only clear the marker.
        accountRepository.clearDeletionPending()
        emit(DeletionProgress.Done)
    }
}
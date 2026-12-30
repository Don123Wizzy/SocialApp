package com.example.socialapp.feature_socialApp.feature_communication.domain.use_case

import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveOtherUserAccountUseCase @Inject constructor(
    private val communicationRepository: CommunicationRepository
) {
    operator fun invoke(userId: String): Flow<Boolean> =
        communicationRepository.observeOtherUserAccountExists(userId)
}
package com.example.socialapp.feature_socialApp.feature_terms.domain.use_case

import com.example.socialapp.feature_socialApp.feature_terms.domain.repository.TermsRepository
import javax.inject.Inject

class AcceptTermsUseCase @Inject constructor(private val repository: TermsRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.accept()
}
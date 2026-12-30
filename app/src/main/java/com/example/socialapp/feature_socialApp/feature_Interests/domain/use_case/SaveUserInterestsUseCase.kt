package com.example.socialapp.feature_socialApp.feature_Interests.domain.use_case

import com.example.socialapp.feature_socialApp.feature_Interests.domain.repository.InterestRepository
import com.example.socialapp.feature_socialApp.feature_Interests.presentation.Interest
import javax.inject.Inject

class SaveUserInterestsUseCase @Inject constructor(
    private val interestRepository: InterestRepository

) {
    suspend operator fun invoke (interests: Set<Interest>){
       interestRepository.saveUserInterests(interests)
    }
}
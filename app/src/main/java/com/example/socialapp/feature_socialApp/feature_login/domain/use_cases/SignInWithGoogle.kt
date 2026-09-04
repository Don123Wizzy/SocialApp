package com.example.socialapp.feature_socialApp.feature_login.domain.use_cases



import com.example.socialapp.feature_socialApp.feature_login.domain.model.GoogleUserNameAndProfile
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import javax.inject.Inject

class SignInWithGoogle @Inject constructor(
    val repository: LoginRepository
) {

    // This place handles business and validation logic
    suspend operator fun invoke(idToken: String?): Result<GoogleUserNameAndProfile> {
        return if (idToken != null){
            repository.googleIdTokenReceiver(idToken)
        }else{
            Result.failure<GoogleUserNameAndProfile>(Exception("Email or password cannot be empty"))
        }
    }
}
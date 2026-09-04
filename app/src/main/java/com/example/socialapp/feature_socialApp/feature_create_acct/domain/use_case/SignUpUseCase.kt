package com.example.socialapp.feature_socialApp.feature_create_acct.domain.use_case

import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.CreateAcctModel
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository.CreateAcctRepository
import javax.inject.Inject

class SignUpUseCase @Inject constructor(
    val createAcctRepository : CreateAcctRepository
) {

    suspend operator fun invoke ( fullName :String, email: String, password : String, confirmPassword: String) : Result<CreateAcctModel> {
        return if (email.isNotEmpty() && password.isNotEmpty() && confirmPassword.isNotEmpty() && password == confirmPassword){
            createAcctRepository.createAcct(fullName, email, password)
        }else{
             Result.failure(Exception("Invalid Input"))
        }

    }
}
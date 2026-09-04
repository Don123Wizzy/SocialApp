package com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository

import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.CreateAcctModel

interface CreateAcctRepository {
    suspend fun createAcct(fullName: String, email: String, password: String ) : Result<CreateAcctModel>
}
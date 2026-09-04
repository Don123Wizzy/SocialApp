package com.example.socialapp.preferences

import android.content.Context
import com.example.socialapp.data.Users
import androidx.core.content.edit

class UserPref(context : Context){

    val pref = context.getSharedPreferences("williams_sharedPref", Context.MODE_PRIVATE)

    fun savedPref(user : Users?){
        pref.edit {
            putString("email", user?.email)
            putString("userProfileImage", user?.userProfileImage)
            putString("googleName",user?.name)
        }
    }

    fun readPref(): Users?{
        val williams = pref.getString("userProfileImage", null)
        val esther = pref.getString("email",null) ?: ""
        val daniel = pref.getString("googleName", null) ?: ""
        return Users(userProfileImage = williams, email = esther, name = daniel)
    }

    fun delete(){
        pref.edit { clear() }
    }

}
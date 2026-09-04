package com.example.socialapp

import android.app.Application
import android.util.Log
import com.example.socialapp.preferences.UserPref
import com.example.socialapp.utils.UserSession

class MyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val savedUser = UserPref(this).readPref()
        Log.d("initial_shared_ref", savedUser.toString())
        UserSession.currentUser = savedUser
    }
}
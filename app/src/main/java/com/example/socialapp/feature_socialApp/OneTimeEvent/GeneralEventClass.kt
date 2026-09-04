package com.example.socialapp.feature_socialApp.OneTimeEvent

open class GeneralEventClass<out T>(private val content : T) {

    private var hasBeenHandled = false

    fun ifContentHasBeenHandled() : T?{
        return if (!hasBeenHandled) { // This runs for the first time
            hasBeenHandled = true
            content
        }else{
            null
        }

    }
}

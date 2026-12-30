package com.example.socialapp.feature_socialApp.feature_homeFragment.domain.model

// PostRules.kt: the rules for post text, in one place
object PostRules {
    const val MAX_LENGTH = 5000
    fun normalize(raw: String): String = raw.trim()
}
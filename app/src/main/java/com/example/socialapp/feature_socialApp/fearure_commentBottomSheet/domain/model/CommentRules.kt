package com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.model


// The rules for comment text, in one place. The screen reads the same number.
object CommentRules {
    const val MAX_LENGTH = 5000
    fun normalize(raw: String): String = raw.trim()   // spaces around the text don't count
}
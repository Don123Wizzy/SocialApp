package com.example.socialapp.feature_socialApp.feature_login.domain.util

// EmailValidator.kt
// A plain-Kotlin check, so the domain layer needs no Android classes.
// It only checks the SHAPE of an address ("a@b.com"). It can't prove the owner exists:
// that is what the verification email is for.
object EmailValidator {

    //Regex defines the expected email structure.
    private val shape = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

    // Spaces around the address don't count, and capitals don't matter

    //normalize() cleans up the email.
    fun normalize(raw: String): String = raw.trim().lowercase()

    // isValid() checks whether the email follows that structure.
    fun isValid(raw: String): Boolean {
        val email = normalize(raw)
        return email.length <= 254 && shape.matches(email)
    }
}
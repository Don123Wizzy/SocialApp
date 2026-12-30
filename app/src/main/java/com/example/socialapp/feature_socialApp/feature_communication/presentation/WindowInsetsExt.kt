package com.example.socialapp.feature_socialApp.feature_communication.presentation

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Keep your existing `package ...` line at the top of this file.

/**
 * Edge-to-edge helper used by ChatActivity and MediaComposeActivity (it was
 * copy-pasted in both). Pads the view for the status bar and for whichever of
 * navigation bar / keyboard is taller.
 */
fun View.applySystemBarsAndImePadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

        view.setPadding(
            view.paddingLeft,
            systemBars.top,
            view.paddingRight,
            maxOf(systemBars.bottom, ime.bottom)
        )
        insets
    }
}
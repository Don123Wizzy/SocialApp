package com.example.socialapp.feature_socialApp.feature_terms.presentation

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.socialapp.feature_socialApp.feature_terms.domain.use_case.NeedsToAcceptTermsUseCase
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.jvm.java

// Opens the terms screen on top of [activity] if this person still has to agree
class TermsGate @Inject constructor(
    private val needsToAcceptTerms: NeedsToAcceptTermsUseCase
) {
    fun check(activity: AppCompatActivity) {
        activity.lifecycleScope.launch {
            if (needsToAcceptTerms()) {
                activity.startActivity(
                    Intent(activity, TermsScreen::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)     // never two copies
                )
            }
        }
    }
}
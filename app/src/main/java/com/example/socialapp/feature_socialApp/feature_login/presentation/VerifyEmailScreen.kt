package com.example.socialapp.feature_socialApp.feature_login.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.VerifyEmailScreenBinding
import com.example.socialapp.feature_socialApp.feature_completeProfile.presentation.CompleteProfileScreen
import com.example.socialapp.feature_socialApp.feature_create_acct.presentation.CreateAcctScreen
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.jvm.java

// VerifyEmailScreen.kt
@AndroidEntryPoint
class VerifyEmailScreen : AppCompatActivity() {

    private lateinit var binding: VerifyEmailScreenBinding
    private val viewModel: VerifyEmailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = VerifyEmailScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, bars.bottom)
            insets
        }
        supportActionBar?.hide()

        binding.btnVerified.setOnClickListener { viewModel.onEvents(VerifyEmailEvent.CheckClicked) }
        binding.btnResend.setOnClickListener { viewModel.onEvents(VerifyEmailEvent.ResendClicked) }
        binding.btnDifferentEmail.setOnClickListener { confirmDifferentEmail() }
        binding.btnSignOut.setOnClickListener { viewModel.onEvents(VerifyEmailEvent.SignOutClicked) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.events.collect { handleUiEvent(it) } }
                // While this screen is visible: check right away (the user may just have come back
                // from the email app) and then every few seconds (they may have used another device).
                launch {
                    while (true) {
                        viewModel.onEvents(VerifyEmailEvent.AutoCheck)
                        delay(AUTO_CHECK_MS)
                    }
                }
            }
        }
    }

    private fun render(state: VerifyEmailState) {
        binding.tvVerifyIntro.text = getString(R.string.verify_intro, state.email)

        binding.btnVerified.text = when {
            state.isBusy -> getString(R.string.verify_preparing)
            state.isChecking -> ""
            else -> getString(R.string.verify_check)
        }
        binding.verifyProgress.isVisible = state.isChecking
        binding.btnVerified.isEnabled = !state.isChecking && !state.isBusy

        binding.btnResend.text = if (state.resendCooldownSeconds > 0)
            getString(R.string.verify_resend_in, state.resendCooldownSeconds)
        else getString(R.string.verify_resend)
        binding.btnResend.isEnabled =
            !state.isResending && state.resendCooldownSeconds == 0 && !state.isBusy

        binding.btnDifferentEmail.isEnabled = !state.isBusy
        binding.btnSignOut.isEnabled = !state.isBusy

        binding.tvVerifyMessage.isVisible = state.message != null
        state.message?.let { binding.tvVerifyMessage.setText(messageText(it)) }
    }

    // Deleting an account needs a second tap, with the consequence spelled out
    private fun confirmDifferentEmail() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.verify_different_title)
            .setMessage(R.string.verify_different_message)
            .setPositiveButton(R.string.verify_different_confirm) { _, _ ->
                viewModel.onEvents(VerifyEmailEvent.UseDifferentEmailConfirmed)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun handleUiEvent(event: VerifyEmailUiEvent) {
        val target = when (event) {
            VerifyEmailUiEvent.ContinueToOnboarding -> CompleteProfileScreen::class.java
            VerifyEmailUiEvent.ContinueToMain -> MainActivity::class.java
            VerifyEmailUiEvent.GoToSignUp -> CreateAcctScreen::class.java
            VerifyEmailUiEvent.GoToLogin -> LoginScreen::class.java
        }
        // Clear the history: Back from the next screen must not return to "Check your inbox"
        startActivity(
            Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

    private fun messageText(message: VerifyMessage): Int = when (message) {
        VerifyMessage.NotVerifiedYet -> R.string.verify_msg_not_yet
        VerifyMessage.ResendSent -> R.string.verify_msg_resent
        VerifyMessage.TooManyRequests -> R.string.verify_msg_too_many
        VerifyMessage.NetworkIssue -> R.string.verify_msg_network
        VerifyMessage.Unknown -> R.string.verify_msg_generic
    }

    private companion object { const val AUTO_CHECK_MS = 5_000L }
}
package com.example.socialapp.feature_socialApp.feature_settings.presentation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cloudinary.api.exceptions.ApiException
import com.example.socialapp.R
import com.example.socialapp.databinding.DeleteAccountScreenBinding
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.SignInMethod
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import android.text.Editable
import android.text.TextWatcher
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.widget.addTextChangedListener
import com.example.socialapp.feature_socialApp.feature_login.presentation.LoginScreen
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.AccountFailure
import com.example.socialapp.feature_socialApp.feature_settings.domain.model.DeletionStep
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions

@AndroidEntryPoint
class DeleteAccountScreen : AppCompatActivity() {

    private lateinit var binding: DeleteAccountScreenBinding
    private val viewModel: DeleteAccountViewModel by viewModels()

    // True when the app found a deletion that never finished and sent the user here
    private val isResume: Boolean by lazy { intent.getBooleanExtra(EXTRA_RESUME, false) }

    // The same Google sign-in your LoginScreen uses, only here to prove who the user is
    private val googleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult   // user backed out
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                .getResult(ApiException::class.java)
            val token = account.idToken
            if (token != null) viewModel.onEvents(DeleteAccountEvent.GoogleTokenReceived(token))
            else Snackbar.make(binding.root, R.string.delete_google_failed, Snackbar.LENGTH_LONG).show()
        } catch (e: ApiException) {
            Snackbar.make(binding.root, R.string.delete_google_failed, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DeleteAccountScreenBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, bars.bottom)
            insets
        }
        supportActionBar?.hide()

        setUpClicks()
        setUpBackButton()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.events.collect { handleUiEvent(it) } }
            }
        }
    }

    private fun setUpClicks() {
        binding.etPassword.addTextChangedListener {
            viewModel.onEvents(DeleteAccountEvent.PasswordChanged(it.toString()))
        }
        binding.btnDeleteConfirm.setOnClickListener {
            when (viewModel.uiState.value.signInMethod) {
                SignInMethod.GOOGLE -> googleLauncher.launch(googleClient().signInIntent)
                else -> viewModel.onEvents(DeleteAccountEvent.ConfirmWithPassword)
            }
        }
        binding.btnRetry.setOnClickListener { viewModel.onEvents(DeleteAccountEvent.Retry) }
        // After a half-finished deletion there is nothing to go back to, so no Cancel
        binding.btnCancel.isVisible = !isResume
        binding.btnCancel.setOnClickListener { finish() }
    }

    // Back is blocked while the deletion runs, because leaving mid-way would strand a half-deleted account
    private fun setUpBackButton() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    viewModel.uiState.value.stage == DeleteAccountStage.RUNNING -> Unit
                    isResume -> finishAffinity()   // close the app: the deletion is still pending
                    else -> finish()
                }
            }
        })
    }

    // Draws the current state. Runs every time the state changes.
    private fun render(state: DeleteAccountState) {
        val confirming = state.stage == DeleteAccountStage.CONFIRM
        binding.confirmContainer.isVisible = confirming
        binding.progressContainer.isVisible = !confirming

        // Keep the screen awake while deleting, so the phone doesn't sleep mid-way
        if (state.stage == DeleteAccountStage.RUNNING) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (confirming) renderConfirm(state) else renderProgress(state)
    }

    private fun renderConfirm(state: DeleteAccountState) {
        val usesPassword = state.signInMethod != SignInMethod.GOOGLE

        binding.tvDeleteTitle.setText(if (isResume) R.string.delete_resume_title else R.string.delete_title)
        binding.tvDeleteIntro.setText(if (isResume) R.string.delete_resume_intro else R.string.delete_intro)

        binding.passwordLayout.isVisible = usesPassword
        if (binding.etPassword.text.toString() != state.password) binding.etPassword.setText(state.password)

        binding.btnDeleteConfirm.setText(
            when {
                !usesPassword -> R.string.delete_confirm_google
                isResume -> R.string.delete_finish
                else -> R.string.delete_confirm
            }
        )
        // The button stays off while checking, and (for email) until a password is typed
        binding.btnDeleteConfirm.isEnabled =
            !state.isVerifying && (!usesPassword || state.password.isNotBlank())
        binding.verifyProgressBar.isVisible = state.isVerifying
        binding.btnDeleteConfirm.alpha = if (state.isVerifying) 0.6f else 1f

        val error = state.verifyError
        binding.tvVerifyError.isVisible = error != null
        if (error != null) binding.tvVerifyError.setText(verifyErrorText(error))
    }

    private fun renderProgress(state: DeleteAccountState) {
        val running = state.stage == DeleteAccountStage.RUNNING

        binding.tvProgressTitle.setText(if (running) R.string.delete_running_title else R.string.delete_failed_title)
        binding.tvKeepOpen.isVisible = running
        binding.btnRetry.isVisible = !running
        binding.deleteProgress.max = state.stepTotal.coerceAtLeast(1)
        // Steps FINISHED so far: the one running now isn't counted yet
        binding.deleteProgress.setProgressCompat((state.stepNumber - 1).coerceAtLeast(0), true)

        if (running) {
            val label = state.runningStep?.let { getString(stepLabel(it)) }.orEmpty()
            binding.tvProgressDetail.text =
                getString(R.string.delete_step_progress, state.stepNumber, state.stepTotal, label)
        } else {
            val failure = state.failure
            binding.tvProgressDetail.text = if (failure == AccountFailure.RecentLoginRequired) {
                getString(R.string.delete_recent_login)
            } else {
                // Which step stopped it, plus the reason in plain words
                val step = state.failedStep?.let { getString(stepLabel(it)) }.orEmpty()
                getString(R.string.delete_failed_at, step) + "\n" +
                        getString(verifyErrorText(failure ?: AccountFailure.Unknown))
            }
            binding.btnRetry.setText(
                if (failure == AccountFailure.RecentLoginRequired) R.string.delete_confirm_again
                else R.string.delete_retry
            )
        }
    }

    private fun handleUiEvent(event: DeleteAccountUiEvent) {
        when (event) {
            DeleteAccountUiEvent.Finished -> {
                // Step 12: forget the Google account, then go to Login with nothing to go back to
                googleClient().signOut()
                Toast.makeText(this, R.string.delete_done, Toast.LENGTH_LONG).show()
                startActivity(
                    Intent(this, LoginScreen::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            }
            // DeleteAccountScreen.handleUiEvent: add a branch
            DeleteAccountUiEvent.SignedOut -> {
                googleClient().signOut()
                Toast.makeText(this, R.string.delete_signed_out, Toast.LENGTH_LONG).show()
                startActivity(
                    Intent(this, LoginScreen::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            }
        }
    }

    private fun googleClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(this, gso)
    }

    private fun verifyErrorText(failure: AccountFailure): Int = when (failure) {
        AccountFailure.WrongCredentials -> R.string.delete_error_wrong_password
        AccountFailure.WrongAccount -> R.string.delete_error_wrong_account
        AccountFailure.TooManyAttempts -> R.string.delete_error_too_many
        AccountFailure.NetworkIssue -> R.string.delete_error_network
        else -> R.string.delete_error_generic
    }

    private fun stepLabel(step: DeletionStep): Int = when (step) {
        DeletionStep.NOTIFICATIONS_SENT -> R.string.delete_step_notifications_sent
        DeletionStep.FOLLOWING -> R.string.delete_step_following
        DeletionStep.FOLLOWERS -> R.string.delete_step_followers
        DeletionStep.POSTS -> R.string.delete_step_posts
        DeletionStep.COMMENTS -> R.string.delete_step_comments
        DeletionStep.LIKES -> R.string.delete_step_likes
        DeletionStep.CONVERSATIONS -> R.string.delete_step_conversations
        DeletionStep.OWN_DATA -> R.string.delete_step_own_data
        DeletionStep.PRESENCE -> R.string.delete_step_presence
        DeletionStep.PROFILE -> R.string.delete_step_profile
        DeletionStep.ACCOUNT -> R.string.delete_step_account
        DeletionStep.REPORTS -> R.string.delete_step_reports
    }

    companion object {
        private const val EXTRA_RESUME = "resume"

        // resume = true when the app found an unfinished deletion at startup
        fun createIntent(context: Context, resume: Boolean) =
            Intent(context, DeleteAccountScreen::class.java).putExtra(EXTRA_RESUME, resume)
    }
}
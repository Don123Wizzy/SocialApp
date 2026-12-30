package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.AccountCreateBinding
import com.example.socialapp.feature_socialApp.feature_completeProfile.presentation.CompleteProfileScreen
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.model.SignUpFailure
import com.example.socialapp.feature_socialApp.feature_login.presentation.LoginScreen
import com.example.socialapp.feature_socialApp.feature_login.presentation.VerifyEmailScreen
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CreateAcctScreen : AppCompatActivity() {
    private lateinit var binding: AccountCreateBinding
    private val viewModel: CreateAcctViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = AccountCreateBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()
        // for every word the user types the viewmodel update the state
        // I set a text watcher to observe and then pass in the instance of the viewModel to update the state

        binding.etFullName1.addTextChangedListener { fullNameText ->
            viewModel.onEvents(CreateAcctEvents.FullName(fullNameText.toString()))
            //check your sealed lass the FullName is a data lass that requires an a parameter. Go check now
            // That parameter is passed to the event function in viewModel lass which we then use to update the state
        }

        binding.etEmailCreate1.addTextChangedListener { emailText ->
            viewModel.onEvents(CreateAcctEvents.Email(emailText.toString()))
        }

        binding.etPassword1.addTextChangedListener { passwordText ->
            viewModel.onEvents(CreateAcctEvents.Password(passwordText.toString()))
        }

        binding.etConfirmPassword1.addTextChangedListener { confirmPasswordText ->
            viewModel.onEvents(CreateAcctEvents.ConfirmPassword(confirmPasswordText.toString()))
        }
        binding.tvBackToLogin.setOnClickListener {
            viewModel.onEvents(CreateAcctEvents.OneTimeEvents.BackToLogin)
        }

        binding.btnSignUpCreate.setOnClickListener {
            viewModel.onEvents(
                CreateAcctEvents.SignUp(
                    viewModel.state.value.fullName,
                    viewModel.state.value.email,
                    viewModel.state.value.password,
                    viewModel.state.value.confirmPassword
                )
            )

        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        // Your existing four "put the text back" lines stay exactly as they are
                        if (binding.etFullName1.text.toString() != state.fullName) binding.etFullName1.setText(state.fullName)
                        if (binding.etEmailCreate1.text.toString() != state.email) binding.etEmailCreate1.setText(state.email)
                        if (binding.etPassword1.text.toString() != state.password) binding.etPassword1.setText(state.password)
                        if (binding.etConfirmPassword1.text.toString() != state.confirmPassword) binding.etConfirmPassword1.setText(state.confirmPassword)

                        // Each problem appears under the field it belongs to. A null error removes it.
                        binding.etFullName.error =
                            if (state.error == SignUpFailure.InvalidName) getString(R.string.signup_error_name) else null
                        binding.etEmailCreate.error = when (state.error) {
                            SignUpFailure.InvalidEmail -> getString(R.string.signup_error_email)
                            SignUpFailure.EmailAlreadyInUse -> getString(R.string.signup_error_email_in_use)
                            else -> null
                        }
                        binding.etPasswordCreate.error =
                            if (state.error == SignUpFailure.WeakPassword) getString(R.string.signup_error_weak_password) else null
                        binding.etConfirmPassword.error =
                            if (state.error == SignUpFailure.PasswordMismatch) getString(R.string.signup_error_mismatch) else null

                        // While waiting: a spinner replaces the label, and the button can't be tapped again
                        binding.signUpProgress.isVisible = state.isLoading
                        binding.btnSignUpCreate.isEnabled = !state.isLoading
                        binding.btnSignUpCreate.alpha = if (state.isLoading) 0.6f else 1f
                        binding.btnSignUpCreate.text = if (state.isLoading) "" else getString(R.string.signup_button)
                    }
                }
                launch {
                    viewModel.events.collect { events ->
                        when (events) {
                            is CreateAcctEvents.OneTimeEvents.NavigateToVerifyEmail -> {
                                // Clear the history, so Back never returns to the sign-up form
                                startActivity(
                                    Intent(this@CreateAcctScreen, VerifyEmailScreen::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                            }
                            is CreateAcctEvents.OneTimeEvents.BackToLogin ->
                                startActivity(Intent(this@CreateAcctScreen, LoginScreen::class.java))
                            is CreateAcctEvents.OneTimeEvents.ShowFailure -> {
                                if (events.failure == SignUpFailure.Timeout) {
                                    showTimeoutDialog()          // two possible outcomes, so it gets a dialog, not a passing message
                                } else {
                                    val message = when (events.failure) {
                                        SignUpFailure.TooManyRequests -> R.string.signup_error_too_many
                                        SignUpFailure.NetworkIssue -> R.string.signup_error_network
                                        else -> R.string.signup_error_generic
                                    }
                                    Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }


    }

    // A timeout is ambiguous: the account may have been created even though we never heard back.
    // So the user gets both ways forward.
    private fun showTimeoutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.signup_timeout_title)
            .setMessage(R.string.signup_timeout_message)
            .setPositiveButton(R.string.signup_timeout_login) { _, _ ->
                viewModel.onEvents(CreateAcctEvents.OneTimeEvents.BackToLogin)
            }
            .setNegativeButton(R.string.signup_timeout_retry, null)
            .show()
    }
}
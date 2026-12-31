package com.example.socialapp.feature_socialApp.feature_login.presentation

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.LoginBinding
import com.example.socialapp.feature_socialApp.feature_completeProfile.presentation.CompleteProfileScreen
import com.example.socialapp.feature_socialApp.feature_create_acct.presentation.CreateAcctScreen
import com.example.socialapp.feature_socialApp.feature_login.domain.model.AuthState
import com.example.socialapp.feature_socialApp.feature_login.domain.model.LoginFailure
import com.example.socialapp.feature_socialApp.feature_settings.presentation.DeleteAccountScreen
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LoginScreen : AppCompatActivity() {


    private lateinit var binding: LoginBinding
    private val viewModel: LoginViewModel by viewModels()
    var googleToken: String? = null


    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val googleIntentAsyncResult = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = googleIntentAsyncResult.getResult(ApiException::class.java)
                googleToken = account.idToken
                viewModel.onEvents(LoginEvents.SignInWithGoogleClicked(googleToken))


            } catch (e: ApiException) {
                Toast.makeText(this, R.string.login_google_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Sends the user to finish the deletion instead of into the app
    private fun openDeletionResume() {
        startActivity(DeleteAccountScreen.createIntent(this, resume = true))
        finish()
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        splashScreen.setKeepOnScreenCondition { viewModel.state.value.authState == null }

        super.onCreate(savedInstanceState)

        binding = LoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge()

        supportActionBar?.hide()
        binding.tvForgotPassword.setOnClickListener {
            // Hand over whatever is already typed in the email box
            ForgotPasswordSheet.newInstance(binding.etEmail1.text.toString())
                .show(supportFragmentManager, "ForgotPasswordSheet")
        }

        binding.tvCreateAnAcct.setOnClickListener {
            viewModel.onEvents(LoginEvents.OneTimeEvents.CreateAcct)
        }

        binding.etEmail1.addTextChangedListener { emailText ->
            viewModel.onEvents(LoginEvents.UserEmail(emailText.toString()))
        }
        binding.etPassword1.addTextChangedListener { passwordText ->
            viewModel.onEvents(LoginEvents.UserPassword(passwordText.toString()))
        }

        binding.btnLogin.setOnClickListener {
            viewModel.onEvents(
                LoginEvents.LoginClicked(
                    viewModel.state.value.email,
                    viewModel.state.value.password
                )
            )
        }

        binding.btnSignInWithGoogle.setOnClickListener {
            // This is the custom reuest from app to google
            // It includes the googleToken
            // It includes the email of user (where an email dialog containing various emails pops out and then the user an pik any of his google email to login with)
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build()

            val googleSignInClient = GoogleSignIn.getClient(this, gso)
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)

        }





        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        if (binding.etEmail1.text.toString() != state.email) {
                            binding.etEmail1.setText(state.email)
                        }
                        if (binding.etPassword1.text.toString() != state.password) {
                            binding.etPassword1.setText(state.password)
                        }
                        // While logging in: a spinner replaces the label, and the button can't be tapped again
                        binding.loginProgress.isVisible = state.isLoading
                        val busy = state.isLoading || state.isGoogleLoading
                        binding.btnLogin.isEnabled = !busy
                        binding.btnSignInWithGoogle.isEnabled = !busy
                        binding.googleProgress.isVisible = state.isGoogleLoading
                        binding.btnSignInWithGoogle.text =
                            if (state.isGoogleLoading) "" else "Sign in with Google"
                        binding.btnLogin.text =
                            if (state.isLoading) "" else getString(R.string.login_button)

                        // Someone who was already signed in when the app opened
                        when (state.authState) {
                            AuthState.Ready ->
                                if (viewModel.isDeletionPending()) openDeletionResume() else navigateToMain()

                            AuthState.NeedsVerification -> openVerifyEmail()
                            AuthState.SignedOut, null -> {}   // stay here: this IS the login screen
                        }
                    }
                }
                launch {
                    viewModel.event.collect { oneTimeEvents ->
                        when (oneTimeEvents) {
                            is LoginEvents.OneTimeEvents.ShowToast -> {
                                Toast.makeText(
                                    this@LoginScreen,
                                    oneTimeEvents.message,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            is LoginEvents.OneTimeEvents.ShowError -> {
                                Toast.makeText(
                                    this@LoginScreen,
                                    oneTimeEvents.error,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            is LoginEvents.OneTimeEvents.NavigateToCompleteProfileScreenUsingGoogleSIgnIn -> {

                                val googleUriToUrl = oneTimeEvents.uri.toString()
                                val intent =
                                    Intent(this@LoginScreen, CompleteProfileScreen::class.java)
                                intent.putExtra(
                                    "googleProfilePicture",
                                    oneTimeEvents.uri?.toString()
                                )
                                startActivity(intent)
                            }

                            is LoginEvents.OneTimeEvents.NavigateToMain -> {
                                if (viewModel.isDeletionPending()) openDeletionResume()
                                else startActivity(
                                    Intent(
                                        this@LoginScreen,
                                        MainActivity::class.java
                                    )
                                )
                            }

                            is LoginEvents.OneTimeEvents.CreateAcct -> {
                                val intent = Intent(this@LoginScreen, CreateAcctScreen::class.java)
                                startActivity(intent)

                            }

                            is LoginEvents.OneTimeEvents.NavigateToVerifyEmail -> openVerifyEmail()

                            is LoginEvents.OneTimeEvents.NavigateToCompleteProfile -> {
                                startActivity(
                                    Intent(
                                        this@LoginScreen,
                                        CompleteProfileScreen::class.java
                                    )
                                )
                                finish()
                            }

                            is LoginEvents.OneTimeEvents.ShowLoginFailure -> {
                                val message = when (oneTimeEvents.failure) {
                                    LoginFailure.EmptyInput -> R.string.login_error_empty
                                    LoginFailure.InvalidCredentials -> R.string.login_error_invalid
                                    LoginFailure.AccountDisabled -> R.string.login_error_disabled
                                    LoginFailure.TooManyRequests -> R.string.login_error_too_many
                                    LoginFailure.NetworkIssue -> R.string.login_error_network
                                    LoginFailure.Unknown -> R.string.login_error_generic
                                }
                                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                            }


                            else -> {}
                        }
                    }

                }
            }
        }


    }

    private fun navigateToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
        )
        finish()
    }

    // "Check your inbox". The task is cleared, so Back can't return to the login form.
    private fun openVerifyEmail() {
        if (isFinishing) return
        startActivity(
            Intent(this, VerifyEmailScreen::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

}

package com.example.socialapp.feature_socialApp.feature_create_acct.presentation

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.databinding.AccountCreateBinding
import com.example.socialapp.feature_socialApp.feature_completeProfile.presentation.CompleteProfileScreen
import com.example.socialapp.feature_socialApp.feature_login.presentation.LoginScreen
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
                        if (binding.etFullName1.text.toString() != state.fullName) {
                            binding.etFullName1.setText(state.fullName)
                        }
                        if (binding.etEmailCreate1.text.toString() != state.email) {
                            binding.etEmailCreate1.setText(state.email)
                        }
                        if (binding.etPassword1.text.toString() != state.password) {
                            binding.etPassword1.setText(state.password)
                        }
                        if (binding.etConfirmPassword1.text.toString() != state.confirmPassword) {
                            binding.etConfirmPassword1.setText(state.confirmPassword)
                        }
                    }
                }
                launch {
                    viewModel.events.collect { events ->
                        when (events) {
                            is CreateAcctEvents.OneTimeEvents.NavigateToCompleteProfileScreen -> {
                                val intent =
                                    Intent(this@CreateAcctScreen, CompleteProfileScreen::class.java)
                                startActivity(intent)
                                finish()
                            }

                            is CreateAcctEvents.OneTimeEvents.BackToLogin -> {
                                val intent = Intent(this@CreateAcctScreen, LoginScreen::class.java)
                                startActivity(intent)
                            }

                            is CreateAcctEvents.OneTimeEvents.ShowToast -> {
                                Toast.makeText(
                                    this@CreateAcctScreen,
                                    "Welcome ${events.message}",
                                    Toast.LENGTH_SHORT
                                )
                                    .show()
                            }

                            is CreateAcctEvents.OneTimeEvents.ShowError -> {
                                Toast.makeText(
                                    this@CreateAcctScreen,
                                    events.error,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            else -> {}
                        }

                    }
                }
            }
        }


    }
}
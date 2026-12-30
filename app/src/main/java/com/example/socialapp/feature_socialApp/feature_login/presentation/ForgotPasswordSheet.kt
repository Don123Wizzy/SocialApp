package com.example.socialapp.feature_socialApp.feature_login.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.BottomSheetForgotPasswordBinding
import com.example.socialapp.feature_socialApp.feature_login.domain.model.PasswordResetFailure
import com.example.socialapp.feature_socialApp.feature_login.domain.util.EmailValidator
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

// ForgotPasswordSheet.kt
@AndroidEntryPoint
class ForgotPasswordSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetForgotPasswordBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ForgotPasswordViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Pre-fill with what the user already typed on the login screen. Only on the FIRST open:
        // after a rotation, the ViewModel already holds whatever they changed.
        if (savedInstanceState == null) {
            viewModel.onEvents(ForgotPasswordEvent.EmailChanged(arguments?.getString(ARG_EMAIL).orEmpty()))
        }

        binding.etResetEmail.addTextChangedListener {
            viewModel.onEvents(ForgotPasswordEvent.EmailChanged(it.toString()))
        }
        // The keyboard's "send" key does the same as the button
        binding.etResetEmail.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                viewModel.onEvents(ForgotPasswordEvent.SendClicked); true
            } else false
        }
        binding.btnSendReset.setOnClickListener { viewModel.onEvents(ForgotPasswordEvent.SendClicked) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { render(it) }
            }
        }
    }

    // Draws the screen from the state. Runs every time the state changes.
    private fun render(state: ForgotPasswordState) {
        // Put the text back after a rotation. The check prevents an endless loop with the text watcher.
        if (binding.etResetEmail.text.toString() != state.email) binding.etResetEmail.setText(state.email)
        binding.etResetEmail.isEnabled = !state.isSending

        binding.tilResetEmail.error = state.error?.let { getString(errorText(it)) }

        binding.resetProgress.isVisible = state.isSending
        binding.btnSendReset.text = when {
            state.isSending -> ""
            state.cooldownSeconds > 0 -> getString(R.string.reset_resend_in, state.cooldownSeconds)
            state.sent -> getString(R.string.reset_resend)
            else -> getString(R.string.reset_send)
        }
        binding.btnSendReset.isEnabled =
            !state.isSending && state.cooldownSeconds == 0 && state.email.isNotBlank()

        // The message is the same whether or not the account exists (see the repository)
        binding.tvResetSuccess.isVisible = state.sent
        binding.tvResetSuccess.text = getString(R.string.reset_sent, EmailValidator.normalize(state.email))
    }

    private fun errorText(failure: PasswordResetFailure): Int = when (failure) {
        PasswordResetFailure.InvalidEmail -> R.string.reset_error_invalid_email
        PasswordResetFailure.TooManyRequests -> R.string.reset_error_too_many
        PasswordResetFailure.NetworkIssue -> R.string.reset_error_network
        PasswordResetFailure.Unknown -> R.string.reset_error_generic
    }

    override fun onStart() {
        super.onStart()
        // Lift the sheet above the keyboard
        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_EMAIL = "email"
        fun newInstance(email: String) = ForgotPasswordSheet().apply {
            arguments = bundleOf(ARG_EMAIL to email)
        }
    }
}
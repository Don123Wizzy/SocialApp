package com.example.socialapp.feature_socialApp.feature_report.presentation

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.ActivityReportBinding
import com.example.socialapp.feature_socialApp.feature_report.domain.model.ReportFailure
import com.example.socialapp.feature_socialApp.feature_report.domain.use_case.SubmitReportUseCase
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch


@AndroidEntryPoint   // needed now: this screen has a ViewModel that Hilt creates
class ReportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportBinding
    private val viewModel: ReportViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        supportActionBar?.hide()

        // Keep content clear of the status bar, the navigation bar AND the keyboard
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, maxOf(bars.bottom, keyboard.bottom))
            insets
        }

        // The counter shows "12/2000". Its limit comes from the use case, the same number the
        // rules check, so the two can never disagree.
        binding.tilReportAnIssue.counterMaxLength = SubmitReportUseCase.MAX_LENGTH

        // The screen only REPORTS what the user did
        binding.etReportAnIssue.addTextChangedListener {
            viewModel.onEvents(ReportEvent.MessageChanged(it.toString()))
        }
        binding.btnSendReport.setOnClickListener {
            // Put the keyboard away so the user can see what happens next
            WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
            viewModel.onEvents(ReportEvent.SendClicked)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { state ->
                    render(state)
                   }
                }
                launch { viewModel.events.collect { handleUiEvent(it) } }
            }
        }
    }

    // Draws the screen from the state. Runs every time the state changes.
    private fun render(state: ReportState) {
        // Put the text back after a rotation. The check stops an endless loop:
        // setText would fire the text listener, which updates the state, which calls render...
        if (binding.etReportAnIssue.text.toString() != state.message) {
            binding.etReportAnIssue.setText(state.message)
        }

        binding.etReportAnIssue.isEnabled = !state.isSending

        // The button works only when there is something to send. The UI is a helpful first check;
        // the use case remains the real one, because other code might skip this screen.
        binding.btnSendReport.isEnabled = !state.isSending && state.message.isNotBlank()
        binding.btnSendReport.text = if (state.isSending) "" else getString(R.string.report_send)
        binding.sendProgressBar.isVisible = state.isSending

        // Problems with the text appear under the box. A null error removes it.
        binding.tilReportAnIssue.error = when (state.fieldError) {
            ReportFailure.EmptyMessage -> getString(R.string.report_error_empty)
            ReportFailure.MessageTooLong -> getString(R.string.report_error_too_long)
            else -> null
        }
    }

    // One-time reactions: these happen once and are never redrawn
    private fun handleUiEvent(event: ReportUiEvent) {
        when (event) {
            ReportUiEvent.Sent -> {
                Toast.makeText(this, R.string.report_sent, Toast.LENGTH_LONG).show()
                finish()
            }
            is ReportUiEvent.ShowError -> {
                val message = when (event.failure) {
                    ReportFailure.NetworkIssue -> R.string.report_error_network
                    ReportFailure.NotSignedIn -> R.string.report_error_not_signed_in
                    else -> R.string.report_error_generic
                }
                // The typed text is still there, so the user can simply tap Send again
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
        }
    }
}
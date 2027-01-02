package com.example.socialapp.feature_socialApp.feature_terms.presentation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.R
import com.example.socialapp.databinding.TermsScreenBinding
import com.example.socialapp.feature_socialApp.config.TermsConfig
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TermsScreen : AppCompatActivity() {

    private lateinit var binding: TermsScreenBinding
    private val viewModel: TermsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = TermsScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Going back must not skip the agreement: it closes the app instead
        onBackPressedDispatcher.addCallback(this) { finishAffinity() }

        binding.tvOpenTerms.setOnClickListener { openPage(this, TermsConfig.TERMS_URL) }
        binding.tvOpenPrivacy.setOnClickListener { openPage(this, TermsConfig.PRIVACY_URL) }
        binding.cbAgree.setOnCheckedChangeListener { _, checked -> viewModel.setChecked(checked) }
        binding.btnAgree.setOnClickListener { viewModel.accept() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.results.collect { handleResult(it) } }
            }
        }
    }

    private fun render(state: TermsState) {
        binding.cbAgree.isEnabled = !state.isSaving
        binding.agreeProgress.isVisible = state.isSaving
        binding.btnAgree.isEnabled = state.isChecked && !state.isSaving
        binding.btnAgree.text = if (state.isSaving) "" else getString(R.string.terms_continue)
    }

    private fun handleResult(result: TermsResult) {
        when (result) {
            TermsResult.Accepted -> finish()      // back to the screen underneath
            TermsResult.Failed ->
                Toast.makeText(this, R.string.terms_failed, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        // Settings uses this too
        fun openPage(context: Context, url: String) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, R.string.terms_no_browser, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
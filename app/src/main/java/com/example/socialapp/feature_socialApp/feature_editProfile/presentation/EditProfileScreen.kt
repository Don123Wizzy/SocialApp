package com.example.socialapp.feature_socialApp.feature_editProfile.presentation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.databinding.ProfileEditBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EditProfileScreen : AppCompatActivity() {

    private val viewModel: EditProfileViewModel by viewModels()
    private lateinit var binding: ProfileEditBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        binding.etFullName1.addTextChangedListener {
            viewModel.onEvents(EditProfileEvents.FullName(it.toString()))
        }

        binding.etProfile1.addTextChangedListener {
            viewModel.onEvents(EditProfileEvents.ShortBio(it.toString()))
        }

        binding.etJobTitle1.addTextChangedListener {
            viewModel.onEvents(EditProfileEvents.JobTitle(it.toString()))
        }

        binding.btnSave.setOnClickListener {
            viewModel.onEvents(EditProfileEvents.SaveButton)
        }


        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect {
                        if (binding.etFullName1.text.toString() != it.fullName) { // Take the user text and convert to a string and use it to compare
                            binding.etFullName1.setText(it.fullName)
                        }

                        if (binding.etJobTitle1.text.toString() != it.jobTitle) {
                            binding.etJobTitle1.setText(it.jobTitle)
                        }

                        if (binding.etProfile1.text.toString() != it.shortBio) {
                            binding.etProfile1.setText(it.shortBio)
                        }

                        val busy = it.isLoading || it.isSaving
                        binding.etFullName.isEnabled = !busy
                        binding.etJobTitle.isEnabled = !busy
                        binding.etProfile.isEnabled = !busy

                        binding.saveProgress.isVisible = busy
                        binding.btnSave.isEnabled = !busy && it.fullName.isNotBlank()   // a name is required
                        binding.btnSave.text = if (busy) "" else "Save"

                    }
                }
                launch {
                    viewModel.events.collect { editProfileEvents ->
                        when (editProfileEvents) {
                            is EditProfileEvents.FireStoreSavedProfileSuccessEvent -> {
                                Toast.makeText(
                                    this@EditProfileScreen,
                                    editProfileEvents.successMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }

                            is EditProfileEvents.FireStoreSavedProfileFailedEvent -> {
                                Toast.makeText(
                                    this@EditProfileScreen, editProfileEvents.errorMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            is EditProfileEvents.ProfileLoadFailed -> {
                                Toast.makeText(
                                    this@EditProfileScreen, editProfileEvents.errorMessage, Toast.LENGTH_SHORT
                                ).show()
                                finish()     // nothing to edit without the saved details
                            }

                            else -> {}
                        }

                    }
                }

            }
        }


    }
}
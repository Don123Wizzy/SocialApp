package com.example.socialapp.feature_socialApp.feature_completeProfile.presentation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.contentValuesOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.ActivityCompleteProfileScreenBinding
import com.example.socialapp.feature_socialApp.feature_Interests.presentation.InterestScreen
import com.example.socialapp.feature_socialApp.feature_terms.presentation.TermsGate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CompleteProfileScreen : AppCompatActivity() {

    @Inject
    lateinit var termsGate: TermsGate
    private lateinit var binding: ActivityCompleteProfileScreenBinding
    private val viewModel: CompleteProfileViewModel by viewModels()


    private val pickingImageFromGallery =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                Glide.with(binding.root).load(uri).into(binding.ivProfileImage)
                viewModel.onEvents(CompleteProfileEvents.ProfileImageSelected(uri))
            }
        }


    private var createImageUri: Uri? = null
    private val cameraResultLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                createImageUri?.let {
                    Glide.with(binding.root).load(createImageUri).into(binding.ivProfileImage)
                    viewModel.onEvents(CompleteProfileEvents.ProfileImageSelected(it))
                }

            }
        }


    // Creates a MediaStore entry and provides metadata for the image before it is captured.
// Returns the Uri (location in MediaStore) where the camera will save the captured image.
    // it just basically prepares the ground for the image that will eventually be captured by the user
    private fun createImageUri(): Uri {

        val contentValues = contentValuesOf(
            MediaStore.Images.Media.DISPLAY_NAME to "profile_${System.currentTimeMillis()}.jpg",
            MediaStore.Images.Media.MIME_TYPE to "image/jpeg"
        )

        return contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: throw IllegalStateException("Failed to create image Uri")
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCompleteProfileScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        termsGate.check(this)
        supportActionBar?.hide()

        // Obtained from the logic screen
        //user is navigated here and immediately see his/her google image picture
        val googlePhotoUrl = intent.getStringExtra("googleProfilePicture")


       //Load googleImage if user does not pick any image
        Glide.with(this)
            .load(googlePhotoUrl)
            .placeholder(R.drawable.ic_placeholder)
            .error(R.drawable.ic_placeholder)
            .into(binding.ivProfileImage)


        //receiving result from ImagePickerBottomSheet
        //we use a supportFragmentManager because this is an activity
        supportFragmentManager.setFragmentResultListener("MyResult", this) { _, bundle ->
            val options = bundle.getString("options")
            when (options) {
                "camera" -> {
                    createImageUri = createImageUri()
                    createImageUri?.let {
                        cameraResultLauncher.launch(it)
                    }

                }

                "gallery" -> {
                    pickingImageFromGallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

                }
            }

        }


        binding.etJobTitle.addTextChangedListener {
            viewModel.onEvents(CompleteProfileEvents.JobTitle(it.toString()))
        }
        binding.etBio.addTextChangedListener {
            viewModel.onEvents(CompleteProfileEvents.Bio(it.toString()))
        }

        binding.ivProfileImage.setOnClickListener {
            ImagePickerBottomSheet().show(
                supportFragmentManager,
                "ImagePickerBottomSheet"
            ) //This tells the supportFragmentManager, Please add this fragment to the Activity and display it.
        }

        binding.btnContinue.setOnClickListener {
            viewModel.onEvents(CompleteProfileEvents.Continue)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        // Only show a photo the user picked. A null here must not wipe the Google photo.
                        state.uri?.let { Glide.with(binding.root).load(it).into(binding.ivProfileImage) }

                        if (binding.etJobTitle.text.toString() != state.jobTitle) {
                            binding.etJobTitle.setText(state.jobTitle)
                        }

                        if (binding.etBio.text.toString() != state.bio) {
                            binding.etBio.setText(state.bio)      // was etJobTitle
                        }

                        binding.continueProgress.isVisible = state.isSaving
                        binding.btnContinue.isEnabled = !state.isSaving
                        binding.btnContinue.text = if (state.isSaving) "" else "Continue"
                    }

                }
                launch {
                    viewModel.oneTimeEvents.collect { oneTimeEvents ->
                        when (oneTimeEvents) {

                            is CompleteProfileEvents.Continue -> {

                                val intent =
                                    Intent(this@CompleteProfileScreen, InterestScreen::class.java)
                                startActivity(intent)

                            }
                            is CompleteProfileEvents.CloudinaryUploadFailedMessageToast -> {
                                Toast.makeText(this@CompleteProfileScreen, oneTimeEvents.message,Toast.LENGTH_SHORT ).show()

                            }
                            is CompleteProfileEvents.FireStoreUpdateFailedMessageToast -> {
                                Toast.makeText(this@CompleteProfileScreen, oneTimeEvents.message, Toast.LENGTH_SHORT).show()

                            }
                            is CompleteProfileEvents.UserNotLoggedInMessageToast -> {
                                Toast.makeText(this@CompleteProfileScreen,oneTimeEvents.message, Toast.LENGTH_SHORT).show()

                            }

                            else -> {}
                        }

                    }

                }
            }
        }
    }
}
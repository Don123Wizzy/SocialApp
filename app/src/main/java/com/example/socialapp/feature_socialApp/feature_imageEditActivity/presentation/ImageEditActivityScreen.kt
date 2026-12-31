package com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.socialapp.adapters.UserSelectedImageAdapter
import com.example.socialapp.databinding.ActivityViewpager2Binding
import com.google.android.material.color.MaterialColors
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ImageEditActivityScreen : AppCompatActivity() {
    private lateinit var binding: ActivityViewpager2Binding
    private val viewModel: ImageEditActivityViewModel by viewModels()
    private var adapter = UserSelectedImageAdapter()
    private val newlyAddedImageUri = mutableListOf<Uri>()


    // GalleryImagePickerLauncher
    private val imageLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.onEvents(ImageEditActivityEvents.AddedImages(uris.toMutableList()))
            }
        }


    //EditScreenLauncher: opens our own crop screen
    private val editScreenLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == RESULT_OK && data != null) {
                val editedUri =
                    IntentCompat.getParcelableExtra(data, ImageCropScreen.EXTRA_RESULT_URI, Uri::class.java)
                val id = viewModel.uiState.value.currentEditImageId
                editedUri?.let {
                    viewModel.onEvents(ImageEditActivityEvents.EditedImage(it, id))
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityViewpager2Binding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()
        val viewPager = binding.viewpager2
        viewPager.adapter = adapter
        viewPager.orientation = ViewPager2.ORIENTATION_HORIZONTAL
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updateCounter()
        })


        // Only on a fresh start. After a rotation the ViewModel still holds the edited images.
        if (savedInstanceState == null) {
            intent.getParcelableArrayListExtra<Uri>("listOfSelectedUris")?.let {
                viewModel.onEvents(ImageEditActivityEvents.ReceivedImagesFromCommentActivity(it.toMutableList()))
            }
        }

        binding.addButton.setOnClickListener {
            viewModel.onEvents(ImageEditActivityEvents.OneTime.GalleryImageOneTimeEvent)
        }

        binding.editButton.setOnClickListener {
            val image = viewModel.uiState.value.editableImages.getOrNull(viewPager.currentItem)
                ?: return@setOnClickListener
            viewModel.onEvents(ImageEditActivityEvents.OneTime.EditButton(image))
        }

        binding.deleteButton.setOnClickListener {
            val image = viewModel.uiState.value.editableImages.getOrNull(viewPager.currentItem)
                ?: return@setOnClickListener
            viewModel.onEvents(ImageEditActivityEvents.OneTime.DeleteButton(image))
        }

        binding.cancelButton.setOnClickListener {
            viewModel.onEvents(ImageEditActivityEvents.OneTime.CloseActivity)
        }
        binding.btnNext.setOnClickListener {
            viewModel.onEvents(ImageEditActivityEvents.OneTime.Next)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.oneTimeEvents.collect { events ->

                        when (events) {
                            is ImageEditActivityEvents.OneTime.CloseActivity -> {
                                finish()
                            }

                            is ImageEditActivityEvents.OneTime.EditButton -> {
                                editScreenLauncher.launch(
                                    Intent(this@ImageEditActivityScreen, ImageCropScreen::class.java)
                                        .putExtra(ImageCropScreen.EXTRA_SOURCE_URI, events.editableImage.uri)
                                )
                            }

                            is ImageEditActivityEvents.OneTime.GalleryImageOneTimeEvent -> {
                                imageLauncher.launch("image/*")

                            }

                            is ImageEditActivityEvents.OneTime.Next -> {

                                viewModel.uiState.value.uploadedPostDataFormat.let {

                                    val uploadedPostImageArrayList = ArrayList(it)

                                    val resultIntent = Intent().apply {
                                        putExtra("uploaded_postImage", uploadedPostImageArrayList)
                                    }
                                    setResult(RESULT_OK, resultIntent)
                                    finish()

                                }

                            }
                            is ImageEditActivityEvents.OneTime.UploadFailed -> {
                                Toast.makeText(this@ImageEditActivityScreen, events.message, Toast.LENGTH_LONG).show()
                            }

                            else -> {}

                        }

                    }
                }
                viewModel.uiState.collect { state ->
                    // Every image was deleted: nothing left to edit, so go back
                    if (state.editableImages.isEmpty()) {
                        setResult(RESULT_CANCELED)
                        finish()
                        return@collect
                    }
                    binding.btnNext.text = if (state.isUploading) "Uploading…" else "Next"
                    listOf(binding.btnNext, binding.editButton, binding.addButton, binding.deleteButton)
                        .forEach { it.isEnabled = !state.isUploading }
                    adapter.submitList(state.editableImages) { updateCounter() }
                }


            }
        }

    }

    private fun updateCounter() {
        val total = adapter.itemCount
        binding.tvPageCounter.text =
            if (total == 0) "" else "${binding.viewpager2.currentItem + 1} of $total"
    }
}
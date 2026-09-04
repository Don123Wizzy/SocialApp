package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.MainActivity
import com.example.socialapp.adapters.PostPreviewAdapter
import com.example.socialapp.databinding.ActivityCommentBinding
//import com.example.socialapp.editPakage.ViewPager2Activity
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation.ImageEditActivityScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CreatePostScreen : AppCompatActivity() {
    private lateinit var binding: ActivityCommentBinding // auto-generated class by viewBindinding for the comment.xml file, binding holds a instance to that class
    private val viewModel: CreatePostViewModel by viewModels()
    private var listOfReceivedUrlsFromImageEditActivityScreen = arrayListOf<String>()
    private var adapter = PostPreviewAdapter()


    val imageResultLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.onEvents(CreatePostEvents.OnImageSelected(uris))
                Log.d("Flow", "1. Picked ${uris.size} images")

            }
        }

    private val imageEditScreenLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult())
        { result ->
            if (result.resultCode == RESULT_OK) {
                listOfReceivedUrlsFromImageEditActivityScreen =
                    result.data?.getStringArrayListExtra("uploaded_urls") ?: arrayListOf()
                listOfReceivedUrlsFromImageEditActivityScreen.let {
                    viewModel.onEvents(
                        CreatePostEvents.OnUploadedUrls(
                            listOfReceivedUrlsFromImageEditActivityScreen
                        )
                    )
                }

            }

        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCommentBinding.inflate(layoutInflater) // turning the outermost hierarchy and it nested items into real view
        setContentView(binding.root) // making it visible on screen
        supportActionBar?.hide()
        val postPreviewAdapter = binding.rcImageVisuals
        postPreviewAdapter.adapter = adapter
        postPreviewAdapter.layoutManager = LinearLayoutManager(this)


//        listOfReceivedUrlsFromImageEditActivityScreen = intent.getStringArrayListExtra("uploaded_urls") ?: emptyList()
//        viewModel.onEvents(
//            CommentActivityEvents.OnUploadedUrls(
//                listOfReceivedUrlsFromImageEditActivityScreen
//            )
//        )


        binding.etUserPostComment1.addTextChangedListener { shareIdeaMessage ->
            viewModel.onEvents(CreatePostEvents.ShareIdea(shareIdeaMessage.toString()))
        }

        binding.btnCommentActivityRemoval.setOnClickListener {
            viewModel.onEvents(CreatePostEvents.OneTime.CloseCommentCreate)
        }

        binding.btnCommentPost.setOnClickListener {
            viewModel.onEvents(CreatePostEvents.OneTime.CreatePostUserContent)
        }

        binding.imAddImageToPost.setOnClickListener {
            viewModel.onEvents(CreatePostEvents.OneTime.GalleryImagePicker)
        }

        binding.imReEdit.setOnClickListener {
            viewModel.onEvents(CreatePostEvents.OneTime.ReselectGalleryImagePicker)
        }


        //viewModel emitting one time events
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.oneTimeEvents.collect { event ->
                        when (event) {
                            is CreatePostEvents.OneTime.CloseImageViewButtonIcon -> {
                                binding.rcImageVisuals.visibility = View.GONE
                                binding.imReEdit.visibility = View.GONE
                                binding.imCancel.visibility = View.GONE

                            }

                            is CreatePostEvents.OneTime.NavigatingToEditingScreen -> {
                                imageEditScreenLauncher.launch(
                                    Intent(
                                        this@CreatePostScreen,
                                        ImageEditActivityScreen::class.java
                                    ).apply {
                                        this.putParcelableArrayListExtra(
                                            "listOfSelectedUris",
                                            ArrayList(event.receivedUris)
                                        )

                                    }
                                )
//
                            }

                            is CreatePostEvents.OneTime.ReselectGalleryImagePicker -> {

                            }

                            is CreatePostEvents.OneTime.CloseCommentCreate -> {
                                finish()
                            }

                            is CreatePostEvents.OneTime.CreatePostUserContentSuccess -> {
                                Toast.makeText(
                                    this@CreatePostScreen,
                                    event.message,
                                    Toast.LENGTH_SHORT
                                ).show()
                                val intent =
                                    Intent(this@CreatePostScreen, MainActivity::class.java)
                                intent.flags =
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                                startActivity(intent)
                                finish()
                            }

                            is CreatePostEvents.OneTime.CreatePostUserContentError -> {
                                Toast.makeText(
                                    this@CreatePostScreen,
                                    event.error,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            is CreatePostEvents.OneTime.GalleryImagePicker -> {
                                imageResultLauncher.launch("image/*")
                            }

                            else -> {

                            }

                        }
                    }
                }
                launch {
                    viewModel.state.collect { state ->
                        if (binding.etUserPostComment1.text.toString() != state.ideaMessage) {
                            binding.etUserPostComment1.setText(state.ideaMessage)
                        }
                        binding.btnCommentPost.isEnabled = state.ideaMessage.isNotEmpty()
                        adapter.submitList(state.uploadedUrls)

                    }
                }


            }


        }
    }
}
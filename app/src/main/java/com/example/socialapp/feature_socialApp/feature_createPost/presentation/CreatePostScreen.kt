package com.example.socialapp.feature_socialApp.feature_createPost.presentation

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.doOnLayout
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.MainActivity
import com.example.socialapp.adapters.PostPreviewAdapter
import com.example.socialapp.data.PostImage
import com.example.socialapp.databinding.ActivityCommentBinding
//import com.example.socialapp.editPakage.ViewPager2Activity
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation.ImageEditActivityScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CreatePostScreen : AppCompatActivity() {
    private lateinit var binding: ActivityCommentBinding // auto-generated class by viewBindinding for the comment.xml file, binding holds a instance to that class
    private val viewModel: CreatePostViewModel by viewModels()
    private var receivedPostImages = arrayListOf<PostImage>()
    private var adapter = PostPreviewAdapter()


    val imageResultLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.onEvents(CreatePostEvents.OnImageSelected(uris))

            }
        }

    private val imageEditScreenLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult())
        { result ->
            if (result.resultCode == RESULT_OK) {
                receivedPostImages =
                    result.data?.getParcelableArrayListExtra<PostImage>("uploaded_postImage") ?: arrayListOf()
                receivedPostImages.let {
                    viewModel.onEvents(
                        CreatePostEvents.OnUploadedPostImages(
                            receivedPostImages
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
        val postPreviewAdapter = binding.postImageViewPager
        postPreviewAdapter.adapter = adapter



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
                                binding.postImageViewPager.visibility = View.GONE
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

                        if (state.uploadedPostImage.isNotEmpty()){
                            calculatePostImageViewPagerHeight(state)
                            binding.postImageViewPager.visibility = View.VISIBLE
                            adapter.submitList(state.uploadedPostImage)

                        }else{
                            binding.postImageViewPager.visibility = View.GONE
                            adapter.submitList(emptyList())
                        }


                    }
                }


            }


        }
    }

    //Hey i thought about this function myself appreciate
    fun calculatePostImageViewPagerHeight (state: CreatePostState){

        val uploadedUrls = state.uploadedPostImage


        // Giving the postImageViewPager the height of the first Image

        val firstImage = uploadedUrls.first()
        val firstImageHeight = firstImage.height.toFloat()
        val firstImageWidth = firstImage.width.toFloat()
        val aspectRatio = firstImageHeight/firstImageWidth


        // doOnLayout means
        //Run this code after this View has gone through layout and its size is known
        binding.postImageViewPager.doOnLayout { view ->
            val postImageViewPagerWidth = view.width
            //Hence
            val postImageViewPagerHeight = (aspectRatio * postImageViewPagerWidth).toInt()

            //The instructions that tell the ViewPager's parent how the ViewPager should be laid out.
            view.layoutParams = view.layoutParams.apply {
                this.height = postImageViewPagerHeight
            }

        }
    }
}
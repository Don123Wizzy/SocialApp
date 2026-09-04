//package com.example.socialapp.editPakage
//
//import android.content.Intent
//import android.net.Uri
//import android.os.Bundle
//import android.widget.Toast
//import androidx.activity.enableEdgeToEdge
//import androidx.activity.result.PickVisualMediaRequest
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AlertDialog
//import androidx.appcompat.app.AppCompatActivity
//import androidx.lifecycle.lifecycleScope
//import androidx.viewpager2.widget.ViewPager2
//import com.canhub.cropper.CropImageContract
//import com.canhub.cropper.CropImageContractOptions
//import com.canhub.cropper.CropImageOptions
//import com.canhub.cropper.CropImageView
//import com.example.socialapp.CommentActivity
//import com.example.socialapp.adapters.UserSelectedImageAdapter
//import com.example.socialapp.config.CloudinaryConfig
//import com.example.socialapp.databinding.ActivityViewpager2Binding
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//
//class ViewPager2Activity : AppCompatActivity() {
//    private lateinit var binding: ActivityViewpager2Binding
//    private lateinit var adapter: UserSelectedImageAdapter
//    private val uploadedImageUrls = arrayListOf<String>()
//    private var imageUriList = mutableListOf<Uri?>()
//    private var imageBytesList = mutableListOf<ByteArray>()
//    private var selectedImageUriList = mutableListOf<Uri?>()
//
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
//        binding = ActivityViewpager2Binding.inflate(layoutInflater)
//        supportActionBar?.hide()
//        setContentView(binding.root)
//        val viewPager = binding.viewpager2
//
//        selectedImageUriList =
//            intent.getParcelableArrayListExtra<Uri>("listOfSelectedImagesUris") ?: arrayListOf()
//
//
//        imageUriList.addAll(selectedImageUriList)
//        imageBytesList = ArrayList(convertUrisToBytes(imageUriList))
//
//
//
//        adapter = UserSelectedImageAdapter()
//        viewPager.adapter = adapter
//        viewPager.orientation = ViewPager2.ORIENTATION_HORIZONTAL
//
//        binding.deleteButton.setOnClickListener {
//            AlertDialog.Builder(this)
//                .setTitle("Delete")
//                .setMessage("Are you sure you want to delete this image?")
//                .setPositiveButton("Delete") { dialogInterface, which -> // this which can be replaced with a "_"
//                    val imageExactPosition = viewPager.currentItem
//                    selectedImageUriList.removeAt(imageExactPosition)
//                    adapter.notifyItemRemoved(imageExactPosition)
//                }.setNegativeButton("Cancel") { dialogInterface, which ->
//                    dialogInterface.cancel()
//                }.show()
//
//        }
//
//        val photoPickerLauncher =
//            registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
//                if (uris.isNotEmpty()) {
//                    for (uri in uris) {
//                        selectedImageUriList.add(uri)
//                    }
//                    adapter.notifyItemRangeInserted(selectedImageUriList.size, uris.size)
//                }
//            }
//        binding.addButton.setOnClickListener {
//            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
//        }
//
//        binding.cancelButton.setOnClickListener {
//
//            selectedImageUriList.clear()
//            adapter.notifyDataSetChanged()
//            setResult(RESULT_CANCELED, Intent().apply {
//                putExtra("clearImages", true)
//            })
//            finish()
//        }
//
//        val editedImage = registerForActivityResult(CropImageContract()) { result ->
//            val currentImageToBeEditedPosition = viewPager.currentItem
//            if (result.isSuccessful) {
//
//                selectedImageUriList[currentImageToBeEditedPosition] =
//                    result.uriContent //In my list of selected images, replace the URI at this position (the one the user just edited) with the new, cropped URI that the cropper returned.
//                adapter.notifyItemChanged(currentImageToBeEditedPosition)
//
//
//            } else {
//                Toast.makeText(this, "You no go like edit🤣", Toast.LENGTH_SHORT).show()
//            }
//
//        }
//        binding.editButton.setOnClickListener {
//            val currentImageToBeEditedPosition = viewPager.currentItem
//            val editImageUri = selectedImageUriList[currentImageToBeEditedPosition]
//            // Define cropper options
//            val options = CropImageOptions(
//                guidelines = CropImageView.Guidelines.ON,
//                allowRotation = true,
//                allowFlipping = true,
//                allowCounterRotation = true,
//                fixAspectRatio = false,
//                aspectRatioX = 1,
//                aspectRatioY = 1,
//                showCropOverlay = true,
//                autoZoomEnabled = true
//            )
//            editedImage.launch(CropImageContractOptions(editImageUri, options))
//
//        }
//
//        binding.btnNext.setOnClickListener {
//            imageBytesList = ArrayList(convertUrisToBytes(selectedImageUriList))
//            uploadAndRetrieveImagesUrlFromCloudinary(selectedImageUriList)
//
//        }
//    }
//
//    private fun convertUrisToBytes(uris: List<Uri?>): List<ByteArray> {
//        return uris.mapNotNull { uri ->
//            try {
//                contentResolver.openInputStream(uri!!)?.use { it.readBytes() }
//            } catch (e: Exception) {
//                null
//            }
//        }
//    }
//
//    fun uploadAndRetrieveImagesUrlFromCloudinary(uris : List<Uri?>) {
//        lifecycleScope.launch(Dispatchers.IO) {
//
//            for (bytes in imageBytesList) {
//                try {
//                    val result = CloudinaryConfig.cloudinary.uploader().upload(
//                        bytes,
//                        HashMap<String, Any>()
//                    )
//
//                    val secureUrl = result["secure_url"].toString()
//                    uploadedImageUrls.add(secureUrl)
//
//                } catch (e: Exception) {
//                    e.printStackTrace()
//                }
//            }
//            withContext(Dispatchers.Main) {
//                val intent = Intent(this@ViewPager2Activity, CommentActivity::class.java)
//                intent.putParcelableArrayListExtra("newSelectedImageUriList", ArrayList(uris))
//                intent.putStringArrayListExtra("uploadedImageUrls", uploadedImageUrls)
//                startActivity(intent)
//                finish()
//            }
//        }
//    }
//}
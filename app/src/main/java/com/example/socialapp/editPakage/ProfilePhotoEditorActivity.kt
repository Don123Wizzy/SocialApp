package com.example.socialapp.editPakage

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.socialapp.MainActivity
import com.example.socialapp.config.CloudinaryConfig
import com.example.socialapp.databinding.ActivityProfilePhotoEditorBinding
import com.example.socialapp.preferences.UserPref
import com.example.socialapp.utils.UserSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfilePhotoEditorActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfilePhotoEditorBinding
    private var croppedImageUri: Uri? = null
    private var convertedImageByteList : ByteArray? = null
    private lateinit var receivedUrlString : String

    private val cropImageLauncher =
        registerForActivityResult(CropImageContract()) { result ->
            if (result.isSuccessful) {
                croppedImageUri = result.uriContent
                binding.imImagePreview.setImageURI(croppedImageUri)
            } else {
                finish() // user canceled cropping
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfilePhotoEditorBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        supportActionBar?.hide()


        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val imageUri = intent.getStringExtra("image_uri")?.toUri()
        val options = CropImageOptions(
            guidelines = CropImageView.Guidelines.ON,
            allowRotation = true,
            allowFlipping = true,
            allowCounterRotation = true,
            fixAspectRatio = true,
            aspectRatioX = 1,
            aspectRatioY = 1,
            showCropOverlay = true,
            autoZoomEnabled = true
        )

        cropImageLauncher.launch(
            CropImageContractOptions(imageUri, options)
        )
        clickListeners()

    }


    fun clickListeners() {
        binding.btnCancel.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("You have unsaved changes. Do you want to discard them?")
                .setPositiveButton("Discard") { dialogInterface, which ->
                    dialogInterface.dismiss()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }.setNegativeButton("cancel") { dialogInterface, which ->
                    dialogInterface.cancel()
                }.show()
        }


        binding.btnSave.setOnClickListener {
            convertedImageByteList = convertImageUriToByte()
            uploadImageToCloudinary()

        }
    }

    fun convertImageUriToByte(): ByteArray? {
        return try {
            croppedImageUri?.let { uri ->
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.readBytes()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun uploadImageToCloudinary(){
        val activityContext = this // i needed an instance of the activity context of this activity for shared preference purposes right. The context passed in the main IO was coroutine scope which is not the activity context
        lifecycleScope.launch(Dispatchers.IO) {

            try {
                val result = CloudinaryConfig.cloudinary.uploader().upload(
                    convertedImageByteList,
                    HashMap<String, Any>()
                )
                val secureUrl = result["secure_url"].toString()
                receivedUrlString = secureUrl
            }catch (e: Exception){
                Log.e("UploadError", "Image upload failed", e)
            }
            withContext(Dispatchers.Main){
                val uid = FirebaseAuth.getInstance().currentUser!!.uid
                FirebaseFirestore.getInstance().collection("users").document(uid)
                    .update("userProfileImage", receivedUrlString)
                UserSession.currentUser?.userProfileImage = receivedUrlString
                Log.d("Did_UserSession_update", UserSession.currentUser?.userProfileImage.toString())
                UserPref(activityContext).savedPref(UserSession.currentUser)
                Log.d("Did_shared_pref_update", UserPref(activityContext).readPref().toString())
                activityContext.finish()
            }







        }
    }
}
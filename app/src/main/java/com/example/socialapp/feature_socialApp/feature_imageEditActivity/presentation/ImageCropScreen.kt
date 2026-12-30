package com.example.socialapp.feature_socialApp.feature_imageEditActivity.presentation


import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.canhub.cropper.CropImageView
import com.example.socialapp.databinding.ActivityImageCropBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

// Crops ONE photo. Receives the photo's Uri, returns the cropped photo's Uri.
class ImageCropScreen : AppCompatActivity() {

    private lateinit var binding: ActivityImageCropBinding
    private var sourceUri: Uri? = null
    private var isSaving = false      // blocks a second tap on Done while the first is working

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityImageCropBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        val uri = IntentCompat.getParcelableExtra(intent, EXTRA_SOURCE_URI, Uri::class.java)
        if (uri == null) {        // nothing to crop
            finish()
            return
        }
        sourceUri = uri
        binding.cropImageView.setImageUriAsync(uri)

        // The library calls this when the crop has finished
        binding.cropImageView.setOnCropImageCompleteListener(
            object : CropImageView.OnCropImageCompleteListener {
                override fun onCropImageComplete(view: CropImageView, result: CropImageView.CropResult) {
                    handleCropResult(result)
                }
            }
        )

        // ---- Aspect ratio chips: the group handles which chip looks selected ----
        binding.chipFree.setOnClickListener { binding.cropImageView.clearAspectRatio() }
        binding.chipSquare.setOnClickListener { binding.cropImageView.setAspectRatio(1, 1) }
        binding.chipPortrait.setOnClickListener { binding.cropImageView.setAspectRatio(4, 5) }
        binding.chipWide.setOnClickListener { binding.cropImageView.setAspectRatio(16, 9) }

        // ---- Tools ----
        binding.btnCropRotate.setOnClickListener { binding.cropImageView.rotateImage(90) }
        binding.btnCropFlip.setOnClickListener { binding.cropImageView.flipImageHorizontally() }
        binding.btnCropReset.setOnClickListener {
            // Reloading the original photo undoes the rotate, the flip and the crop
            binding.chipFree.isChecked = true
            binding.cropImageView.clearAspectRatio()
            binding.cropImageView.setImageUriAsync(sourceUri)
        }

        binding.btnCropClose.setOnClickListener { finish() }   // no result = nothing changes

        binding.btnCropDone.setOnClickListener {
            if (isSaving) return@setOnClickListener
            isSaving = true
            binding.btnCropDone.isEnabled = false
            binding.btnCropDone.text = "Saving…"
            binding.cropImageView.croppedImageAsync()   // result arrives in the listener above
        }
    }

    private fun handleCropResult(result: CropImageView.CropResult) {
        val bitmap = if (result.isSuccessful) result.getBitmap(this) else null
        if (bitmap == null) {
            showSaveFailed()
            return
        }
        // Writing the picture to a file is slow, so it happens off the main thread
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) { saveToCache(bitmap) }
            if (file == null) {
                showSaveFailed()
            } else {
                setResult(RESULT_OK, Intent().putExtra(EXTRA_RESULT_URI, Uri.fromFile(file)))
                finish()
            }
        }
    }

    // A temporary file in the app's cache folder. Android clears the cache when space runs low.
    private fun saveToCache(bitmap: Bitmap): File? = try {
        val file = File(cacheDir, "crop_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        file
    } catch (e: Exception) {
        null
    }

    private fun showSaveFailed() {
        isSaving = false
        binding.btnCropDone.isEnabled = true
        binding.btnCropDone.text = "Done"
        Toast.makeText(this, "Couldn't crop this photo. Please try again.", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_SOURCE_URI = "source_uri"
        const val EXTRA_RESULT_URI = "result_uri"
    }
}
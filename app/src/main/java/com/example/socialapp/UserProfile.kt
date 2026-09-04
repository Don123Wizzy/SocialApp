//package com.example.socialapp
//
//import android.Manifest
//import android.app.AlertDialog
//import android.app.Dialog
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.net.Uri
//import android.os.Build
//import android.os.Bundle
//import android.os.Environment
//import android.provider.MediaStore
//import android.util.Log
//import android.widget.Toast
//import androidx.activity.enableEdgeToEdge
//import androidx.activity.result.PickVisualMediaRequest
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import androidx.core.content.FileProvider
//import androidx.core.view.ViewCompat
//import androidx.core.view.WindowInsetsCompat
//import androidx.lifecycle.ViewModelProvider
//import com.bumptech.glide.Glide
//import com.example.socialapp.databinding.BottomSheetDialogBinding
//import com.example.socialapp.databinding.ProfileUserBinding
//import com.example.socialapp.editPakage.ProfilePhotoEditorActivity
//import com.example.socialapp.utils.UserSession
//import com.example.socialapp.viewModel.ProfileViewModel
//import com.google.android.material.bottomsheet.BottomSheetDialog
//import com.google.firebase.auth.FirebaseAuth
//import com.google.firebase.database.FirebaseDatabase
//import com.google.firebase.firestore.FirebaseFirestore
//import com.google.firebase.firestore.ListenerRegistration
//import java.io.File
//import java.io.IOException
//import java.text.SimpleDateFormat
//import java.util.Date
//import java.util.Locale
//
//
//class UserProfile : AppCompatActivity() {
//    private lateinit var binding: ProfileUserBinding
//    private var registration : ListenerRegistration? = null
//
//
//
//    val REQUEST_CODE = 1000
//
//    val classicImageLauncher =
//        registerForActivityResult(ActivityResultContracts.StartActivityForResult())
//        { result ->
//
//            if (result.resultCode == RESULT_OK) {
//                val imageUri = result.data?.data  // for whichever image the user picks(i.e. result) return the uri of that the chosen image and set it in the imageUri variable
//                if (imageUri != null) {
//                    val intent = Intent(this, ProfilePhotoEditorActivity::class.java)
//                    intent.putExtra("image_uri", imageUri.toString())
//                    startActivity(intent)
//                }
//            } else {
//                Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show()
//            }
//
//        }
//
//    val systemPhotoLauncher =
//        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
//            if (uri != null) {
//                val intent = Intent(this, ProfilePhotoEditorActivity::class.java)
//                intent.putExtra("image_uri", uri.toString())
//                startActivity(intent)
//                //binding.imProfileImage2.setImageURI(uri)
//            }
//        }
//
//
//    private var uri : Uri? = null
//
//    val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
//        result->
//        if(result.resultCode == RESULT_OK){
//            val intent = Intent(this, ProfilePhotoEditorActivity::class.java)
//            intent.putExtra("image_uri", uri.toString())
//            startActivity(intent)
//            //binding.imProfileImage2.setImageURI(uri)
//        }
//    }
//
//    override fun onStart() {
//        super.onStart()
//        val imageResource = binding.imProfileImage2
//
//        val uid = FirebaseAuth.getInstance().currentUser!!.uid
//        registration = FirebaseFirestore
//            .getInstance().collection("users")
//            .document(uid).addSnapshotListener { snapshot, _ ->
//                if (snapshot != null && snapshot.exists()) {
//                    snapshot.getString("userProfileImage").let {
//                        Glide.with(this).load(it).into(imageResource)
//                    }
//                }
//
//            }
//
//    }
//
//    override fun onStop() {
//        super.onStop()
//        registration?.remove()
//    }
//
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        enableEdgeToEdge()
//        super.onCreate(savedInstanceState)
//        binding = ProfileUserBinding.inflate(layoutInflater)
//        setContentView(binding.root)
//        supportActionBar?.hide()
//
//        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
//            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
//            view.setPadding(
//                systemBars.left,
//                systemBars.top,
//                systemBars.right,
//                systemBars.bottom
//            )
//            insets
//        }
//
//
//        val profileImage = UserSession.currentUser?.userProfileImage
//        Log.d("userProfileBug", "value = $profileImage")
//
//
//
//        val firstName = intent.getStringExtra("firstName")
//        val lastName = intent.getStringExtra("lastName")
//        val specification = intent.getStringExtra("specification")
//        val experienceStory = intent.getStringExtra("experienceStory")
//
//
//        binding.tvName.text = getString(R.string.fullName, firstName, lastName)
//        binding.tvSpecifications.text = specification
//        binding.tvExperienceStory.text = experienceStory
//
//
//        val uid = FirebaseAuth.getInstance().currentUser?.uid
//
//        if (uid != null) {
//            FirebaseDatabase.getInstance().getReference("users")
//                .child(uid)
//                .get()
//                .addOnSuccessListener {
//                    val firstName =
//                        it.child("firstName").value as? String // get the value of firstName in the firebase database
//                    val lastName = it.child("lastName").value as? String
//                    val specification = it.child("specification").value as? String
//                    val experienceStory = it.child("experienceStory").value as? String
//
//
//                    binding.tvName.text = getString(R.string.fullName, firstName, lastName)
//                    binding.tvSpecifications.text = specification
//                    binding.tvExperienceStory.text = experienceStory
//                }
//
//
//        }
//
//        binding.tvEditPicture.setOnClickListener {
//
//            val bottomSheetBinding = BottomSheetDialogBinding.inflate(layoutInflater)
//            val dialog = BottomSheetDialog(this@UserProfile, R.style.LinkedInBottomSheetTheme)
//            dialog.setContentView(bottomSheetBinding.root)
//            dialog.show()
//
//
//            // The below is the content URI i created that wraps the created (socialapp-specific-fileStorage) that will be handled by file provider
//            // and will sent to the camera app to store images there
//            uri = FileProvider.getUriForFile(
//                this,
//                "com.example.socialapp.provider",
//                imageFileStorage()
//            )
//
//
//
//
//            bottomSheetBinding.btnTakeAPhoto.setOnClickListener {
//                dialog.dismiss()
//                val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
//                cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
//                cameraLauncher.launch(cameraIntent)
//
//            }
//
//            bottomSheetBinding.btnChooseFromGallery.setOnClickListener {
//                dialog.dismiss()
//
//                when {
//                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
//                        // Android 14 and above – you can choose how to handle it
//                        systemPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
//                    }
//
//                    else -> {
//                        // Older Android versions — need READ_EXTERNAL_STORAGE permission
//                        if (checkPermission(Manifest.permission.READ_EXTERNAL_STORAGE)) {
//                            getImageLauncher() // Use the MediaStore picker
//                        } else if (ActivityCompat.shouldShowRequestPermissionRationale(
//                                this,
//                                Manifest.permission.READ_EXTERNAL_STORAGE
//                            )
//                        ) {
//                            alertDialog().show()
//                        } else {
//                            ActivityCompat.requestPermissions(
//                                this,
//                                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
//                                REQUEST_CODE
//                            )
//                        }
//                    }
//                }
//            }
//
//        }
//
//
//
//        binding.imEditProfile.setOnClickListener {
//            Intent(this, EditProfile::class.java).also {
//                startActivity(it)
//            }
//        }
//
//
//    }
//
//
//    // creating my socialapp-specific-fileStorage that will be wrapped around a contentURI that will be sent to the camera app to store images there
//    fun imageFileStorage(): File {
//        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
//        val imageFileName = "JPEG_${timeStamp}_"
//        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?:  throw IOException("DonWizzy na your fault")
//        return File.createTempFile(imageFileName, ".jpg", storageDir)
//    }
//
//
//
//    fun getImageLauncher() {
//        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
//        classicImageLauncher.launch(intent)
//    }
//
//
//    fun alertDialog(): Dialog {
//        return AlertDialog.Builder(this)
//            .setTitle("Permission Required")
//            .setMessage("We need access to your photos so you can choose a profile picture. This helps personalize your account")
//            .setIcon(R.drawable.ic_notification)
//            .setPositiveButton("ACCEPT") { dialogInterface, i ->
//                ActivityCompat.requestPermissions(
//                    this,
//                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
//                    REQUEST_CODE
//                )
//            }
//            .setNegativeButton("DECLINE") { dialogInterface, i
//                ->
//                dialogInterface.dismiss()
//            }
//            .create()
//    }
//
//    fun checkPermission(permission: String): Boolean {
//        return (ContextCompat.checkSelfPermission(
//            this,
//            permission
//        ) == PackageManager.PERMISSION_GRANTED)
//    }
//
//    override fun onRequestPermissionsResult(
//        requestCode: Int,
//        permissions: Array<out String>,
//        grantResults: IntArray
//    ) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
//        if (requestCode == REQUEST_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//            getImageLauncher()
//
//        } else {
//            Toast.makeText(this, "Permission denied ", Toast.LENGTH_SHORT).show()
//        }
//
//
//    }
//
//
//
//
//}
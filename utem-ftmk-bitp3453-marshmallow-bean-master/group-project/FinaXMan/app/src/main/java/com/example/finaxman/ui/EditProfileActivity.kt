@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.example.finaxman.R
import com.example.finaxman.databinding.ActivityEditProfileBinding
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var sessionManager: SessionManager
    private var currentPhotoPath: String? = null

    private val userRepository by lazy {
        com.example.finaxman.data.repository.UserRepository(
            com.example.finaxman.data.remote.UserRemoteDataSource()
        )
    }

    /** TEMP (unsaved) data */
    private var pendingAvatarUri: Uri? = null

    /** ORIGINAL data (for restoring on Back) */
    private var originalName: String = ""
    private var originalAvatarUrl: String? = null

    // Request codes
    private companion object {
        const val REQUEST_IMAGE_CAPTURE = 100
        const val REQUEST_GALLERY = 200
        const val REQUEST_CAMERA_PERMISSION = 300
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etName.setTextColor(android.graphics.Color.BLACK)
        binding.etNewPassword.setTextColor(android.graphics.Color.BLACK)
        binding.etConfirmPassword.setTextColor(android.graphics.Color.BLACK)

        sessionManager = SessionManager.getInstance(this)
        val userId = sessionManager.getUserId()
        if (userId == -1) {
            finish()
            return
        }

        loadUserFromSupabase(userId)

        binding.btnBack.setOnClickListener {
            discardChangesAndExit()
        }

        binding.btnChangePhoto.setOnClickListener {
            showChangePhotoDialog()
        }

        binding.btnSave.setOnClickListener {
            saveChanges()
        }
    }

    private fun loadUserFromSupabase(userId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = userRepository.getUserById(userId)
            withContext(Dispatchers.Main) {
                if (result is com.example.finaxman.api.supabase.SupabaseResult.Success) {
                    val user = result.data
                    originalName = user.name.toString()
                    originalAvatarUrl = user.avatar_url

                    binding.etName.setText(user.name)
                    binding.tvEmail.text = user.email

                    pendingAvatarUri = null
                    loadAvatar(user.avatar_url)
                }
            }
        }
    }

    private fun loadAvatar(avatarUrl: String?) {
        Glide.with(this)
            .load(avatarUrl)
            .placeholder(R.drawable.ic_profile)
            .error(R.drawable.ic_profile)
            .circleCrop()
            .into(binding.imgEditAvatar)
    }

    private fun showChangePhotoDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Remove Current Photo")

        AlertDialog.Builder(this)
            .setTitle("Change Profile Photo")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> dispatchTakePictureIntent()
                    1 -> openGallery()
                    2 -> previewDeleteAvatar()
                }
            }
            .show()
    }

    private fun dispatchTakePictureIntent() {
        // Check camera permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                REQUEST_CAMERA_PERMISSION
            )
        } else {
            openCamera()
        }
    }

    private fun openCamera() {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).also { takePictureIntent ->
            // Ensure that there's a camera activity to handle the intent
            takePictureIntent.resolveActivity(packageManager)?.also {
                // Create the File where the photo should go
                val photoFile: File? = try {
                    createImageFile()
                } catch (ex: Exception) {
                    // Error occurred while creating the File
                    showDialog("Error", "Failed to create image file")
                    null
                }

                // Continue only if the File was successfully created
                photoFile?.also {
                    // FIXED: Changed from "${packageName}.provider" to "${packageName}.fileprovider"
                    val photoURI: Uri = FileProvider.getUriForFile(
                        this,
                        "${packageName}.fileprovider", // FIXED HERE
                        it
                    )
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                    // Add grant URI permissions for camera app
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
                }
            } ?: run {
                showDialog("Error", "No camera app found")
            }
        }
    }

    @Throws(Exception::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File? = getExternalFilesDir("images")

        if (storageDir?.exists() == false) {
            storageDir.mkdirs()
        }

        return File.createTempFile(
            "JPEG_${timeStamp}_", /* prefix */
            ".jpg", /* suffix */
            storageDir /* directory */
        ).apply {
            // Save a file: path for use with ACTION_VIEW intents
            currentPhotoPath = absolutePath
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        }
        startActivityForResult(intent, REQUEST_GALLERY)
    }

    private fun previewDeleteAvatar() {
        binding.imgEditAvatar.setImageResource(R.drawable.ic_profile)
        pendingAvatarUri = Uri.EMPTY // mark as removed (but NOT saved yet)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            REQUEST_CAMERA_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openCamera()
                } else {
                    showDialog("Permission Denied", "Camera permission is required to take photos")
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        when (requestCode) {
            REQUEST_IMAGE_CAPTURE -> {
                // Image captured and saved to fileUri specified in the Intent
                currentPhotoPath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        // FIXED: Changed from "${packageName}.provider" to "${packageName}.fileprovider"
                        val uri = FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider", // FIXED HERE
                            file
                        )

                        Glide.with(this)
                            .load(uri)
                            .circleCrop()
                            .placeholder(R.drawable.ic_profile)
                            .into(binding.imgEditAvatar)

                        pendingAvatarUri = uri
                    } else {
                        showDialog("Error", "Failed to capture image")
                    }
                }
            }

            REQUEST_GALLERY -> {
                val uri = data?.data ?: return
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

                Glide.with(this)
                    .load(uri)
                    .circleCrop()
                    .placeholder(R.drawable.ic_profile)
                    .into(binding.imgEditAvatar)

                pendingAvatarUri = uri
            }

            300 -> { // Keep your existing ImageCaptureActivity if you still want to use it
                val uriString = data?.getStringExtra("receipt_uri") ?: return
                val uri = Uri.parse(uriString)

                Glide.with(this)
                    .load(uri)
                    .circleCrop()
                    .placeholder(R.drawable.ic_profile)
                    .into(binding.imgEditAvatar)

                pendingAvatarUri = uri
            }
        }
    }

    private fun saveChanges() {
        val newName = binding.etName.text.toString().trim()
        val newPassword = binding.etNewPassword.text.toString()
        val confirmPassword = binding.etConfirmPassword.text.toString()

        if (newName.isEmpty()) {
            showDialog("Invalid Name", "Name cannot be empty.")
            return
        }

        if (newPassword.isNotEmpty() && newPassword != confirmPassword) {
            showDialog("Password Error", "Passwords do not match.")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val userId = sessionManager.getUserId()
                if (userId == -1) return@launch

                // 1. Fetch current user
                val userResult = userRepository.getUserById(userId)
                if (userResult is com.example.finaxman.api.supabase.SupabaseResult.Success) {
                    val user = userResult.data

                    // 2. Determine avatar URL
                    val newAvatarUrl = when {
                        pendingAvatarUri == Uri.EMPTY -> "" // Removed
                        pendingAvatarUri != null -> {
                            // Upload new avatar
                            val uploadResult = userRepository.uploadAvatar(this@EditProfileActivity, pendingAvatarUri!!)
                            if (uploadResult is com.example.finaxman.api.supabase.SupabaseResult.Success) {
                                uploadResult.data
                            } else {
                                throw Exception((uploadResult as com.example.finaxman.api.supabase.SupabaseResult.Error).message)
                            }
                        }
                        else -> user.avatar_url // Unchanged
                    }

                    val updatedUser = user.copy(
                        name = newName,
                        avatar_url = newAvatarUrl
                    )

                    val updateResult = userRepository.updateUser(updatedUser)
                    if (updateResult is com.example.finaxman.api.supabase.SupabaseResult.Error) {
                        throw Exception(updateResult.message)
                    }

                    if (newPassword.isNotEmpty()) {
                        val pwResult = userRepository.updatePassword(user.user_id, newPassword)
                        if (pwResult is com.example.finaxman.api.supabase.SupabaseResult.Error) {
                            throw Exception(pwResult.message)
                        }
                    }
                } else {
                    throw Exception("Failed to fetch user details")
                }

                withContext(Dispatchers.Main) {
                    setResult(RESULT_OK)
                    AlertDialog.Builder(this@EditProfileActivity)
                        .setTitle("Success")
                        .setMessage("Your profile has been updated.")
                        .setPositiveButton("OK") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showDialog("Error", e.message ?: "Failed to update profile")
                }
            }
        }
    }
    private fun discardChangesAndExit() {
        binding.etName.setText(originalName)
        loadAvatar(originalAvatarUrl)
        pendingAvatarUri = null
        finish()
    }

    private fun showDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}
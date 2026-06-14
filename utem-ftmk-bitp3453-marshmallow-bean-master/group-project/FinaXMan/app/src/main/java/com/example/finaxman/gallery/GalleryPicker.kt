package com.example.finaxman.gallery

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class GalleryPicker(
    activity: AppCompatActivity,
    private val onImagePicked: (Uri) -> Unit
) {
    private val launcher = activity.registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onImagePicked(it) }
    }

    fun pickImage() {
        launcher.launch("image/*")
    }
}

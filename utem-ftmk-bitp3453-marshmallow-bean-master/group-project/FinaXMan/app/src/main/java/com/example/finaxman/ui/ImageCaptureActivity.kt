package com.example.finaxman.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import com.example.finaxman.R
import com.example.finaxman.camera.CameraXManager
import com.example.finaxman.camera.FlashController
import com.example.finaxman.gallery.GalleryPicker
import com.example.finaxman.utils.PermissionHelper

class ImageCaptureActivity : AppCompatActivity() {

    private lateinit var viewSwitcher: ViewSwitcher
    private lateinit var viewFinder: PreviewView
    private lateinit var captureButton: ImageButton
    private lateinit var galleryButton: Button
    private lateinit var flashButton: Button
    private lateinit var previewImage: ImageView
    private lateinit var saveButton: Button
    private lateinit var deleteButton: ImageButton
    private lateinit var tryAgainButton: Button
    private lateinit var permissionWarning: TextView

    private lateinit var cameraXManager: CameraXManager
    private lateinit var flashController: FlashController
    private lateinit var galleryPicker: GalleryPicker

    private var currentImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_FinaXMan)
        setContentView(R.layout.activity_image_capture)

        bindViews()
        setupServices()
        setupActions()
        checkCameraPermissionAndInit()

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun bindViews() {
        viewSwitcher = findViewById(R.id.viewSwitcher)
        viewFinder = findViewById(R.id.viewFinder)
        captureButton = findViewById(R.id.captureButton)
        galleryButton = findViewById(R.id.galleryButton)
        flashButton = findViewById(R.id.flashButton)
        previewImage = findViewById(R.id.receiptPreview)
        saveButton = findViewById(R.id.saveButton)
        deleteButton = findViewById(R.id.deleteButton)
        tryAgainButton = findViewById(R.id.tryAgainButton)
        permissionWarning = findViewById(R.id.permissionWarning)

        saveButton.isEnabled = false
        deleteButton.visibility = ImageButton.GONE
    }

    private fun setupServices() {
        cameraXManager = CameraXManager(this, viewFinder) { uri ->
            showPreviewPage(uri)
        }
        flashController = FlashController(cameraXManager)
        galleryPicker = GalleryPicker(this) { uri ->
            showPreviewPage(uri)
        }
    }

    private fun setupActions() {
        captureButton.setOnClickListener {
            cameraXManager.takePhoto()
        }

        galleryButton.setOnClickListener {
            galleryPicker.pickImage()
        }

        flashButton.setOnClickListener {
            val newState = flashController.toggleFlash()
            flashButton.text = if (newState) getString(R.string.flash_on) else getString(R.string.flash_off)
        }

        saveButton.setOnClickListener {
            currentImageUri?.let { uri ->
                // Return the URI to AddExpenseActivity
                val resultIntent = Intent().apply {
                    putExtra("receipt_uri", uri.toString())
                }
                setResult(RESULT_OK, resultIntent)
                finish() // pop back to AddExpenseActivity
            }
        }

        deleteButton.setOnClickListener {
            currentImageUri = null
            previewImage.setImageDrawable(null)
            deleteButton.visibility = ImageButton.GONE
            saveButton.isEnabled = false
            captureButton.setImageResource(R.drawable.ic_camera)
            Toast.makeText(this, getString(R.string.receipt_deleted), Toast.LENGTH_SHORT).show()
            viewSwitcher.showPrevious()
        }

        tryAgainButton.setOnClickListener {
            checkCameraPermissionAndInit()
        }
    }

    private fun checkCameraPermissionAndInit() {
        val granted = PermissionHelper.checkPermission(this, android.Manifest.permission.CAMERA, 1001)
        if (granted) {
            permissionWarning.visibility = TextView.GONE
            tryAgainButton.visibility = Button.GONE
            cameraXManager.ensureStarted()
        } else {
            permissionWarning.text = getString(R.string.camera_permission_denied)
            permissionWarning.visibility = TextView.VISIBLE
            tryAgainButton.visibility = Button.VISIBLE
        }
    }

    private fun showPreviewPage(uri: Uri) {
        currentImageUri = uri
        previewImage.setImageURI(uri)
        deleteButton.visibility = ImageButton.VISIBLE
        saveButton.isEnabled = true
        captureButton.setImageResource(R.drawable.ic_retake)
        viewSwitcher.showNext()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) checkCameraPermissionAndInit()
    }
}
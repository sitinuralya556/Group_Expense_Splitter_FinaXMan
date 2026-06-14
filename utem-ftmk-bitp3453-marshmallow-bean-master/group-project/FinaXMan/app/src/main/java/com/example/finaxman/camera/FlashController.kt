package com.example.finaxman.camera

class FlashController(private val cameraXManager: CameraXManager) {
    private var flashEnabled = false

    fun toggleFlash(): Boolean {
        flashEnabled = !flashEnabled
        cameraXManager.setFlash(flashEnabled)
        return flashEnabled
    }
}

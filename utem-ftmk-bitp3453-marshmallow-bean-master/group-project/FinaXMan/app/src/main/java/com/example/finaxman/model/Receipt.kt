package com.example.finaxman.model

import android.net.Uri

data class Receipt(
    val uri: Uri,
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "camera" // or "gallery"
)

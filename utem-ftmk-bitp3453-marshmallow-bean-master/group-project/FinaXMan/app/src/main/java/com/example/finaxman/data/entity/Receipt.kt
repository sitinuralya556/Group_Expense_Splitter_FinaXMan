package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class Receipt(
    val receipt_id: Int? = null,
    val expense_id: Int,
    val image_path: String,
    val image_url: String? = null
)